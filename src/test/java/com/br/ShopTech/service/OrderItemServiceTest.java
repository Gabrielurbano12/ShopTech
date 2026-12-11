package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Order;
import com.br.ShopTech.database.model.OrderItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.IOrderItemRepository;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.database.repository.IProductRepository;
import com.br.ShopTech.dtoRequest.OrderItemRequestDto;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.exceptionNotFound.OrderItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import enums.StatusPedidoEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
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
    private IProductRepository productRepository;

    @Mock
    private IOrderRepository orderRepository;

    @InjectMocks
    private OrderItemService orderItemService;

    private Order pedido;
    private OrderItem item;

    @BeforeEach
    void setUp() {
        // Pedido exatamente como o OrderService cria: new Order() nasce com status CRIADO.
        // (Antes o teste forçava PENDENTE, um status que nada no sistema atribui,
        //  e por isso escondia que a edição de itens nunca funcionava.)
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

    private OrderItemRequestDto novaQuantidade(int quantidade) {
        OrderItemRequestDto dto = new OrderItemRequestDto();
        dto.setProductId(1);
        dto.setQuantidade(quantidade);
        return dto;
    }

    private void stubPedidoDoDono() {
        when(orderRepository.findByIdAndUserId(PEDIDO_ID, DONO_ID)).thenReturn(Optional.of(pedido));
    }

    @Nested
    @DisplayName("updateOrderItem - alterar item do pedido")
    class UpdateOrderItem {

        @Test
        @DisplayName("O dono do pedido consegue alterar a quantidade do item")
        void ownerCanUpdate() throws Exception {
            stubPedidoDoDono();
            when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.of(item));
            when(orderItemRepository.findByOrderId(PEDIDO_ID)).thenReturn(List.of(item));

            OrderItemResponseDto response =
                    orderItemService.updateOrderItem(novaQuantidade(3), ITEM_ID, PEDIDO_ID, DONO_ID, NAO_ADMIN);

            assertThat(response.quantidade()).isEqualTo(3);
            assertThat(response.subtotal()).isEqualByComparingTo("60.00");
            assertThat(pedido.getSubtotal()).isEqualByComparingTo("60.00");
        }

        @ParameterizedTest
        @EnumSource(value = StatusPedidoEnum.class, names = {"PAGO", "ENVIADO", "ENTREGUE", "CANCELADO"})
        @DisplayName("Pedido que já saiu de CRIADO não pode ter itens alterados")
        void cannotUpdateWhenOrderNotCreated(StatusPedidoEnum status) {
            // O status não tem setter (de propósito); no teste, forçamos via reflexão
            ReflectionTestUtils.setField(pedido, "statusPedido", status);
            stubPedidoDoDono();
            when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.of(item));

            assertThatThrownBy(() ->
                    orderItemService.updateOrderItem(novaQuantidade(3), ITEM_ID, PEDIDO_ID, DONO_ID, NAO_ADMIN))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Order cannot be changed");
            assertThat(item.getQuantidade()).isEqualTo(2); // nada mudou
        }

        @Test
        @DisplayName("Segurança: outro usuário NÃO consegue alterar item do pedido alheio")
        void otherUserCannotUpdate() {
            when(orderRepository.findByIdAndUserId(PEDIDO_ID, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    orderItemService.updateOrderItem(novaQuantidade(99), ITEM_ID, PEDIDO_ID, OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(OrderNotFoundEx.class);

            // Nem chegou a procurar o item, e nada foi gravado
            verify(orderItemRepository, never()).findByIdAndOrderId(anyInt(), anyInt());
            verify(orderItemRepository, never()).saveAndFlush(any());
            assertThat(item.getQuantidade()).isEqualTo(2);
        }

        @Test
        @DisplayName("Segurança: o dono NÃO consegue alterar item que pertence a outro pedido")
        void ownerCannotUpdateItemFromAnotherOrder() {
            stubPedidoDoDono();
            // o item 100 não está no pedido 10
            when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    orderItemService.updateOrderItem(novaQuantidade(3), ITEM_ID, PEDIDO_ID, DONO_ID, NAO_ADMIN))
                    .isInstanceOf(OrderItemNotFoundEx.class);

            verify(orderItemRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Admin altera item de qualquer pedido sem checagem de dono")
        void adminCanUpdateAnyOrder() throws Exception {
            when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.of(item));
            when(orderItemRepository.findByOrderId(PEDIDO_ID)).thenReturn(List.of(item));

            OrderItemResponseDto response =
                    orderItemService.updateOrderItem(novaQuantidade(4), ITEM_ID, PEDIDO_ID, OUTRO_USUARIO_ID, ADMIN);

            assertThat(response.quantidade()).isEqualTo(4);
            verifyNoInteractions(orderRepository);
        }
    }

    @Nested
    @DisplayName("deleteOrderItem - remover item do pedido")
    class DeleteOrderItem {

        @Test
        @DisplayName("O dono do pedido consegue remover o item")
        void ownerCanDelete() throws Exception {
            stubPedidoDoDono();
            when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.of(item));
            when(orderItemRepository.findByOrderId(PEDIDO_ID)).thenReturn(List.of());

            orderItemService.deleteOrderItem(ITEM_ID, PEDIDO_ID, DONO_ID, NAO_ADMIN);

            verify(orderItemRepository).delete(item);
            assertThat(pedido.getSubtotal()).isEqualByComparingTo("0");
        }

        @Test
        @DisplayName("Segurança: outro usuário NÃO consegue remover item do pedido alheio")
        void otherUserCannotDelete() {
            when(orderRepository.findByIdAndUserId(PEDIDO_ID, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderItemService.deleteOrderItem(ITEM_ID, PEDIDO_ID, OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(OrderNotFoundEx.class);

            verify(orderItemRepository, never()).delete(any(OrderItem.class));
        }

        @Test
        @DisplayName("Admin NÃO remove item quando o item não pertence ao pedido da URL")
        void adminCannotDeleteItemFromAnotherOrder() {
            when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderItemService.deleteOrderItem(ITEM_ID, PEDIDO_ID, DONO_ID, ADMIN))
                    .isInstanceOf(OrderItemNotFoundEx.class);

            verify(orderItemRepository, never()).delete(any(OrderItem.class));
        }
    }

    @Nested
    @DisplayName("getOrderItemById - buscar item do pedido")
    class GetOrderItemById {

        @Test
        @DisplayName("O dono do pedido consegue ver o item")
        void ownerCanRead() throws Exception {
            stubPedidoDoDono();
            when(orderItemRepository.findByIdAndOrderId(ITEM_ID, PEDIDO_ID)).thenReturn(Optional.of(item));

            OrderItemResponseDto response = orderItemService.getOrderItemById(ITEM_ID, PEDIDO_ID, DONO_ID, NAO_ADMIN);

            assertThat(response.id()).isEqualTo(ITEM_ID);
            assertThat(response.nomeProduct()).isEqualTo("Teclado");
        }

        @Test
        @DisplayName("Segurança: outro usuário NÃO consegue ver item do pedido alheio")
        void otherUserCannotRead() {
            when(orderRepository.findByIdAndUserId(PEDIDO_ID, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderItemService.getOrderItemById(ITEM_ID, PEDIDO_ID, OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(OrderNotFoundEx.class);

            verify(orderItemRepository, never()).findByIdAndOrderId(anyInt(), anyInt());
        }
    }
}
