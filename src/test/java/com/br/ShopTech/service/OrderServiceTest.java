package com.br.ShopTech.service;

import com.br.ShopTech.database.model.*;
import com.br.ShopTech.database.repository.ICartItemRepository;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoResponse.OrderResponseDto;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import com.br.ShopTech.database.repository.IProductRepository;
import enums.StatusPedidoEnum;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final int USUARIO_LOGADO_ID = 1;
    private static final int OUTRO_USUARIO_ID = 2;
    private static final int PEDIDO_ID = 50;
    private static final boolean ADMIN = true;
    private static final boolean NAO_ADMIN = false;

    @Mock
    private IOrderRepository orderRepository;

    @Mock
    private IUserRepository userRepository;

    @Mock
    private ICartRepository cartRepository;

    @Mock
    private ICartItemRepository cartItemRepository;

    @Mock
    private IProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    private User usuarioLogado;
    private Cart carrinhoDoUsuario;

    @BeforeEach
    void setUp() {
        usuarioLogado = new User();
        usuarioLogado.setId(USUARIO_LOGADO_ID);
        usuarioLogado.setAtivo(true);

        carrinhoDoUsuario = new Cart();
        carrinhoDoUsuario.setId(10);
        carrinhoDoUsuario.setUser(usuarioLogado);
        carrinhoDoUsuario.setAtivo(true);
    }

    private void adicionarItem(Cart cart, Integer productId, String preco, int quantidade) {
        Product product = new Product();
        product.setId(productId);
        product.setProduto("Produto " + productId);
        product.setPreco(new BigDecimal(preco));

        CartItem item = new CartItem();
        item.setCart(cart);
        item.setProduct(product);
        item.setQuantidade(quantidade);
        cart.getItens().add(item);
        when(productRepository.baixarEstoque(productId, quantidade)).thenReturn(1);
    }

    private Order buildPedido(StatusPedidoEnum status) {
        Order pedido = new Order();
        pedido.setId(PEDIDO_ID);
        pedido.setUser(usuarioLogado);
        pedido.setSubtotal(new BigDecimal("50.00"));
        ReflectionTestUtils.setField(pedido, "statusPedido", status);
        return pedido;
    }

    @Nested
    @DisplayName("cancelOrder - cancelar pedido")
    class CancelOrder {

        @ParameterizedTest(name = "status inicial = {0}")
        @EnumSource(value = StatusPedidoEnum.class, names = {"CRIADO", "PAGO"})
        @DisplayName("O dono consegue cancelar pedido CRIADO ou PAGO, e o status muda de verdade")
        void ownerCanCancel(StatusPedidoEnum statusInicial) throws Exception {
            Order pedido = buildPedido(statusInicial);
            when(orderRepository.findByIdAndUserIdForUpdate(PEDIDO_ID, USUARIO_LOGADO_ID)).thenReturn(Optional.of(pedido));

            OrderResponseDto response = orderService.cancelOrder(PEDIDO_ID, USUARIO_LOGADO_ID, NAO_ADMIN);

            assertThat(pedido.getStatusPedido()).isEqualTo(StatusPedidoEnum.CANCELADO);
            assertThat(response.statusPedido()).isEqualTo(StatusPedidoEnum.CANCELADO);
        }

        @ParameterizedTest(name = "status atual = {0}")
        @EnumSource(value = StatusPedidoEnum.class, names = {"ENVIADO", "ENTREGUE", "CANCELADO"})
        @DisplayName("NÃO deve cancelar pedido já enviado, entregue ou cancelado")
        void cannotCancelAfterShipping(StatusPedidoEnum statusAtual) {
            Order pedido = buildPedido(statusAtual);
            when(orderRepository.findByIdAndUserIdForUpdate(PEDIDO_ID, USUARIO_LOGADO_ID)).thenReturn(Optional.of(pedido));

            assertThatThrownBy(() -> orderService.cancelOrder(PEDIDO_ID, USUARIO_LOGADO_ID, NAO_ADMIN))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Only created or paid orders can be canceled");

            assertThat(pedido.getStatusPedido()).isEqualTo(statusAtual);
        }

        @Test
        @DisplayName("Segurança: outro usuário NÃO consegue cancelar o pedido alheio")
        void otherUserCannotCancel() {
            Order pedido = buildPedido(StatusPedidoEnum.CRIADO);
            when(orderRepository.findByIdAndUserIdForUpdate(PEDIDO_ID, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.cancelOrder(PEDIDO_ID, OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(OrderNotFoundEx.class);

            verify(orderRepository, never()).findByIdForUpdate(any());
            assertThat(pedido.getStatusPedido()).isEqualTo(StatusPedidoEnum.CRIADO);
        }

        @Test
        @DisplayName("Admin consegue cancelar pedido de qualquer usuário")
        void adminCanCancelAnyOrder() throws Exception {
            Order pedido = buildPedido(StatusPedidoEnum.PAGO);
            when(orderRepository.findByIdForUpdate(PEDIDO_ID)).thenReturn(Optional.of(pedido));

            orderService.cancelOrder(PEDIDO_ID, OUTRO_USUARIO_ID, ADMIN);

            assertThat(pedido.getStatusPedido()).isEqualTo(StatusPedidoEnum.CANCELADO);
        }
    }

    @Nested
    @DisplayName("getOrderById - buscar pedido")
    class GetOrderById {

        @Test
        @DisplayName("O dono consegue ver o próprio pedido")
        void ownerCanRead() throws Exception {
            when(orderRepository.findByIdAndUserId(PEDIDO_ID, USUARIO_LOGADO_ID))
                    .thenReturn(Optional.of(buildPedido(StatusPedidoEnum.CRIADO)));

            OrderResponseDto response = orderService.getOrderById(PEDIDO_ID, USUARIO_LOGADO_ID, NAO_ADMIN);

            assertThat(response.id()).isEqualTo(PEDIDO_ID);
        }

        @Test
        @DisplayName("Segurança: outro usuário NÃO consegue ver o pedido alheio")
        void otherUserCannotRead() {
            when(orderRepository.findByIdAndUserId(PEDIDO_ID, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.getOrderById(PEDIDO_ID, OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(OrderNotFoundEx.class);

            verify(orderRepository, never()).findById(any());
        }
    }

    @Nested
    @DisplayName("createOrder - criar pedido a partir do carrinho")
    class CreateOrder {

        @Test
        @DisplayName("Deve lançar BadRequestEx e não salvar quando não há estoque suficiente")
        void shouldThrowWhenOutOfStock() {
            adicionarItem(carrinhoDoUsuario, 100, "10.00", 2);
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(usuarioLogado));
            when(cartRepository.findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(carrinhoDoUsuario));
            when(productRepository.baixarEstoque(100, 2)).thenReturn(0);

            assertThatThrownBy(() -> orderService.createOrder(USUARIO_LOGADO_ID))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Insufficient stock for Produto 100");

            verify(orderRepository, never()).save(any());
            verifyNoInteractions(cartItemRepository);
        }

        @Test
        @DisplayName("Segurança: deve usar SOMENTE o carrinho do usuário logado (id vindo do token)")
        void shouldUseOnlyLoggedUserCart() throws Exception {
            adicionarItem(carrinhoDoUsuario, 100, "10.00", 2);
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(usuarioLogado));
            when(cartRepository.findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(carrinhoDoUsuario));
            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            orderService.createOrder(USUARIO_LOGADO_ID);

            // O carrinho foi buscado pelo id do usuário logado, e por nenhum outro
            verify(cartRepository).findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID);
            verifyNoMoreInteractions(cartRepository);
        }

        @Test
        @DisplayName("Deve criar o pedido do usuário logado com itens, subtotal e status inicial")
        void shouldCreateOrder() throws Exception {
            adicionarItem(carrinhoDoUsuario, 100, "10.00", 2);  // 20.00
            adicionarItem(carrinhoDoUsuario, 200, "5.50", 3);   // 16.50
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(usuarioLogado));
            when(cartRepository.findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(carrinhoDoUsuario));
            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            OrderResponseDto response = orderService.createOrder(USUARIO_LOGADO_ID);

            ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
            verify(orderRepository).save(captor.capture());
            Order salvo = captor.getValue();

            assertThat(salvo.getUser()).isSameAs(usuarioLogado);
            assertThat(salvo.getItems()).hasSize(2);
            assertThat(salvo.getSubtotal()).isEqualByComparingTo("36.50");
            assertThat(response.userId()).isEqualTo(USUARIO_LOGADO_ID);
            assertThat(response.subtotal()).isEqualByComparingTo("36.50");
        }

        @Test
        @DisplayName("Segurança: o JSON do pedido NÃO pode conter a senha (hash) nem o objeto User")
        void orderJsonMustNotExposeUserData() throws Exception {
            usuarioLogado.setEmail("cliente@teste.com");
            usuarioLogado.setPassword("$2a$10$HASH_SECRETO_DO_CLIENTE");
            adicionarItem(carrinhoDoUsuario, 100, "10.00", 2);
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(usuarioLogado));
            when(cartRepository.findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(carrinhoDoUsuario));
            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            OrderResponseDto response = orderService.createOrder(USUARIO_LOGADO_ID);
            String json = JsonMapper.builder().build().writeValueAsString(response);

            // Os itens continuam aparecendo, só com os campos públicos
            assertThat(json).contains("\"nomeProduct\":\"Produto 100\"");
            // Nada do usuário pode aparecer (antes vazava via item -> order -> user)
            assertThat(json)
                    .doesNotContain("HASH_SECRETO_DO_CLIENTE")
                    .doesNotContain("password")
                    .doesNotContain("cliente@teste.com");
        }

        @Test
        @DisplayName("Deve esvaziar o carrinho do usuário depois de gerar o pedido")
        void shouldClearCartAfterOrder() throws Exception {
            adicionarItem(carrinhoDoUsuario, 100, "10.00", 1);
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(usuarioLogado));
            when(cartRepository.findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(carrinhoDoUsuario));
            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            orderService.createOrder(USUARIO_LOGADO_ID);

            verify(cartItemRepository).deleteAll(carrinhoDoUsuario.getItens());
            assertThat(carrinhoDoUsuario.getItens()).isEmpty();
        }

        @Test
        @DisplayName("Deve lançar BadRequestEx e não salvar quando o carrinho está vazio")
        void shouldThrowWhenCartIsEmpty() {
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(usuarioLogado));
            when(cartRepository.findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(carrinhoDoUsuario));

            assertThatThrownBy(() -> orderService.createOrder(USUARIO_LOGADO_ID))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Cart is empty");

            verify(orderRepository, never()).save(any());
            verifyNoInteractions(cartItemRepository);
        }

        @Test
        @DisplayName("Deve lançar CartNotFoundEx quando o usuário logado não tem carrinho ativo")
        void shouldThrowWhenCartNotFound() {
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.of(usuarioLogado));
            when(cartRepository.findByUserIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.createOrder(USUARIO_LOGADO_ID))
                    .isInstanceOf(CartNotFoundEx.class);

            verify(orderRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar UserNotFoundEx e nem olhar carrinho quando o usuário não existe ou está inativo")
        void shouldThrowWhenUserNotFound() {
            when(userRepository.findByIdAndAtivoTrue(USUARIO_LOGADO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.createOrder(USUARIO_LOGADO_ID))
                    .isInstanceOf(UserNotFoundEx.class);

            verifyNoInteractions(cartRepository, orderRepository, cartItemRepository);
        }
    }
}
