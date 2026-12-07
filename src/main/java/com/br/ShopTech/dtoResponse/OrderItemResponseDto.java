package com.br.ShopTech.dtoResponse;

import java.math.BigDecimal;

public record OrderItemResponseDto(
        Integer id,
        Integer productId,
        String nomeProduct,
        BigDecimal precoUnitario,
        Integer quantidade,
        BigDecimal subtotal

) {
}
