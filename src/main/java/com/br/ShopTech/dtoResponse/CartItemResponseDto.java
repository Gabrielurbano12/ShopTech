package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.Product;
import jakarta.persistence.criteria.CriteriaBuilder;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record CartItemResponseDto(
        Integer id,
        Integer cartId,
        Integer productId,
        String nomeProduto,
        Integer quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal

) {

}
