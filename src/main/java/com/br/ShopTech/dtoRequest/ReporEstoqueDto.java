package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Quantas unidades chegaram: o valor é SOMADO ao estoque atual
public record ReporEstoqueDto(@NotNull @Positive Integer quantidade) {
}


