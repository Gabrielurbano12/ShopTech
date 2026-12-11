package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItensCategoryDto {

    @NotNull
    @Positive
    private Integer categoryId;
}
