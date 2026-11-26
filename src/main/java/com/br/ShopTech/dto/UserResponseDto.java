package com.br.ShopTech.dto;

public record UserResponseDto(
        Integer id, String name,
        String email,
        String telefone
) {
}
