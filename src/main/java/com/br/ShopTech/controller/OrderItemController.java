package com.br.ShopTech.controller;

import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoResponse.OrderItemResponseDto;
import com.br.ShopTech.exceptionNotFound.OrderItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.service.OrderItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;



@RequiredArgsConstructor
@RestController
@Validated
@RequestMapping("/orders/{orderId}/itens")
public class OrderItemController {

    private final OrderItemService orderItemService;


    // Dono do pedido ou admin (a checagem de dono fica no service, como nas outras rotas)
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<OrderItemResponseDto> getOrderItems(Pageable pageable, @PathVariable Integer orderId,
                                                    @AuthenticationPrincipal User user) throws OrderNotFoundEx {
        return orderItemService.findAllOrderItemsByOrderId(pageable, orderId, user.getId(), user.isAdmin());
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public OrderItemResponseDto getOrderItem(@PathVariable Integer id,@PathVariable Integer orderId,@AuthenticationPrincipal User user) throws OrderItemNotFoundEx, OrderNotFoundEx {
        return orderItemService.getOrderItemById(id,orderId,user.getId(),user.isAdmin());
    }

}
