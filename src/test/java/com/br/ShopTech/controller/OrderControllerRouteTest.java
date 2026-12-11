package com.br.ShopTech.controller;

import com.br.ShopTech.conflictExceptionHandler.ConflictExceptionHandler;
import com.br.ShopTech.dtoResponse.OrderResponseDto;
import com.br.ShopTech.service.OrderService;
import enums.StatusPedidoEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Confere as URLs das mudanças de status do pedido (o @PreAuthorize é testado à parte). */
class OrderControllerRouteTest {

    private OrderService orderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderService))
                .setControllerAdvice(new ConflictExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("PATCH /orders/{id}/deliver marca o pedido como entregue")
    void deliverRoute() throws Exception {
        when(orderService.deliverOrder(5)).thenReturn(new OrderResponseDto(
                5, 3, new BigDecimal("100.00"), StatusPedidoEnum.ENTREGUE, List.of(), LocalDateTime.now()));

        mockMvc.perform(patch("/orders/5/deliver"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusPedido").value("ENTREGUE"));

        verify(orderService).deliverOrder(5);
    }

    @Test
    @DisplayName("A URL antiga com erro de digitação (/deliever) não existe mais")
    void oldMisspelledRouteIsGone() throws Exception {
        mockMvc.perform(patch("/orders/5/deliever"))
                .andExpect(status().isNotFound());

        verify(orderService, never()).deliverOrder(anyInt());
    }
}
