package com.br.ShopTech.dtoResponse;

public record UserResponseDto(
        Integer id, String name,
        String email,
        String telefone
) {
}
