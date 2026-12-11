package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponseDto(
        Integer id,
        Integer productId,
        String nomeProduct,
        BigDecimal precoUnitario,
        Integer quantidade,
        BigDecimal subtotal

) {

    // Converte a entidade em DTO copiando só os campos públicos (nunca expõe o Order/User inteiros)
    public static OrderItemResponseDto from(OrderItem orderItem) {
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
