package com.br.ShopTech.dtoResponse;

import java.util.List;

public record CartResponseDto(
        Integer id,
        Integer userId,
        List<CartItemResponseDto> itens
) {

}
