package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.model.OrderItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoResponse.OrderResponseDto;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@Import(OrderService.class)
@DisplayName("OrderService - integração com o banco")
class OrderServiceIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private EntityManager em;

    private Product persistProduct(String nome, String preco) {
        Product product = new Product();
        product.setProduto(nome);
        product.setDescricao(nome);
        product.setPreco(new BigDecimal(preco));
        product.setAtivo(true);
        product.setEstoque(10);
        em.persist(product);
        return product;
    }

    private void persistCartItem(Cart cart, Product product, int quantidade) {
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setProduct(product);
        item.setQuantidade(quantidade);
        item.setPrecoUnitario(product.getPreco());
        item.setSubtotal(product.getPreco().multiply(BigDecimal.valueOf(quantidade)));
        em.persist(item);
    }

    @Test
    @DisplayName("Criar pedido grava cada item do carrinho na tabela order_item e esvazia o carrinho")
    void createOrderPersistsOrderItemsFromCart() throws Exception {
        User user = new User();
        user.setName("Cliente");
        user.setEmail("cliente@teste.com");
        user.setPassword("hash");
        em.persist(user);

        Cart cart = new Cart();
        cart.setUser(user);
        cart.setAtivo(true);
        em.persist(cart);

        persistCartItem(cart, persistProduct("Teclado", "100.00"), 1);
        persistCartItem(cart, persistProduct("Mouse", "50.00"), 2);

        // Grava tudo e "esquece" o que está em memória: o service vai ler do banco, como numa requisição real
        em.flush();
        em.clear();

        OrderResponseDto pedido = orderService.createOrder(user.getId());
        em.flush();
        em.clear();

        // 1) Os itens estão de verdade na tabela order_item, ligados ao pedido
        List<OrderItem> itensNoBanco = em.createQuery(
                        "select i from OrderItem i where i.order.id = :id order by i.nomeProduct", OrderItem.class)
                .setParameter("id", pedido.id())
                .getResultList();

        assertThat(itensNoBanco)
                .extracting(OrderItem::getNomeProduct, OrderItem::getQuantidade)
                .containsExactly(tuple("Mouse", 2), tuple("Teclado", 1));
        assertThat(pedido.subtotal()).isEqualByComparingTo("200.00"); // 100 + 2 x 50

        // 2) O carrinho foi esvaziado, mas continua existindo (e ativo) para a próxima compra
        Long itensNoCarrinho = em.createQuery(
                        "select count(i) from CartItem i where i.cart.id = :id", Long.class)
                .setParameter("id", cart.getId())
                .getSingleResult();
        assertThat(itensNoCarrinho).isZero();
        assertThat(em.find(Cart.class, cart.getId()).isAtivo()).isTrue();


        // 3) O estoque foi baixado no banco: tinha 10 e o pedido levou 2
        Integer estoqueDoMouse = em.createQuery(
                        "select p.estoque from Product p where p.produto = 'Mouse'", Integer.class)
                .getSingleResult();
        assertThat(estoqueDoMouse).isEqualTo(8);


        // 4) Cancelar o pedido devolve as 2 unidades
        orderService.cancelOrder(pedido.id(), user.getId(), false);
        em.flush();
        em.clear();

        Integer estoqueDepoisDeCancelar = em.createQuery(
                        "select p.estoque from Product p where p.produto = 'Mouse'", Integer.class)
                .getSingleResult();
        assertThat(estoqueDepoisDeCancelar).isEqualTo(10);

        // 5) Cancelar de novo é recusado
        assertThatThrownBy(() -> orderService.cancelOrder(pedido.id(), user.getId(), false))
                .isInstanceOf(BadRequestEx.class);
    }

}
