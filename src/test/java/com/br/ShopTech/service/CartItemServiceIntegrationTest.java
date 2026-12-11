package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.CartItemRequestDto;
import com.br.ShopTech.dtoRequest.ItemProdutoDto;
import com.br.ShopTech.dtoResponse.AlterarItemDto;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


// Banco H2 em memória nasce vazio: cria as tabelas a partir das entidades e apaga no fim.
// (o application.yaml usa "validate", que só confere tabelas já existentes)
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(CartItemService.class)
@DisplayName("CartItemService - integração com o banco")
class CartItemServiceIntegrationTest {

    private static final boolean NAO_ADMIN = false;

    @Autowired
    private CartItemService cartItemService;

    @Autowired
    private EntityManager em;

    // Cada tabela começa numa faixa de ids diferente. Sem isso, usuário, carrinho e item
    // nasciam todos com id 1, e uma chamada com parâmetros trocados acertava por coincidência
    // (foi assim que o bug do updateItem passou despercebido neste teste).
    @BeforeEach
    void idsDiferentesPorTabela() {
        em.createNativeQuery("ALTER TABLE users ALTER COLUMN id RESTART WITH 1000").executeUpdate();
        em.createNativeQuery("ALTER TABLE cart ALTER COLUMN id RESTART WITH 2000").executeUpdate();
        em.createNativeQuery("ALTER TABLE cart_item ALTER COLUMN id RESTART WITH 3000").executeUpdate();
        em.createNativeQuery("ALTER TABLE product ALTER COLUMN id RESTART WITH 4000").executeUpdate();
    }

    private User persistUser() {
        return persistUser("cliente@teste.com");
    }

    private User persistUser(String email) {
        User user = new User();
        user.setName("Cliente Teste");
        user.setEmail(email);
        user.setPassword("hash-qualquer");
        user.setAtivo(true);
        em.persist(user);
        return user;
    }

    private Cart persistCart(User dono) {
        Cart cart = new Cart();
        cart.setUser(dono);
        cart.setAtivo(true);
        em.persist(cart);
        return cart;
    }

    private Product persistProduct(String produto, String preco) {
        Product product = new Product();
        product.setProduto(produto);
        product.setPreco(new BigDecimal(preco));
        product.setAtivo(true);
        em.persist(product);
        return product;
    }

    private CartItem persistItem(Cart cart, Product product, int quantidade) {
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setProduct(product);
        item.setQuantidade(quantidade);
        item.setPrecoUnitario(product.getPreco());
        item.setSubtotal(product.getPreco().multiply(BigDecimal.valueOf(quantidade)));
        em.persist(item);
        return item;
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("Segurança: outro usuário NÃO consegue alterar o item, e o banco fica intacto")
    void otherUserCannotUpdateItem() {
        User dono = persistUser("dono@teste.com");
        User intruso = persistUser("intruso@teste.com");
        Cart cart = persistCart(dono);
        Product product = persistProduct("Teclado", "20.00");
        CartItem item = persistItem(cart, product, 2);
        flushAndClear();

        assertThatThrownBy(() -> cartItemService.updateItem(
                item.getId(), cart.getId(), new AlterarItemDto(null, 99), intruso.getId(), NAO_ADMIN))
                .isInstanceOf(CartNotFoundEx.class);

        flushAndClear();

        CartItem fromDb = em.find(CartItem.class, item.getId());
        assertThat(fromDb.getQuantidade()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deve persistir no banco a nova quantidade e o subtotal ao alterar o item")
    void shouldPersistUpdatedQuantity() throws Exception {
        User dono = persistUser();
        Cart cart = persistCart(dono);
        Product product = persistProduct("Teclado", "20.00");
        CartItem item = persistItem(cart, product, 2);
        flushAndClear();

        cartItemService.updateItem(item.getId(), cart.getId(), new AlterarItemDto(null, 5), dono.getId(), NAO_ADMIN);

        flushAndClear();

        CartItem fromDb = em.find(CartItem.class, item.getId());
        assertThat(fromDb.getQuantidade()).isEqualTo(5);
        assertThat(fromDb.getSubtotal()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("Deve persistir no banco o novo produto, o preço unitário e o subtotal ao trocar o produto")
    void shouldPersistUpdatedProduct() throws Exception {
        User dono = persistUser();
        Cart cart = persistCart(dono);
        Product atual = persistProduct("Teclado", "20.00");
        Product novo = persistProduct("Mouse", "40.00");
        CartItem item = persistItem(cart, atual, 2);
        flushAndClear();

        cartItemService.updateItem(item.getId(), cart.getId(), new AlterarItemDto(novo.getId(), null), dono.getId(), NAO_ADMIN);

        flushAndClear();

        CartItem fromDb = em.find(CartItem.class, item.getId());
        assertThat(fromDb.getProduct().getId()).isEqualTo(novo.getId());
        assertThat(fromDb.getPrecoUnitario()).isEqualByComparingTo("40.00");
        assertThat(fromDb.getSubtotal()).isEqualByComparingTo("80.00");
    }

    @Test
    @DisplayName("Deve gravar o item no banco ao criar um item no carrinho")
    void shouldPersistCreatedItem() throws Exception {
        User dono = persistUser();
        Cart cart = persistCart(dono);
        Product product = persistProduct("Teclado", "25.00");
        flushAndClear();

        ItemProdutoDto itemDto = new ItemProdutoDto();
        itemDto.setProductId(product.getId());
        itemDto.setQuantidade(2);

        CartItemRequestDto request = new CartItemRequestDto();
        request.setItens(List.of(itemDto));

        var created = cartItemService.createItemCart(cart.getId(), request, dono.getId());

        flushAndClear();

        CartItem fromDb = em.find(CartItem.class, created.get(0).id());
        assertThat(fromDb).isNotNull();
        assertThat(fromDb.getQuantidade()).isEqualTo(2);
        assertThat(fromDb.getSubtotal()).isEqualByComparingTo("50.00");
    }

    @Test
    @DisplayName("Deve remover o item do banco ao deletar o item do carrinho")
    void shouldRemoveItemFromDatabase() throws Exception {
        User dono = persistUser();
        Cart cart = persistCart(dono);
        Product product = persistProduct("Teclado", "20.00");
        CartItem item = persistItem(cart, product, 1);
        flushAndClear();

        cartItemService.deleteCartItem(item.getId(), cart.getId(), dono.getId(), NAO_ADMIN);

        flushAndClear();

        assertThat(em.find(CartItem.class, item.getId())).isNull();
    }
}
