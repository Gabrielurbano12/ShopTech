package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Order;
import com.br.ShopTech.database.model.OrderItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.IOrderItemRepository;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.exceptionNotFound.OrderItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Itens de pedido são somente leitura (nascem do carrinho em OrderService.createOrder).
 * Aqui fica a regra de QUEM pode ver cada item.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OrderItemService - consulta de item do pedido")
class OrderItemServiceTest {

    // Ids propositalmente diferentes entre si: se algum parâmetro for trocado, o teste percebe
    private static final int DONO_ID = 5;
    private static final int OUTRO_USUARIO_ID = 6;
    private static final int PEDIDO_ID = 10;
    private static final int ITEM_ID = 100;
    private static final boolean ADMIN = true;
    private static final boolean NAO_ADMIN = false;

    @Mock
    private IOrderItemRepository orderItemRepository;

    @Mock
    private IOrderRepository orderRepository;

    @InjectMocks
    private OrderItemService orderItemService;

    private Order pedido;
    private OrderItem item;

    @BeforeEach
    void setUp() {
        pedido = new Order();
        pedido.setId(PEDIDO_ID);

        Product product = new Product();
        product.setId(1);

        item = new OrderItem();
        item.setId(ITEM_ID);
        item.setOrder(pedido);
        item.setProduct(product);
        item.setNomeProduct("Teclado");
        item.setPrecoUnitario(new BigDecimal("20.00"));
        item.setQuantidade(2);
        item.setSubtotal(new BigDecimal("40.00"));
    }

    private void stubPedidoDoDono() {
        when(orderRepository.findByIdAndUserId(PEDIDO_ID, DONO_ID)).thenReturn(Optional.of(pedido));
    }

    @Test
    @DisplayName("O dono do pedido consegue ver o item")
    void ownerCanRead() throws Exception {
        stubPedidoDoDono();
        when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.of(item));

        OrderItemResponseDto response = orderItemService.getOrderItemById(ITEM_ID, PEDIDO_ID, DONO_ID, NAO_ADMIN);

        assertThat(response.id()).isEqualTo(ITEM_ID);
        assertThat(response.nomeProduct()).isEqualTo("Teclado");
        assertThat(response.subtotal()).isEqualByComparingTo("40.00");
    }

    @Test
    @DisplayName("Segurança: outro usuário NÃO consegue ver item do pedido alheio")
    void otherUserCannotRead() {
        when(orderRepository.findByIdAndUserId(PEDIDO_ID, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderItemService.getOrderItemById(ITEM_ID, PEDIDO_ID, OUTRO_USUARIO_ID, NAO_ADMIN))
                .isInstanceOf(OrderNotFoundEx.class);

        // Nem chegou a procurar o item
        verify(orderItemRepository, never()).findByIdAndOrderId(anyInt(), anyInt());
    }

    @Test
    @DisplayName("Segurança: o dono NÃO vê item que pertence a outro pedido (mesmo sendo dono do pedido da URL)")
    void ownerCannotReadItemFromAnotherOrder() {
        stubPedidoDoDono();
        // o item 100 não está no pedido 10
        when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderItemService.getOrderItemById(ITEM_ID, PEDIDO_ID, DONO_ID, NAO_ADMIN))
                .isInstanceOf(OrderItemNotFoundEx.class);
    }

    @Test
    @DisplayName("Admin vê item de qualquer pedido, sem checagem de dono")
    void adminCanReadAnyOrder() throws Exception {
        when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.of(item));

        OrderItemResponseDto response = orderItemService.getOrderItemById(ITEM_ID, PEDIDO_ID, OUTRO_USUARIO_ID, ADMIN);

        assertThat(response.id()).isEqualTo(ITEM_ID);
        verifyNoInteractions(orderRepository);
    }

    @Test
    @DisplayName("Admin também NÃO vê item quando o item não pertence ao pedido da URL")
    void adminCannotMixItemAndOrder() {
        when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderItemService.getOrderItemById(ITEM_ID, PEDIDO_ID, DONO_ID, ADMIN))
                .isInstanceOf(OrderItemNotFoundEx.class);
    }

    // ---------- Lista de itens do pedido (GET /orders/{orderId}/items) ----------

    private static final Pageable PAGINA = PageRequest.of(0, 20);

    @Test
    @DisplayName("Lista: o dono vê os itens do próprio pedido")
    void ownerCanListItems() throws Exception {
        stubPedidoDoDono();
        when(orderItemRepository.findByOrderId(PAGINA, PEDIDO_ID)).thenReturn(new PageImpl<>(List.of(item)));

        Page<OrderItemResponseDto> itens = orderItemService.findAllOrderItemsByOrderId(PAGINA, PEDIDO_ID, DONO_ID, NAO_ADMIN);

        assertThat(itens.getContent()).extracting(OrderItemResponseDto::id).containsExactly(ITEM_ID);
    }

    @Test
    @DisplayName("Segurança: lista de itens de pedido ALHEIO -> 404, sem nem consultar os itens")
    void otherUserCannotListItems() {
        when(orderRepository.findByIdAndUserId(PEDIDO_ID, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderItemService.findAllOrderItemsByOrderId(PAGINA, PEDIDO_ID, OUTRO_USUARIO_ID, NAO_ADMIN))
                .isInstanceOf(OrderNotFoundEx.class);

        verifyNoInteractions(orderItemRepository);
    }

    @Test
    @DisplayName("Lista: admin vê itens de qualquer pedido, sem checagem de dono")
    void adminCanListAnyOrder() throws Exception {
        when(orderRepository.existsById(PEDIDO_ID)).thenReturn(true);
        when(orderItemRepository.findByOrderId(PAGINA, PEDIDO_ID)).thenReturn(new PageImpl<>(List.of(item)));

        assertThat(orderItemService.findAllOrderItemsByOrderId(PAGINA, PEDIDO_ID, OUTRO_USUARIO_ID, ADMIN).getContent())
                .hasSize(1);
        verify(orderRepository, never()).findByIdAndUserId(anyInt(), anyInt());
    }

    @Test
    @DisplayName("Lista: pedido inexistente -> 404 também para admin (em vez de lista vazia)")
    void adminGetsNotFoundForMissingOrder() {
        when(orderRepository.existsById(PEDIDO_ID)).thenReturn(false);

        assertThatThrownBy(() -> orderItemService.findAllOrderItemsByOrderId(PAGINA, PEDIDO_ID, DONO_ID, ADMIN))
                .isInstanceOf(OrderNotFoundEx.class);
        verifyNoInteractions(orderItemRepository);
    }
}
