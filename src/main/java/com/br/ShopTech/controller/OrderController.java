package com.br.ShopTech.controller;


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
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/order")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponseDto createOrder(@Valid @RequestBody OrderRequestDto orderRequestDto) throws CartNotFoundEx, UserNotFoundEx {
        return orderService.createOrder(orderRequestDto);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto getOrderById(@PathVariable Integer id) throws OrderNotFoundEx {
        return orderService.getOrderById(id);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<OrderResponseDto> getOrders(Pageable pageable) {
        return orderService.getOrders(pageable);
    }

    @PatchMapping("/{id}/ship")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto shipOrder(@PathVariable Integer id) throws OrderNotFoundEx {
        return orderService.shipOrder(id);
    }

    @PatchMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto cancelOrder(@PathVariable Integer id) throws OrderNotFoundEx, CartNotFoundEx, UserNotFoundEx {
        return orderService.cancelOrder(id);
    }

    @PatchMapping("/{id}/deliever")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDto entregueOrder(@PathVariable Integer id) throws OrderNotFoundEx {
        return orderService.delieverOrder(id);
    }
}
