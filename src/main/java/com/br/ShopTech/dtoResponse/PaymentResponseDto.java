package com.br.ShopTech.dtoResponse;

import enums.FormaPagamentoEnum;
import enums.StatusPagamentoEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponseDto(
        Integer id,
        Integer orderId,
        Integer userId,
        BigDecimal valor,
        FormaPagamentoEnum formaPagamento,
        StatusPagamentoEnum status,
        String motivoRecusa,
        // Id do admin que decidiu: só é preenchido quando quem consulta também é admin
        Integer decididoPorId,
        LocalDateTime dataDecisao,
        LocalDateTime dataCadastro
) {
}
