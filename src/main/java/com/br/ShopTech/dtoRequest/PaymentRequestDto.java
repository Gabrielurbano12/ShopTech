package com.br.ShopTech.dtoRequest;

import enums.FormaPagamentoEnum;
import jakarta.validation.constraints.NotNull;
import lombok.*;

// Só o que o cliente pode escolher. Dono, valor e status NÃO entram aqui de propósito:
// o dono vem do token, o valor vem do pedido e o status começa sempre PENDENTE.
// Também não há (nem deve haver) número de cartão, validade ou CVV.
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequestDto {

    @NotNull
    private Integer orderId;

    @NotNull
    private FormaPagamentoEnum formaPagamento;
}
