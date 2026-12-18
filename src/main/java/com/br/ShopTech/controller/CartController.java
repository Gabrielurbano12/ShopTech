package com.br.ShopTech.controller;


import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoRequest.CartRequestDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CartAlreadyExistsEx;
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

    @GetMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto getMyCart(@AuthenticationPrincipal User user) throws CartNotFoundEx {
        return cartService.findCartByUser(user.getId());
    }

    //  Buscar carrinho ativo pelo id
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto getCartById(@PathVariable Integer id ,@AuthenticationPrincipal User user) throws CartNotFoundEx {
        return cartService.findCartById(id,user.getId(),user.isAdmin());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/user/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto getCartByUserId(@PathVariable Integer userId) throws CartNotFoundEx {
        return cartService.findCartByUser(userId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CartResponseDto transferCart(@PathVariable Integer id, @RequestBody @Valid CartRequestDto dto) throws UserNotFoundEx, CartNotFoundEx, CartAlreadyExistsEx {
        return cartService.transferCart(id, dto.getUserId());
    }

    // Inativar carrinho
    @PatchMapping("/{id}/inativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativar(@PathVariable Integer id,@AuthenticationPrincipal User user) throws CartNotFoundEx {
        cartService.inativarCart(id,user.getId(),user.isAdmin());
    }
}
