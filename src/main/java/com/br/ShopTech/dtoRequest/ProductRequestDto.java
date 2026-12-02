package com.br.ShopTech.dtoRequest;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
    private String produto;

    @NotBlank
    private String descricao;

    @NotNull
    private BigDecimal preco;

    private List<ItensCategoriaDto> itensCategoria;
}
