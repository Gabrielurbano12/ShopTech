package com.br.ShopTech.controller;


import com.br.ShopTech.dtoRequest.CartRequestDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CartAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import com.br.ShopTech.service.CartService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
@Validated
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;

    // Criar carrinho
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponseDto create(@RequestBody @Valid CartRequestDto cartRequestDto) throws UserNotFoundEx, CartAlreadyExistsEx {
        return cartService.createCart(cartRequestDto);
    }

    // Buscar por todos os carrinhos ativos
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<CartResponseDto> getCart(Pageable pageable) {
        return cartService.findAllCarts(pageable);
    }

    //  Buscar carrinho ativo pelo id
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto getCartById(@PathVariable Integer id) throws CartNotFoundEx {
        return cartService.findCartById(id);
    }

    // Buscar carrinho ativo pelo usuario
    @GetMapping("/{userId}/cart")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto getCartByUserId(@PathVariable Integer userId) throws CartNotFoundEx,UserNotFoundEx {
        return cartService.findCartByUser(userId);
    }

    // Alterar carrinho
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponseDto updateCart(@RequestBody @Valid CartRequestDto cartRequestDto, @PathVariable Integer id) throws UserNotFoundEx, CartNotFoundEx, CartAlreadyExistsEx {
        return cartService.updateCart(cartRequestDto,id);
    }

    // Inativar carrinho
    @PatchMapping("/{id}/inativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativar(@PathVariable Integer id) throws CartNotFoundEx {
        cartService.inativarCart(id);
    }
}
