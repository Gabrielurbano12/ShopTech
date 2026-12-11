package com.br.ShopTech.exceptionNotFound;

import com.br.ShopTech.exceptionAlreadyExists.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionMessageTest {

    // Cada item: o construtor da exceção, como função "String -> exceção"
    // (BadRequestEx::new é uma referência a construtor: equivale a msg -> new BadRequestEx(msg))
    static Stream<Function<String, Exception>> construtores() {
        return Stream.of(
                BadRequestEx::new,
                CartItemNotFoundEx::new,
                CartNotFoundEx::new,
                CategoryNotFoundEx::new,
                OrderItemNotFoundEx::new,
                OrderNotFoundEx::new,
                ProductNotFoundEx::new,
                UserNotFoundEx::new,
                CartAlreadyExistsEx::new,
                CategoryAlreadyExistsEx::new,
                EmailAlreadyExistsEx::new,
                OrderItemAlreadyExistsEx::new,
                ProductAlreadyExistsEx::new);
    }

    @ParameterizedTest
    @MethodSource("construtores")
    void exceptionKeepsTheMessageItReceives(Function<String, Exception> construtor) {
        Exception ex = construtor.apply("mensagem específica do caso");

        assertThat(ex.getMessage())
                .as(ex.getClass().getSimpleName() + " deve usar a mensagem recebida, não um texto fixo")
                .isEqualTo("mensagem específica do caso");
    }
}
