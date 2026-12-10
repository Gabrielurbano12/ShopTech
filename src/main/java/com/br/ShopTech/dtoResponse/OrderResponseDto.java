package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.OrderItem;
import enums.StatusPedidoEnum;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public record OrderResponseDto(
        Integer id,
        Integer userId,
        BigDecimal subtotal,
        StatusPedidoEnum statusPedido,
        Set<OrderItem> items,
        LocalDateTime dataCadastro
) {
}
