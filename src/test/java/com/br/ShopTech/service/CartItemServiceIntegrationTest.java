package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.dtoRequest.CartItemRequestDto;
import com.br.ShopTech.dtoRequest.ItemProdutoDto;
import com.br.ShopTech.dtoResponse.AlterarItemDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;


@DataJpaTest
@Import(CartItemService.class)
@DisplayName("CartItemService - integração com o banco")
class CartItemServiceIntegrationTest {

    @Autowired
    private CartItemService cartItemService;

    @Autowired
    private EntityManager em;

    private Cart persistCart() {
        Cart cart = new Cart();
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
    @DisplayName("Deve persistir no banco a nova quantidade e o subtotal ao alterar o item")
    void shouldPersistUpdatedQuantity() throws Exception {
        Cart cart = persistCart();
        Product product = persistProduct("Teclado", "20.00");
        CartItem item = persistItem(cart, product, 2);
        flushAndClear();

        cartItemService.updateItem(cart.getId(), item.getId(), new AlterarItemDto(null, 5));

        flushAndClear();

        CartItem fromDb = em.find(CartItem.class, item.getId());
        assertThat(fromDb.getQuantidade()).isEqualTo(5);
        assertThat(fromDb.getSubtotal()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("Deve persistir no banco o novo produto, o preço unitário e o subtotal ao trocar o produto")
    void shouldPersistUpdatedProduct() throws Exception {
        Cart cart = persistCart();
        Product atual = persistProduct("Teclado", "20.00");
        Product novo = persistProduct("Mouse", "40.00");
        CartItem item = persistItem(cart, atual, 2);
        flushAndClear();

        cartItemService.updateItem(cart.getId(), item.getId(), new AlterarItemDto(novo.getId(), null));

        flushAndClear();

        CartItem fromDb = em.find(CartItem.class, item.getId());
        assertThat(fromDb.getProduct().getId()).isEqualTo(novo.getId());
        assertThat(fromDb.getPrecoUnitario()).isEqualByComparingTo("40.00");
        assertThat(fromDb.getSubtotal()).isEqualByComparingTo("80.00");
    }

    @Test
    @DisplayName("Deve gravar o item no banco ao criar um item no carrinho")
    void shouldPersistCreatedItem() throws Exception {
        Cart cart = persistCart();
        Product product = persistProduct("Teclado", "25.00");
        flushAndClear();

        ItemProdutoDto itemDto = new ItemProdutoDto();
        itemDto.setProductId(product.getId());
        itemDto.setQuantidade(2);

        CartItemRequestDto request = new CartItemRequestDto();
        request.setCartId(cart.getId());
        request.setItens(java.util.List.of(itemDto));

        var created = cartItemService.createItemCart(request);

        flushAndClear();

        CartItem fromDb = em.find(CartItem.class, created.get(0).id());
        assertThat(fromDb).isNotNull();
        assertThat(fromDb.getQuantidade()).isEqualTo(2);
        assertThat(fromDb.getSubtotal()).isEqualByComparingTo("50.00");
    }

    @Test
    @DisplayName("Deve remover o item do banco ao deletar o item do carrinho")
    void shouldRemoveItemFromDatabase() throws Exception {
        Cart cart = persistCart();
        Product product = persistProduct("Teclado", "20.00");
        CartItem item = persistItem(cart, product, 1);
        flushAndClear();

        cartItemService.deleteCartItem(item.getId(), cart.getId());

        flushAndClear();

        assertThat(em.find(CartItem.class, item.getId())).isNull();
    }
}