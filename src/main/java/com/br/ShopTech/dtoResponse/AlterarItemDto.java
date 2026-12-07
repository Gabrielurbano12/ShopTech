package com.br.ShopTech.dtoResponse;

import jakarta.validation.constraints.NotNull;

public record AlterarItemDto(
       @NotNull Integer productId,
       Integer quantidade
) {
}
