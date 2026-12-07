package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoRequest.CartRequestDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CartAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import lombok.AllArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class CartService {

    private ICartRepository cartRepository;
    private IUserRepository userRepository;

    // Criar carrinho
    @Transactional
    public CartResponseDto createCart(CartRequestDto dto) throws UserNotFoundEx, CartAlreadyExistsEx {
        User user = userRepository.findByIdAndAtivoTrue(dto.getUserId())
                .orElseThrow(() -> new UserNotFoundEx("User not found"));

        if(cartRepository.existsByUserIdAndAtivoTrue(user.getId())) {
            throw new CartAlreadyExistsEx("Cart already exists for this user");
        }

        Cart cart = new Cart();
        cart.setUser(user);
        cart.setAtivo(true);

        cart = cartRepository.save(cart);

        return toResponse(cart);
    }

    // Alterar usuario do carrinho
    @Transactional
    public CartResponseDto updateCart(CartRequestDto dto, Integer id) throws CartNotFoundEx, UserNotFoundEx, CartAlreadyExistsEx {
        Cart cart = findActiveCart(id);

        User user = userRepository.findByIdAndAtivoTrue(dto.getUserId())
                .orElseThrow(()->new UserNotFoundEx("User Not Found"));

        if(cartRepository.existsByUserIdAndAtivoTrueAndIdNot(user.getId(),id)) {
            throw new CartAlreadyExistsEx("Cart already exists for this user");
        }

        cart.setUser(user);
        return toResponse(cart);

    }

    // Buscar um unico carrinho ativo
    private Cart findActiveCart(Integer id) throws CartNotFoundEx {
        return cartRepository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new CartNotFoundEx("Cart not found"));
    }

    // Buscar todos os carrinhos ativos
    @Transactional(readOnly = true)
    public Page<CartResponseDto> findAllCarts(Pageable pageable) {
        return cartRepository.findAllByAtivoTrue(pageable)
                .map(this::toResponse);
    }

    // Buscar carrinho ativo pelo Id
    @Transactional(readOnly = true)
    public CartResponseDto findCartById(Integer id) throws CartNotFoundEx {
        return toResponse(findActiveCart(id));
    }

    // Inativar Carrinho
    @Transactional
    public void inativarCart(Integer id) throws CartNotFoundEx {
        Cart cart = findActiveCart(id);

        cart.setAtivo(false);
    }

    // Buscar carrinho de usuario
    @Transactional(readOnly = true)
    public CartResponseDto findCartByUser(Integer userId) throws CartNotFoundEx, UserNotFoundEx {
       userRepository.findByIdAndAtivoTrue(userId)
               .orElseThrow(()->new UserNotFoundEx("User Not Found"));


       Cart cart = cartRepository.findByUserIdAndAtivoTrue(userId)
                .orElseThrow(()->new CartNotFoundEx("Cart Not Found for this user"));

        return toResponse(cart);
    }

    // Expoe as informacoes do carrinho
    private CartResponseDto toResponse(Cart cart) {
        return new CartResponseDto(
                cart.getId(),
                cart.getUser().getId()
        );
    }
}
