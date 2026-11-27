package com.br.ShopTech.dtoRequest;


import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryRequestDto {

    @NotBlank
    private String categoria;

    @NotBlank
    private String descricao;
}
