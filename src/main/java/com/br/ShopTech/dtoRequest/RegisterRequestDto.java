package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class RegisterRequestDto {

    @NotBlank
    private String name;

    @NotBlank(message = "O email deve ser obrigatorio")
    @Email(message = "E-mail invalido")
    @Pattern(regexp = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$", message = "E-mail inválido")
    private String email;

    @NotBlank
    private String password;
}
