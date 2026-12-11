package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoResponse.CartItemResponseDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CartAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final ICartRepository cartRepository;
    private final IUserRepository userRepository;

    // Criar carrinho
    @Transactional
    public CartResponseDto createCart(Integer userId) throws UserNotFoundEx, CartAlreadyExistsEx {
        User user = userRepository.findByIdAndAtivoTrue(userId)
                .orElseThrow(() -> new UserNotFoundEx("User not found"));

        if(cartRepository.existsByUserIdAndAtivoTrue(user.getId())) {
            throw new CartAlreadyExistsEx("Cart already exists for this user");
        }

        Cart cart = Cart.builder()
                .user(user)
                .ativo(true)
                .build();

        return toResponse(cartRepository.save(cart));
    }

    // Transferir carrinho para outro usuario (operacao exclusiva de administradores,
    // a restricao fica no @PreAuthorize do controller)
    @Transactional
    public CartResponseDto transferCart(Integer cartId, Integer novoDonoId) throws CartNotFoundEx, UserNotFoundEx, CartAlreadyExistsEx {
        // 1. o carrinho existe e está ativo?
        Cart cart = cartRepository.findByIdAndAtivoTrue(cartId)
                .orElseThrow(() -> new CartNotFoundEx("Cart not found"));

        // 2. o novo dono existe e está ativo?
        User novoDono = userRepository.findByIdAndAtivoTrue(novoDonoId)
                .orElseThrow(() -> new UserNotFoundEx("User not found"));

        // 3. o novo dono já tem OUTRO carrinho ativo? (cada usuário tem no máximo um)
        if (cartRepository.existsByUserIdAndAtivoTrueAndIdNot(novoDono.getId(), cartId)) {
            throw new CartAlreadyExistsEx("Cart already exists for this user");
        }

        cart.setUser(novoDono);
        return toResponse(cart);
    }

    // Buscar todos os carrinhos ativos
    @Transactional(readOnly = true)
    public Page<CartResponseDto> findAllCarts(Pageable pageable) {
        return cartRepository.findAllByAtivoTrue(pageable)
                .map(this::toResponse);
    }

    // Buscar carrinho ativo pelo Id
    @Transactional(readOnly = true)
    public CartResponseDto findCartById(Integer id, Integer userId,boolean isAdmin) throws CartNotFoundEx {
        return toResponse(findCart(id, userId, isAdmin));
    }

    // Inativar Carrinho
    @Transactional
    public void inativarCart(Integer id, Integer userId, boolean isAdmin) throws CartNotFoundEx {
        findCart(id, userId, isAdmin).setAtivo(false);
    }

    // Buscar carrinho de usuario
    private Cart findCart(Integer id, Integer userId, boolean isAdmin) throws CartNotFoundEx {
        return (isAdmin
                ? cartRepository.findByIdAndAtivoTrue(id)
                : cartRepository.findByIdAndUserIdAndAtivoTrue(id, userId))
                .orElseThrow(() -> new CartNotFoundEx("Cart not found"));
    }

    @Transactional(readOnly = true)
    public CartResponseDto findCartByUser(Integer userId) throws CartNotFoundEx {
        return cartRepository.findByUserIdAndAtivoTrue(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new CartNotFoundEx("Cart not found"));
    }

    // Expoe as informacoes do carrinho
    private CartResponseDto toResponse(Cart cart) {
        return new CartResponseDto(
                cart.getId(),
                cart.getUser().getId(),
                cart.getItens().stream()
                        .map(CartItemResponseDto::from)
                        .toList()
        );
    }
}
