package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString
@Builder
public class CartItemRequestDto {

    private Integer cartId;

    @NotEmpty
    private List<ItemProdutoDto> itens;


}
