package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString
@Builder
public class ItemProdutoDto {
    @NotNull
    @Positive
    private Integer productId;

    @NotNull
    @Positive
    private Integer quantidade;
}
