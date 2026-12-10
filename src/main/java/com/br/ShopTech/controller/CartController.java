package com.br.ShopTech.controller;


import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.CartRequestDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CartAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CartItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import com.br.ShopTech.service.CartService;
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
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;

    // Criar carrinho
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponseDto create(@AuthenticationPrincipal User user) throws UserNotFoundEx, CartAlreadyExistsEx {
        return cartService.createCart(user.getId());
    }

    // Buscar por todos os carrinhos ativos
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<CartResponseDto> getCart(Pageable pageable) {
        return cartService.findAllCarts(pageable);
    }

    //  Buscar carrinho ativo pelo id
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto getCartById(@PathVariable Integer id ,@AuthenticationPrincipal User user) throws CartNotFoundEx {
        return cartService.findCartById(id,user.getId(),isAdmin(user));
    }

    // Buscar carrinho ativo pelo usuario
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/user/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto getCartByUserId(@AuthenticationPrincipal User user) throws CartNotFoundEx {
        return cartService.findCartByUser(user.getId());
    }

    // Alterar carrinho
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponseDto updateCart(@PathVariable Integer id, @AuthenticationPrincipal User user) throws UserNotFoundEx, CartNotFoundEx, CartAlreadyExistsEx, CartItemNotFoundEx {
        return cartService.updateCart(id, user.getId(),isAdmin(user));
    }

    // Inativar carrinho
    @PatchMapping("/{id}/inativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativar(@PathVariable Integer id,@AuthenticationPrincipal User user) throws CartNotFoundEx {
        cartService.inativarCart(id,user.getId(),isAdmin(user));
    }
    private boolean isAdmin(User user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_ADMIN"));
    }
}
