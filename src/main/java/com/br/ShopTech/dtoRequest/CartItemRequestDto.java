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


    @NotEmpty
    @Valid
    private List<ItemProdutoDto> itens;


}
