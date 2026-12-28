package com.br.ShopTech.service;

import com.br.ShopTech.database.model.*;
import com.br.ShopTech.database.repository.ICartItemRepository;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.dtoResponse.OrderResponseDto;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import com.br.ShopTech.database.repository.IProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;



@Service
@RequiredArgsConstructor
public class OrderService {

    private final IOrderRepository orderRepository;
    private final IUserRepository userRepository;
    private final IProductRepository productRepository;
    private final ICartRepository cartRepository;
    private final ICartItemRepository cartItemRepository;

    @Transactional
    public OrderResponseDto createOrder(Integer userId) throws UserNotFoundEx, CartNotFoundEx {
        User user = userRepository.findByIdAndAtivoTrue(userId)
                .orElseThrow(()-> new UserNotFoundEx("User not found"));

        // O carrinho é sempre o do usuário autenticado (vindo do token), nunca de um id enviado pelo cliente
        Cart cart = cartRepository.findByUserIdAndAtivoTrue(userId)
                .orElseThrow(()-> new CartNotFoundEx("Cart not found"));

        if (cart.getItens().isEmpty()) {
            throw new BadRequestEx("Cart is empty");
        }

        // Baixa o estoque sempre na ordem do id, para duas compras não travarem uma à outra
        List<CartItem> itensOrdenados = cart.getItens().stream()
                .sorted(Comparator.comparing((CartItem item) -> item.getProduct().getId()))
                .toList();

        for (CartItem item : itensOrdenados) {
            int linhasAlteradas = productRepository.baixarEstoque(
                    item.getProduct().getId(), item.getQuantidade());

            if (linhasAlteradas == 0) {
                throw new BadRequestEx("Insufficient stock for " + item.getProduct().getProduto());
            }
        }

        Order order = new Order();
        order.setUser(user);

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem cartItem : cart.getItens()) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setNomeProduct(cartItem.getProduct().getProduto());
            orderItem.setPrecoUnitario(cartItem.getProduct().getPreco());
            orderItem.setQuantidade(cartItem.getQuantidade());
            orderItem.setSubtotal(orderItem.getPrecoUnitario()
                    .multiply(BigDecimal.valueOf(orderItem.getQuantidade())));

            order.getItems().add(orderItem);
            subtotal = subtotal.add(orderItem.getSubtotal());
        }

        order.setSubtotal(subtotal);

        Order saved = orderRepository.save(order);

        cartItemRepository.deleteAll(cart.getItens());
        cart.getItens().clear();

        return toResponse(saved);
    }

    @Transactional
    public OrderResponseDto cancelOrder(Integer id,Integer userId,boolean isAdmin) throws OrderNotFoundEx {
        Order order = (isAdmin
                ? orderRepository.findByIdForUpdate(id)
                : orderRepository.findByIdAndUserIdForUpdate(id, userId))
                .orElseThrow(() -> new OrderNotFoundEx("Order not found"));

        // A regra de "quem pode ser cancelado" mora na entidade (CRIADO ou PAGO)
        order.cancelar();

        // Devolve na mesma ordem usada na compra: pelo id do produto
        List<OrderItem> itensOrdenados = order.getItems().stream()
                .sorted(Comparator.comparing((OrderItem item) -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : itensOrdenados) {
            productRepository.devolverEstoque(item.getProduct().getId(), item.getQuantidade());
        }

        return toResponse(order);
    }

    @Transactional
    public OrderResponseDto shipOrder(Integer id) throws OrderNotFoundEx {
        Order order = findOrderById(id);

        order.enviar();

        return toResponse(order);
    }

    @Transactional
    public OrderResponseDto deliverOrder(Integer orderId) throws OrderNotFoundEx {
        Order order = findOrderById(orderId);

        order.entregar();

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponseDto> getOrders(Pageable pageable) {
        return  orderRepository.findAll(pageable)
                .map(this::toResponse);


    }

    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(Integer orderId, Integer userId, boolean isAdmin) throws OrderNotFoundEx {
        return toResponse(findOrderForUser(orderId, userId, isAdmin));
    }

    private Order findOrderById(Integer orderId) throws OrderNotFoundEx {
        return orderRepository.findById(orderId)
                .orElseThrow(()->new OrderNotFoundEx("Order not found"));

    }
    // Busca o pedido "em nome de" alguém: admin vê qualquer pedido, usuário comum só os seus
    private Order findOrderForUser(Integer orderId, Integer userId, boolean isAdmin) throws OrderNotFoundEx {
        return (isAdmin
                ? orderRepository.findById(orderId)
                : orderRepository.findByIdAndUserId(orderId, userId))
                .orElseThrow(() -> new OrderNotFoundEx("Order not found"));
    }

    private OrderResponseDto toResponse(Order order) {
        return new OrderResponseDto(
                order.getId(),
                order.getUser().getId(),
                order.getSubtotal(),
                order.getStatusPedido(),
                order.getItems().stream()
                        .map(OrderItemResponseDto::from)
                        .toList(),
                order.getDataCadastro()

        );
    }

}
