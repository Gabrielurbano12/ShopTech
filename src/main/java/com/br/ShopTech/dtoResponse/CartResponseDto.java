package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.CartItem;

import java.math.BigDecimal;
import java.util.Set;

public record CartResponseDto(
        Integer id,
        Integer userId,
        Set<CartItem> items
) {

}
