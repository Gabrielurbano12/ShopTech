package com.br.ShopTech.controller;

import com.br.ShopTech.conflictExceptionHandler.ConflictExceptionHandler;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.service.CartService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Requisições HTTP simuladas para GET /cart/me: confere a ROTA (que "/me" não cai em "/{id}"),
 * que o usuário vem do token e o status de cada resposta.
 */
class CartMeEndpointTest {

    private CartService cartService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        cartService = mock(CartService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CartController(cartService))
                // faz o @AuthenticationPrincipal funcionar (lê o usuário logado do SecurityContext)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new ConflictExceptionHandler())
                .build();
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    private void logarComoUsuario(int id) {
        User user = new User();
        user.setId(id);
        user.setEmail("usuario" + id + "@teste.com");
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, null, List.of()));
    }

    @Test
    @DisplayName("GET /cart/me devolve o carrinho de quem está logado (id vindo do token)")
    void returnsLoggedUserCart() throws Exception {
        logarComoUsuario(3);
        when(cartService.findCartByUser(3)).thenReturn(new CartResponseDto(11, 3, List.of()));

        mockMvc.perform(get("/cart/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.userId").value(3));

        verify(cartService).findCartByUser(3);
        // A rota "/me" não foi confundida com "/{id}" (que chamaria findCartById)
        verifyNoMoreInteractions(cartService);
    }

    @Test
    @DisplayName("Usuários diferentes veem cada um o PRÓPRIO carrinho")
    void eachUserSeesOwnCart() throws Exception {
        when(cartService.findCartByUser(3)).thenReturn(new CartResponseDto(11, 3, List.of()));
        when(cartService.findCartByUser(8)).thenReturn(new CartResponseDto(20, 8, List.of()));

        logarComoUsuario(8);
        mockMvc.perform(get("/cart/me"))
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.userId").value(8));

        verify(cartService, never()).findCartByUser(3);
    }

    @Test
    @DisplayName("Sem carrinho ativo: 404 Cart not found (o cliente sabe que precisa criar um)")
    void noActiveCartReturns404() throws Exception {
        logarComoUsuario(3);
        when(cartService.findCartByUser(3)).thenThrow(new CartNotFoundEx("Cart not found"));

        mockMvc.perform(get("/cart/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Cart not found"));
    }

    @Test
    @DisplayName("GET /cart/{id} com número continua funcionando normalmente")
    void numericIdStillWorks() throws Exception {
        logarComoUsuario(3);
        when(cartService.findCartById(11, 3, false)).thenReturn(new CartResponseDto(11, 3, List.of()));

        mockMvc.perform(get("/cart/11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11));

        verify(cartService, never()).findCartByUser(anyInt());
    }
}
