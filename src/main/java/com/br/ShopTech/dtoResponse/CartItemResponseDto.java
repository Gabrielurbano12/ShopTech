package com.br.ShopTech.dtoResponse;

import jakarta.persistence.criteria.CriteriaBuilder;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record CartItemResponseDto(
        Integer id,
        Integer cartId,
        Integer productId,
        Integer quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal

) {
}
