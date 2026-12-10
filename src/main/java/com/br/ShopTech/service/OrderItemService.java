package com.br.ShopTech.service;

import com.br.ShopTech.database.model.*;
import com.br.ShopTech.database.repository.IOrderItemRepository;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.database.repository.IProductRepository;
import com.br.ShopTech.dtoRequest.OrderItemRequestDto;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.OrderItemAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.*;
import enums.StatusPedidoEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderItemService {

    private final IOrderItemRepository orderItemRepository;
    private final IProductRepository productRepository;
    private final IOrderRepository orderRepository;

    @Transactional
    public OrderItemResponseDto createOrderItem(OrderItemRequestDto orderItemRequestDto, Integer orderId,Integer userId) throws OrderNotFoundEx, OrderItemAlreadyExistsEx {
        // Garante que exista pedido e produto
       Order order = orderRepository.findByIdAndUserId(orderId,userId)
                       .orElseThrow(()->new OrderNotFoundEx("Order Not Found"));

        validarPedidoEditavel(order);

        Product product = productRepository.findByIdAndAtivoTrue(orderItemRequestDto.getProductId())
                .orElseThrow(()->new ProductNotFoundEx("Product Not Found"));


        if(orderItemRepository.existsByOrderIdAndProductId(orderId, product.getId()))
            throw new OrderItemAlreadyExistsEx("Product already in order");

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(order);
        orderItem.setProduct(product);
        orderItem.setNomeProduct(product.getProduto());
        orderItem.setPrecoUnitario(product.getPreco());
        orderItem.setQuantidade(orderItemRequestDto.getQuantidade());
        orderItem.setSubtotal(calcularSubtotal(product.getPreco(),orderItemRequestDto.getQuantidade()));


        OrderItem orderItemSaved = orderItemRepository.save(orderItem);
        recalcularSubtotalPedido(order);
        return toResponse(orderItemSaved);

    }

    @Transactional
    public OrderItemResponseDto updateOrderItem(OrderItemRequestDto dto, Integer id,Integer userId,Integer orderId,boolean isAdmin) throws OrderItemNotFoundEx,CartItemNotFoundEx {
        OrderItem orderItem = findOrderItemForUser(id,userId,orderId,isAdmin);

        validarPedidoEditavel(orderItem.getOrder());

        orderItem.setQuantidade(dto.getQuantidade());
        orderItem.setSubtotal(calcularSubtotal(orderItem.getPrecoUnitario(),dto.getQuantidade()));
        orderItemRepository.saveAndFlush(orderItem);   //Flush para soma enxergar a alteracao
        recalcularSubtotalPedido(orderItem.getOrder());
        return toResponse(orderItem);

    }

    @Transactional
    public void deleteOrderItem(Integer id,Integer userId,Integer orderId,boolean isAdmin) throws OrderItemNotFoundEx, CartItemNotFoundEx {
        OrderItem orderItem = findOrderItemForUser(id,userId,orderId,isAdmin);

        validarPedidoEditavel(orderItem.getOrder());

        Order order = orderItem.getOrder();
        orderItemRepository.delete(orderItem);
        orderItemRepository.flush();
        recalcularSubtotalPedido(order);

    }
    @Transactional(readOnly = true)
    public OrderItemResponseDto getOrderItemById(Integer id, Integer orderId, Integer userId, boolean isAdmin)
            throws OrderItemNotFoundEx, OrderNotFoundEx {

        // 1. o pedido é deste usuário?
        if (!isAdmin) {
            orderRepository.findByIdAndUserId(orderId, userId)
                    .orElseThrow(() -> new OrderNotFoundEx("Order not found"));
        }

        // 2. o item é deste pedido?
        OrderItem item = orderItemRepository.findByIdAndOrderId(id, orderId)
                .orElseThrow(() -> new OrderItemNotFoundEx("Order item not found"));

        return toResponse(item);
    }


    @Transactional(readOnly = true)
    public Page<OrderItemResponseDto> findAllOrderItemsByOrderId(Pageable pageable, Integer orderId) {
        return orderItemRepository.findByOrderId(pageable, orderId)
                .map(this::toResponse);
    }


    private OrderItem findOrderItemById(Integer id) throws OrderItemNotFoundEx {
        return orderItemRepository.findById(id)
                .orElseThrow(()->new OrderItemNotFoundEx("Order Item Not Found"));
    }

    private OrderItem findOrderItemForUser(Integer id, Integer cartId, Integer userId, boolean isAdmin)
            throws OrderItemNotFoundEx {
        Optional<OrderItem> found = isAdmin
                ? orderItemRepository.findById(id)
                : orderItemRepository.findByIdAndOrderId(cartId, userId);

        return found.orElseThrow(() -> new OrderItemNotFoundEx("Item do pedido não encontrado"));
    }

    private BigDecimal calcularSubtotal(BigDecimal precoUnitario, Integer quantidade) {
        return precoUnitario.multiply(new BigDecimal(quantidade));
    }

    private void recalcularSubtotalPedido(Order order) {
        BigDecimal soma = orderItemRepository.findByOrderId(order.getId()).stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setSubtotal(soma);
    }

    private void validarPedidoEditavel(Order order) {
        if (order.getStatusPedido() != StatusPedidoEnum.PENDENTE) {
            throw new BadRequestEx("Order cannot be changed");
        }
    }

    private OrderItemResponseDto toResponse(OrderItem orderItem){
        return new OrderItemResponseDto(
                orderItem.getId(),
                orderItem.getProduct().getId(),
                orderItem.getNomeProduct(),
                orderItem.getPrecoUnitario(),
                orderItem.getQuantidade(),
                orderItem.getSubtotal()
        );
    }

}
