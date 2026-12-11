package com.br.ShopTech.dtoResponse;

import jakarta.validation.constraints.Positive;

// Os dois campos são opcionais (o service só altera o que vier preenchido),
// mas, se vierem, precisam ser positivos
public record AlterarItemDto(
       @Positive Integer productId,
       @Positive Integer quantidade
) {
}
