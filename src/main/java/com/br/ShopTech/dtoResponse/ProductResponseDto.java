package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.Product;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

// Só dados simples e outros DTOs: nenhuma entidade JPA "escapa" para a resposta.
// (Antes carregava Set<Category>, entidades lazy que só viravam JSON porque o
//  open-in-view mantinha a sessão do Hibernate aberta até o fim da requisição.)
public record ProductResponseDto(
        Integer id,
        String produto,
        String descricao,
        BigDecimal preco,
        List<CategoryResponseDto> categorias
) {
    // Deve ser chamado dentro da transação do service (lê a coleção lazy de categorias)
    public static ProductResponseDto from(Product product) {
        return new ProductResponseDto(
                product.getId(),
                product.getProduto(),
                product.getDescricao(),
                product.getPreco(),
                product.getCategorias().stream()
                        .sorted(Comparator.comparing(c -> c.getId())) // ordem estável no JSON
                        .map(CategoryResponseDto::from)
                        .toList()
        );
    }
}
