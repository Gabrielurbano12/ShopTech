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
public class LoginRequestDto {

    @NotBlank(message = "O email deve ser obrigatorio")
    @Email(message = "E-mail invalido")
    @Pattern(regexp = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$", message = "E-mail inválido")
    private String email;

    // Sem @Size(min) aqui de propósito: usuários antigos com senha curta precisam continuar logando
    @NotBlank
    @ToString.Exclude // nunca imprimir a senha em logs
    private String password;


}
