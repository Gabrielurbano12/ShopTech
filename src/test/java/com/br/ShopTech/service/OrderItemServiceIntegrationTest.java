package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Order;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.dtoRequest.OrderItemRequestDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Com mocks, o repositório devolve o que mandamos; só o banco real mostra quantos
 * itens um pedido tem de verdade (e se a consulta aguenta mais de um).
 */
// Banco H2 em memória nasce vazio: cria as tabelas a partir das entidades e apaga no fim.
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(OrderItemService.class)
@DisplayName("OrderItemService - integração com o banco")
class OrderItemServiceIntegrationTest {

    @Autowired
    private OrderItemService orderItemService;

    @Autowired
    private IOrderRepository orderRepository;

    @Autowired
    private EntityManager em;

    private User dono;
    private Order pedido;

    @BeforeEach
    void setUp() {
        dono = new User();
        dono.setName("Cliente");
        dono.setEmail("cliente@teste.com");
        dono.setPassword("hash");
        em.persist(dono);

        pedido = new Order(); // nasce CRIADO
        pedido.setUser(dono);
        pedido.setSubtotal(BigDecimal.ZERO);
        em.persist(pedido);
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

    private void adicionar(Product product, int quantidade) throws Exception {
        orderItemService.createOrderItem(new OrderItemRequestDto(product.getId(), quantidade), pedido.getId(), dono.getId());
        em.flush();
    }

    @Test
    @DisplayName("Subtotal do pedido soma TODOS os itens (pedido com mais de um item)")
    void subtotalSumsAllItems() throws Exception {
        adicionar(persistProduct("Teclado", "100.00"), 1); // 100
        adicionar(persistProduct("Mouse", "50.00"), 2);    // 100
        adicionar(persistProduct("Monitor", "800.00"), 1); // 800

        Order doBanco = orderRepository.findById(pedido.getId()).orElseThrow();
        assertThat(doBanco.getSubtotal()).isEqualByComparingTo("1000.00");
    }

    @Test
    @DisplayName("Alterar e remover item num pedido com vários itens recalcula o subtotal certo")
    void updateAndDeleteRecalculate() throws Exception {
        adicionar(persistProduct("Teclado", "100.00"), 1);
        adicionar(persistProduct("Mouse", "50.00"), 2);

        Integer idDoMouse = em.createQuery(
                        "select i.id from OrderItem i where i.nomeProduct = 'Mouse'", Integer.class)
                .getSingleResult();

        OrderItemRequestDto quatroMouses = new OrderItemRequestDto(null, 4);
        orderItemService.updateOrderItem(quatroMouses, idDoMouse, pedido.getId(), dono.getId(), false);
        em.flush();
        assertThat(orderRepository.findById(pedido.getId()).orElseThrow().getSubtotal())
                .isEqualByComparingTo("300.00"); // 100 + 4 x 50

        orderItemService.deleteOrderItem(idDoMouse, pedido.getId(), dono.getId(), false);
        em.flush();
        assertThat(orderRepository.findById(pedido.getId()).orElseThrow().getSubtotal())
                .isEqualByComparingTo("100.00"); // só o teclado
    }
}
