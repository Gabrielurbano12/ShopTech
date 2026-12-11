package com.br.ShopTech.controller;

import com.br.ShopTech.dtoRequest.CartRequestDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.service.CartService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Sobe um contexto Spring mínimo (sem banco, sem servidor web) só com o CartController
 * e a segurança de métodos ligada, para provar que o @PreAuthorize funciona de verdade.
 */
@SpringJUnitConfig(CartControllerSecurityTest.Config.class)
class CartControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        CartService cartService() {
            return mock(CartService.class);
        }

        @Bean
        CartController cartController(CartService cartService) {
            return new CartController(cartService);
        }
    }

    @Autowired
    private CartController cartController;

    @Autowired
    private CartService cartService;

    @BeforeEach
    void resetMock() {
        reset(cartService);
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    private void logarComo(String role) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "alguem@teste.com", null, List.of(new SimpleGrantedAuthority(role))));
    }

    private CartRequestDto novoDono(int userId) {
        CartRequestDto dto = new CartRequestDto();
        dto.setUserId(userId);
        return dto;
    }

    @Test
    @DisplayName("Segurança: usuário comum NÃO pode transferir carrinho (403)")
    void commonUserCannotTransfer() {
        logarComo("ROLE_ALUNO");

        assertThatThrownBy(() -> cartController.transferCart(1, novoDono(7)))
                .isInstanceOf(AccessDeniedException.class);

        // O service nem chega a ser chamado
        verifyNoInteractions(cartService);
    }

    @Test
    @DisplayName("Admin pode transferir carrinho, usando o userId do corpo da requisição")
    void adminCanTransfer() throws Exception {
        logarComo("ROLE_ADMIN");
        CartResponseDto esperado = new CartResponseDto(1, 7, List.of());
        when(cartService.transferCart(1, 7)).thenReturn(esperado);

        CartResponseDto result = cartController.transferCart(1, novoDono(7));

        assertThat(result).isSameAs(esperado);
        verify(cartService).transferCart(1, 7);
        verify(cartService, never()).transferCart(anyInt(), eq(1)); // não confundiu cartId com userId
    }

    @Test
    @DisplayName("Buscar carrinho por usuário: admin recebe o carrinho do usuário DA URL (não o próprio)")
    void adminGetsCartOfUserFromUrl() throws Exception {
        logarComo("ROLE_ADMIN");
        CartResponseDto carrinhoDoUsuario7 = new CartResponseDto(3, 7, List.of());
        when(cartService.findCartByUser(7)).thenReturn(carrinhoDoUsuario7);

        CartResponseDto result = cartController.getCartByUserId(7);

        assertThat(result.userId()).isEqualTo(7);
        verify(cartService).findCartByUser(7);
        verifyNoMoreInteractions(cartService); // nenhuma outra busca (ex.: pelo id do admin)
    }

    @Test
    @DisplayName("Segurança: usuário comum NÃO pode buscar carrinho de outro usuário pela rota de admin (403)")
    void commonUserCannotGetCartByUserId() {
        logarComo("ROLE_ALUNO");

        assertThatThrownBy(() -> cartController.getCartByUserId(7))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(cartService);
    }
}
