package com.br.ShopTech.dtoRequest;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryRequestDto {

    @NotBlank
    @Size(max = 255)
    private String categoria;

    @NotBlank
    @Size(max = 255)
    private String descricao;
}
