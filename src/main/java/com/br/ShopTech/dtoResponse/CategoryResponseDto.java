package com.br.ShopTech.dtoResponse;

import lombok.Builder;

@Builder
public record CategoryResponseDto(
        Integer id,
        String categoria,
        String descricao
) {

}
