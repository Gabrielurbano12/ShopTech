package com.br.ShopTech.dtoRequest;


import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductRequestDto {

    @NotBlank
    @Size(max = 255)
    private String produto;

    @NotBlank
    @Size(max = 255)
    private String descricao;

    // Preço tem que ser maior que zero e ter no máximo 2 casas decimais (centavos)
    @NotNull
    @Positive
    @Digits(integer = 8, fraction = 2)
    private BigDecimal preco;

    // @Valid faz a validação "entrar" na lista e checar cada ItensCategoryDto
    @NotEmpty(message = "O produto deve ter ao menos uma categoria")
    @Valid
    private List<ItensCategoryDto> itensCategoria;
}
