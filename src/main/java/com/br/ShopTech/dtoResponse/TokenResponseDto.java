package com.br.ShopTech.dtoResponse;

public record TokenResponseDto(
        String token,
        long expiresIn
) {
}
