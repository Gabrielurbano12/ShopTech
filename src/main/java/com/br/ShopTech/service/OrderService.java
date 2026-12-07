package com.br.ShopTech.service;

import com.br.ShopTech.database.model.*;
import com.br.ShopTech.database.repository.ICartItemRepository;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoRequest.OrderRequestDto;
import com.br.ShopTech.dtoResponse.CartItemResponseDto;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.dtoResponse.OrderResponseDto;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;


@Service
@AllArgsConstructor
public class OrderService {

    private IOrderRepository orderRepository;
    private IUserRepository userRepository;
    private ICartRepository cartRepository;
    private ICartItemRepository cartItemRepository;

    @Transactional
    public OrderResponseDto createOrder(OrderRequestDto dto) throws UserNotFoundEx, CartNotFoundEx {

        User user = userRepository.findByIdAndAtivoTrue(dto.getUserId())
                .orElseThrow(()-> new UserNotFoundEx("User not found"));

        Cart cart = cartRepository.findByUserIdAndAtivoTrue(dto.getUserId())
                .orElseThrow(()-> new CartNotFoundEx("Cart Not Found"));

        if (cart.getItems().isEmpty()) {
            throw new BadRequestEx("Cart is empty");
        }

        Order order = new Order();
        order.setUser(user);

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem cartItem : cart.getItems()) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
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

        cartItemRepository.deleteAll(cart.getItems());
        cart.getItems().clear();

        return toResponse(saved);
    }

    @Transactional
    public OrderResponseDto cancelOrder(Integer id) throws OrderNotFoundEx {
        Order order = findOrderById(id);

        order.cancelar();

        return toResponse(order);


    }

    @Transactional
    public OrderResponseDto shipOrder(Integer id) throws OrderNotFoundEx {
        Order order = findOrderById(id);

        order.enviar();

        return toResponse(order);
    }

    @Transactional
    public OrderResponseDto delieverOrder(Integer id) throws OrderNotFoundEx {
        Order order = findOrderById(id);

        order.entregar();

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponseDto> getOrders(Pageable pageable) {
        return  orderRepository.findAll(pageable)
                .map(this::toResponse);


    }

    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(Integer id) throws OrderNotFoundEx {
        return toResponse(findOrderById(id));

    }

    private Order findOrderById(Integer id) throws OrderNotFoundEx {
        return orderRepository.findById(id)
                .orElseThrow(()->new OrderNotFoundEx("Order Not Found"));

    }

    private OrderResponseDto toResponse(Order order) {
        return new OrderResponseDto(
                order.getId(),
                order.getUser().getId(),
                order.getSubtotal(),
                order.getStatusPedido(),
                order.getItems(),
                order.getDataCadastro()

        );
    }


}
