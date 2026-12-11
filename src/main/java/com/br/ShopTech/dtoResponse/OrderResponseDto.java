package com.br.ShopTech.dtoResponse;

import enums.StatusPedidoEnum;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponseDto(
        Integer id,
        Integer userId,
        BigDecimal subtotal,
        StatusPedidoEnum statusPedido,
        List<OrderItemResponseDto> items,
        LocalDateTime dataCadastro
) {
}
