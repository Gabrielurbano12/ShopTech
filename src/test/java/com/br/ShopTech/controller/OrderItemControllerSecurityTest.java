package com.br.ShopTech.controller;

import com.br.ShopTech.database.model.Roles;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.service.OrderItemService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Contexto Spring mínimo com a segurança de métodos LIGADA (como na aplicação real),
 * para garantir que nenhum @PreAuthorize barra o dono do pedido.
 */
@SpringJUnitConfig(OrderItemControllerSecurityTest.Config.class)
class OrderItemControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        OrderItemService orderItemService() {
            return mock(OrderItemService.class);
        }

        @Bean
        OrderItemController orderItemController(OrderItemService orderItemService) {
            return new OrderItemController(orderItemService);
        }
    }

    private static final Pageable PAGINA = PageRequest.of(0, 20);

    @Autowired
    private OrderItemController controller;

    @Autowired
    private OrderItemService orderItemService;

    @BeforeEach
    void resetMock() {
        reset(orderItemService);
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    private User logarComo(int id, String role) {
        User user = new User();
        user.setId(id);
        user.getRoles().add(Roles.builder().nome(role).build());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        return user;
    }

    private Page<OrderItemResponseDto> umItem() {
        return new PageImpl<>(List.of(new OrderItemResponseDto(
                12, 1, "Teclado", new BigDecimal("100.00"), 1, new BigDecimal("100.00"))));
    }

    @Test
    @DisplayName("Usuário comum, DONO do pedido, consegue listar os itens (antes: 403)")
    void ownerCanListItems() throws Exception {
        User dono = logarComo(3, "ROLE_ALUNO");
        when(orderItemService.findAllOrderItemsByOrderId(PAGINA, 7, 3, false)).thenReturn(umItem());

        Page<OrderItemResponseDto> itens = controller.getOrderItems(PAGINA, 7, dono);

        assertThat(itens.getContent()).extracting(OrderItemResponseDto::nomeProduct).containsExactly("Teclado");
    }

    @Test
    @DisplayName("Segurança: usuário comum pedindo itens de pedido ALHEIO recebe 404 (o service checa o dono)")
    void otherUserGetsNotFound() throws Exception {
        User intruso = logarComo(8, "ROLE_ALUNO");
        when(orderItemService.findAllOrderItemsByOrderId(PAGINA, 7, 8, false))
                .thenThrow(new OrderNotFoundEx("Order not found"));

        assertThatThrownBy(() -> controller.getOrderItems(PAGINA, 7, intruso))
                .isInstanceOf(OrderNotFoundEx.class);
    }

    @Test
    @DisplayName("Admin continua listando itens de qualquer pedido")
    void adminCanListAnyOrder() throws Exception {
        User admin = logarComo(1, "ROLE_ADMIN");
        when(orderItemService.findAllOrderItemsByOrderId(PAGINA, 7, 1, true)).thenReturn(umItem());

        assertThat(controller.getOrderItems(PAGINA, 7, admin).getContent()).hasSize(1);
    }
}
