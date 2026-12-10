package com.br.ShopTech.controller;

import com.br.ShopTech.database.model.OrderItem;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.OrderItemRequestDto;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.OrderItemAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CartItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.exceptionNotFound.ProductNotFoundEx;
import com.br.ShopTech.service.OrderItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;


@RequiredArgsConstructor
@RestController
@Validated
@RequestMapping("/orders/{orderId}/items")
public class OrderItemController {

    private final OrderItemService orderItemService;


    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<OrderItemResponseDto> getOrderItems(Pageable pageable, @PathVariable Integer orderId) {
        return orderItemService.findAllOrderItemsByOrderId(pageable, orderId);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public OrderItemResponseDto getOrderItem(@PathVariable Integer id,@PathVariable Integer orderId,@AuthenticationPrincipal User user) throws OrderItemNotFoundEx, OrderNotFoundEx {
        return orderItemService.getOrderItemById(id,orderId,user.getId(),isAdmin(user));
    }

    private boolean isAdmin(User user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_ADMIN"));
    }
}
