package com.br.ShopTech.exceptionTooManyRequests;

import lombok.Getter;

// Lançada quando um e-mail excede o limite de tentativas de login (429 Too Many Requests)
@Getter
public class TooManyLoginAttemptsEx extends RuntimeException {

    // Quantos segundos faltam para poder tentar de novo (vai no cabeçalho Retry-After)
    private final long retryAfterSeconds;

    public TooManyLoginAttemptsEx(long retryAfterSeconds) {
        super("Too many login attempts. Try again later");
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
