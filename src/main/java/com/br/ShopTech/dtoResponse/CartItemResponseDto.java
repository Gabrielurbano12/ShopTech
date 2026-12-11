package com.br.ShopTech.dtoResponse;

import com.br.ShopTech.database.model.CartItem;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record CartItemResponseDto(
        Integer id,
        Integer cartId,
        Integer productId,
        String nomeProduto,
        Integer quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal

) {

    // Converte a entidade em DTO copiando só os campos públicos (nunca expõe o Cart/User inteiros)
    public static CartItemResponseDto from(CartItem cartItem) {
        return new CartItemResponseDto(
                cartItem.getId(),
                cartItem.getCart().getId(),
                cartItem.getProduct().getId(),
                cartItem.getProduct().getProduto(),
                cartItem.getQuantidade(),
                cartItem.getPrecoUnitario(),
                cartItem.getSubtotal()
        );
    }
}
