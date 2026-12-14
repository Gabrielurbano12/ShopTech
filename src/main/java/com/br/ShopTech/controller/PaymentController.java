package com.br.ShopTech.controller;

import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.PaymentRefusalRequestDto;
import com.br.ShopTech.dtoRequest.PaymentRequestDto;
import com.br.ShopTech.dtoResponse.PaymentResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.PaymentAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.exceptionNotFound.PaymentNotFoundEx;
import com.br.ShopTech.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponseDto createPayment(@RequestBody @Valid PaymentRequestDto dto, @AuthenticationPrincipal User user) throws OrderNotFoundEx, PaymentAlreadyExistsEx {
        return paymentService.createPayment(dto, user.getId(), user.isAdmin());
    }

    // Usuário comum recebe só os próprios pagamentos; admin recebe todos (filtro no service)
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<PaymentResponseDto> getPayments(Pageable pageable, @AuthenticationPrincipal User user) {
        return paymentService.getPayments(pageable, user.getId(), user.isAdmin());
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public PaymentResponseDto getPaymentById(@PathVariable Integer id, @AuthenticationPrincipal User user) throws PaymentNotFoundEx {
        return paymentService.getPaymentById(id, user.getId(), user.isAdmin());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.OK)
    public PaymentResponseDto approvePayment(@PathVariable Integer id, @AuthenticationPrincipal User user) throws PaymentNotFoundEx, OrderNotFoundEx {
        return paymentService.approvePayment(id, user.getId());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/refuse")
    @ResponseStatus(HttpStatus.OK)
    public PaymentResponseDto refusePayment(@PathVariable Integer id, @RequestBody @Valid PaymentRefusalRequestDto dto,
                                            @AuthenticationPrincipal User user) throws PaymentNotFoundEx {
        return paymentService.refusePayment(id, user.getId(), dto.getMotivo());
    }

}
