package com.br.ShopTech.dtoRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class RegisterRequestDto {

    @NotBlank
    @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
    private String name;

    @Schema(description = "E-mail do usuario", example = "user@gmail.com")
    @NotBlank(message = "O email deve ser obrigatorio")
    @Email(message = "E-mail invalido")
    @Pattern(regexp = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$", message = "E-mail inválido")
    @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres")
    private String email;

    @NotBlank
    @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
    @ToString.Exclude
    private String password;
}
