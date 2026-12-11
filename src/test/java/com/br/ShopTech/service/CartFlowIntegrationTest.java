package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.CartItemRequestDto;
import com.br.ShopTech.dtoRequest.ItemProdutoDto;
import com.br.ShopTech.dtoResponse.CartItemResponseDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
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

/**
 * Fluxo do usuário com o banco H2 real, cada passo como uma requisição separada
 * (em.flush + em.clear = "acabou a requisição, a próxima lê tudo do banco de novo"):
 * criar carrinho -> adicionar itens -> consultar o carrinho -> criar pedido -> consultar de novo.
 */
// Banco H2 em memória nasce vazio: cria as tabelas a partir das entidades e apaga no fim.
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import({CartService.class, CartItemService.class, OrderService.class})
@DisplayName("Fluxo carrinho -> itens -> pedido (integração com o banco)")
class CartFlowIntegrationTest {

    @Autowired private CartService cartService;
    @Autowired private CartItemService cartItemService;
    @Autowired private OrderService orderService;
    @Autowired private EntityManager em;

    private User user;
    private Product teclado;
    private Product mouse;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setName("Cliente");
        user.setEmail("cliente@teste.com");
        user.setPassword("hash");
        em.persist(user);

        teclado = persistProduct("Teclado", "100.00");
        mouse = persistProduct("Mouse", "50.00");
        novaRequisicao();
    }

    private Product persistProduct(String nome, String preco) {
        Product product = new Product();
        product.setProduto(nome);
        product.setDescricao(nome);
        product.setPreco(new BigDecimal(preco));
        product.setAtivo(true);
        em.persist(product);
        return product;
    }

    // Grava o que está pendente e esvazia a memória do Hibernate, como no fim de uma requisição HTTP
    private void novaRequisicao() {
        em.flush();
        em.clear();
    }

    private CartItemRequestDto itens(ItemProdutoDto... itens) {
        return new CartItemRequestDto(List.of(itens));
    }

    @Test
    @DisplayName("Depois de adicionar itens, GET /cart/me e GET /cart/{id} mostram os itens")
    void cartShowsItemsAfterAdding() throws Exception {
        CartResponseDto criado = cartService.createCart(user.getId());          // POST /cart
        novaRequisicao();
        assertThat(criado.itens()).isEmpty(); // recém-criado: vazio é o esperado

        List<CartItemResponseDto> adicionados = cartItemService.createItemCart(  // POST /cart/{id}/itens
                criado.id(), itens(new ItemProdutoDto(teclado.getId(), 1), new ItemProdutoDto(mouse.getId(), 2)),
                user.getId());
        novaRequisicao();
        assertThat(adicionados).hasSize(2);

        CartResponseDto meuCarrinho = cartService.findCartByUser(user.getId());  // GET /cart/me
        assertThat(meuCarrinho.id()).isEqualTo(criado.id());
        assertThat(meuCarrinho.itens())
                .extracting(CartItemResponseDto::nomeProduto, CartItemResponseDto::quantidade)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("Teclado", 1),
                        org.assertj.core.groups.Tuple.tuple("Mouse", 2));

        CartResponseDto porId = cartService.findCartById(criado.id(), user.getId(), false); // GET /cart/{id}
        assertThat(porId.itens()).hasSize(2);
    }

    @Test
    @DisplayName("Depois de criar o pedido, o carrinho fica vazio (esperado) e os itens estão no pedido")
    void cartIsEmptyAfterOrder() throws Exception {
        CartResponseDto criado = cartService.createCart(user.getId());
        novaRequisicao();
        cartItemService.createItemCart(criado.id(), itens(new ItemProdutoDto(teclado.getId(), 1)), user.getId());
        novaRequisicao();

        var pedido = orderService.createOrder(user.getId());                     // POST /orders
        novaRequisicao();

        assertThat(pedido.items()).hasSize(1);
        assertThat(cartService.findCartByUser(user.getId()).itens()).isEmpty();
    }
}
