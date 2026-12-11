package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.Category;
import lombok.Builder;

@Builder
public record CategoryResponseDto(
        Integer id,
        String categoria,
        String descricao
) {
    // Conversão centralizada: usada pelo CategoryService e pelo ProductResponseDto
    public static CategoryResponseDto from(Category category) {
        return new CategoryResponseDto(
                category.getId(),
                category.getCategoria(),
                category.getDescricao()
        );
    }
}
