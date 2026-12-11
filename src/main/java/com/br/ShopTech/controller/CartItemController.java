package com.br.ShopTech.controller;


import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.CartItemRequestDto;
import com.br.ShopTech.dtoResponse.AlterarItemDto;
import com.br.ShopTech.dtoResponse.CartItemResponseDto;
import com.br.ShopTech.exceptionNotFound.CartItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.service.CartItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/cart/{cartId}/itens")
public class CartItemController {

    private final CartItemService cartItemService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<CartItemResponseDto> create(@PathVariable Integer cartId, @RequestBody @Valid CartItemRequestDto cartItemRequestDto,@AuthenticationPrincipal User user) throws BadRequestException, CartNotFoundEx {
        return cartItemService.createItemCart(cartId,cartItemRequestDto,user.getId());
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CartItemResponseDto updateItem(@PathVariable Integer id, @PathVariable Integer cartId, @RequestBody @Valid AlterarItemDto alterarItemDto, @AuthenticationPrincipal User user) throws CartItemNotFoundEx, CartNotFoundEx, BadRequestException {
        return cartItemService.updateItem(id, cartId, alterarItemDto, user.getId(), isAdmin(user));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/all")
    @ResponseStatus(HttpStatus.OK)
    public Page<CartItemResponseDto> getAllItens(@PathVariable Integer cartId, Pageable pageable) {
        return cartItemService.getAllCartItens(cartId, pageable);

    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CartItemResponseDto getItemById(@PathVariable Integer id,@PathVariable Integer cartId, @AuthenticationPrincipal User user) throws CartItemNotFoundEx, CartNotFoundEx {
        return cartItemService.getCartItemById(id,cartId,user.getId(),isAdmin(user));

    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Integer id, @PathVariable Integer cartId, @AuthenticationPrincipal User user) throws CartItemNotFoundEx, CartNotFoundEx {
        cartItemService.deleteCartItem(id,cartId, user.getId(),isAdmin(user));
    }

    private boolean isAdmin(User user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_ADMIN"));
    }

}
