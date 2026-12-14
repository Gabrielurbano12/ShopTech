package com.br.ShopTech.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regra da API conferida em TODOS os controllers, via reflexão
 * (o código lendo as próprias anotações):
 * 201 Created só faz sentido quando algo novo é criado (POST); alterar (PUT/PATCH) não cria nada.
 */
class HttpStatusConventionTest {

    private static final List<Class<?>> CONTROLLERS = List.of(
            AuthController.class, CartController.class, CartItemController.class,
            CategoryController.class, OrderController.class, OrderItemController.class,
            PaymentController.class, ProductController.class, UserController.class);

    @Test
    @DisplayName("Nenhum PUT ou PATCH responde 201 Created")
    void putAndPatchNeverReturnCreated() {
        List<String> violacoes = new ArrayList<>();
        for (Class<?> controller : CONTROLLERS) {
            for (Method m : controller.getDeclaredMethods()) {
                boolean alteracao = m.isAnnotationPresent(PutMapping.class) || m.isAnnotationPresent(PatchMapping.class);
                ResponseStatus status = m.getAnnotation(ResponseStatus.class);
                if (alteracao && status != null && status.value() == HttpStatus.CREATED) {
                    violacoes.add(controller.getSimpleName() + "." + m.getName());
                }
            }
        }
        assertThat(violacoes).as("PUT/PATCH respondendo 201").isEmpty();
    }

    @Test
    @DisplayName("Cadastro de usuário responde 201 Created")
    void registerReturnsCreated() throws Exception {
        Method register = AuthController.class.getMethod("register",
                com.br.ShopTech.dtoRequest.RegisterRequestDto.class);

        assertThat(register.isAnnotationPresent(PostMapping.class)).isTrue();
        assertThat(register.getAnnotation(ResponseStatus.class).value()).isEqualTo(HttpStatus.CREATED);
    }
}
