package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.Product;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;


public record ProductResponseDto(
        Integer id,
        String produto,
        String descricao,
        BigDecimal preco,
        Integer estoque,
        List<CategoryResponseDto> categorias
) {
    // Deve ser chamado dentro da transação do service (lê a coleção lazy de categorias)
    public static ProductResponseDto from(Product product) {
        return new ProductResponseDto(
                product.getId(),
                product.getProduto(),
                product.getDescricao(),
                product.getPreco(),
                product.getEstoque(),
                product.getCategorias().stream()
                        .sorted(Comparator.comparing(c -> c.getId())) // ordem estável no JSON
                        .map(CategoryResponseDto::from)
                        .toList()
        );
    }
}
