package com.br.ShopTech.service;

import com.br.ShopTech.database.model.OrderItem;
import com.br.ShopTech.database.repository.IOrderItemRepository;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.exceptionNotFound.OrderItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Itens de pedido são SOMENTE LEITURA: eles nascem do carrinho no momento da compra
// (OrderService.createOrder) e não mudam depois. Para alterar o que vai ser comprado,
// o usuário mexe no carrinho antes de fechar o pedido.
@Service
@RequiredArgsConstructor
public class OrderItemService {

    private final IOrderItemRepository orderItemRepository;
    private final IOrderRepository orderRepository;

    @Transactional(readOnly = true)
    public OrderItemResponseDto getOrderItemById(Integer id, Integer orderId, Integer userId, boolean isAdmin)
            throws OrderItemNotFoundEx, OrderNotFoundEx {
        return toResponse(findOrderItemForUser(id, orderId, userId, isAdmin));
    }

    // Lista os itens de um pedido: o dono vê os do próprio pedido; admin vê de qualquer pedido.
    // Pedido alheio ou inexistente -> 404 (não revela se o pedido de outra pessoa existe)
    @Transactional(readOnly = true)
    public Page<OrderItemResponseDto> findAllOrderItemsByOrderId(Pageable pageable, Integer orderId,
                                                                 Integer userId, boolean isAdmin) throws OrderNotFoundEx {
        boolean podeVer = isAdmin
                ? orderRepository.existsById(orderId)
                : orderRepository.findByIdAndUserId(orderId, userId).isPresent();
        if (!podeVer) {
            throw new OrderNotFoundEx("Order not found");
        }

        return orderItemRepository.findByOrderId(pageable, orderId)
                .map(this::toResponse);
    }

    // Única porta de entrada para buscar um item de pedido "em nome de" alguém.
    // Ordem dos parâmetros padronizada: (id do item, id do pedido, id do usuário, isAdmin)
    private OrderItem findOrderItemForUser(Integer id, Integer orderId, Integer userId, boolean isAdmin)
            throws OrderItemNotFoundEx, OrderNotFoundEx {

        // 1. o pedido é deste usuário? (admin pode ver qualquer pedido)
        if (!isAdmin) {
            orderRepository.findByIdAndUserId(orderId, userId)
                    .orElseThrow(() -> new OrderNotFoundEx("Order not found"));
        }

        // 2. o item é deste pedido? (vale também para admin: impede misturar item e pedido na URL)
        return orderItemRepository.findByIdAndOrderId(id, orderId)
                .orElseThrow(() -> new OrderItemNotFoundEx("Order item not found"));
    }

    // Conversao centralizada no DTO
    private OrderItemResponseDto toResponse(OrderItem orderItem){
        return OrderItemResponseDto.from(orderItem);
    }

}
