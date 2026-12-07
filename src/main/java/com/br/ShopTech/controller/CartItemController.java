package com.br.ShopTech.controller;

import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.repository.ICartItemRepository;
import com.br.ShopTech.dtoRequest.CartItemRequestDto;
import com.br.ShopTech.dtoResponse.AlterarItemDto;
import com.br.ShopTech.dtoResponse.CartItemResponseDto;
import com.br.ShopTech.exceptionNotFound.CartItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.service.CartItemService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Getter;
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
@RequestMapping("/cartItem")
public class CartItemController {

    private final CartItemService cartItemService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<CartItemResponseDto> toResponse(@RequestBody @Valid CartItemRequestDto cartItemRequestDto) throws BadRequestException, CartNotFoundEx {
        return cartItemService.createItemCart(cartItemRequestDto);
    }

    @PutMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CartItemResponseDto updateItem(@PathVariable Integer itemId,@PathVariable Integer cartId, @RequestBody @Valid AlterarItemDto alterarItemDto) throws BadRequestException, CartNotFoundEx, CartItemNotFoundEx {
        return cartItemService.updateItem(itemId, cartId, alterarItemDto);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<CartItemResponseDto> getAllItens(@PathVariable Integer cartId, Pageable pageable) {
        return cartItemService.getAllCartItens(cartId, pageable);

    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CartItemResponseDto getItemById(@PathVariable Integer id,@PathVariable Integer cartId) throws CartItemNotFoundEx {
        return cartItemService.getCartItemById(id,cartId);

    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Integer id, @PathVariable Integer cartId) throws CartItemNotFoundEx, CartNotFoundEx {
        cartItemService.deleteCartItem(id,cartId);
    }

}
