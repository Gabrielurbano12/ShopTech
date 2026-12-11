package com.br.ShopTech.dtoRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString
@Builder
public class CartItemRequestDto {

    // @Valid faz a validação "entrar" na lista e checar cada ItemProdutoDto
    // (productId e quantidade obrigatórios e positivos)
    @NotEmpty
    @Valid
    private List<ItemProdutoDto> itens;


}
