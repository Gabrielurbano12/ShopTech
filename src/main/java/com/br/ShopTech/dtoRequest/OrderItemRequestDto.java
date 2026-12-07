package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class OrderItemRequestDto {

    @NotNull
    private Integer orderId;


}
