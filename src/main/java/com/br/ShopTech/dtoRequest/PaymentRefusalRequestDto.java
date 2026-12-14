package com.br.ShopTech.dtoRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRefusalRequestDto {

    @NotBlank
    @Size(max = 255)
    private String motivo;
}
