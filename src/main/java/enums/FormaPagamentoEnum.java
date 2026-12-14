package enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum FormaPagamentoEnum {
    PIX, BOLETO, CARTAO;

    @JsonCreator
    public static FormaPagamentoEnum fromJson(String nome) {
        return valueOf(nome);
    }
}
