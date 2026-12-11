package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class OrderItemRequestDto {

    @NotNull
    @Positive
    private Integer productId;

    @NotNull
    @Positive
    private Integer quantidade;


}
