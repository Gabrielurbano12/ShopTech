package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.Category;

import java.math.BigDecimal;
import java.util.Set;

public record ProductResponseDto(
        Integer id,
        String produto,
        String descicao,
        BigDecimal preco,
        Set<Category> categorias
) {
}
