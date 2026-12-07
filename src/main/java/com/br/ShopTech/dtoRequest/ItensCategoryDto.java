package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItensCategoryDto {

    @NotNull
    private Integer categoryId;
}
