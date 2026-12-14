package enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum FormaPagamentoEnum {
    PIX, BOLETO, CARTAO;

    // Só aceita o NOME exato. Sem isto, o Jackson também aceitaria a posição no enum
    // ("formaPagamento": 0 viraria PIX). Valor inválido -> 400 no ConflictExceptionHandler.
    @JsonCreator
    public static FormaPagamentoEnum fromJson(String nome) {
        return valueOf(nome);
    }
}
