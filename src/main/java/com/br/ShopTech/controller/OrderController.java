package com.br.ShopTech.controller;


import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.OrderRequestDto;
import com.br.ShopTech.dtoResponse.OrderResponseDto;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import com.br.ShopTech.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponseDto createOrder(@RequestBody @Valid OrderRequestDto dto,@AuthenticationPrincipal User user) throws CartNotFoundEx, UserNotFoundEx {
        return orderService.createOrder(dto, user.getId());
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto getOrderById(@PathVariable Integer id,@AuthenticationPrincipal User user) throws OrderNotFoundEx, CartNotFoundEx {
        return orderService.getOrderById(id,user.getId(),isAdmin(user));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<OrderResponseDto> getOrders(Pageable pageable) {
        return orderService.getOrders(pageable);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/ship")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto shipOrder(@PathVariable Integer id) throws OrderNotFoundEx {
        return orderService.shipOrder(id);
    }

    @PatchMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto cancelOrder(@PathVariable Integer id,@AuthenticationPrincipal User user) throws OrderNotFoundEx {
        return orderService.cancelOrder(id,user.getId(),isAdmin(user));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/deliever")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto delieverOrder(@PathVariable Integer id) throws OrderNotFoundEx {
        return orderService.delieverOrder(id);
    }

    private boolean isAdmin(User user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_ADMIN"));
    }
}
