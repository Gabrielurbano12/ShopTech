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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private ICartRepository cartRepository;

    @Mock
    private IUserRepository userRepository;

    @InjectMocks
    private CartService cartService;

    private User user;
    private Cart cart;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1);
        user.setAtivo(true);

        cart = new Cart();
        cart.setId(1);
        cart.setUser(user);
        cart.setAtivo(true);
    }

    // Monta o DTO de requisição com o id do usuário
    private CartRequestDto buildDto(Integer userId) {
        CartRequestDto dto = new CartRequestDto();
        dto.setUserId(userId);
        return dto;
    }

    @Test
    @DisplayName("Criar carrinho: deve salvar carrinho ativo vinculado ao usuário e devolver DTO")
    void createCart() throws Exception {
        when(userRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(user));
        when(cartRepository.existsByUserIdAndAtivoTrue(1)).thenReturn(false);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        CartResponseDto result = cartService.createCart(buildDto(1));

        ArgumentCaptor<Cart> captor = ArgumentCaptor.forClass(Cart.class);
        verify(cartRepository).save(captor.capture());

        // O que o service ENVIOU ao save (ainda sem id)
        assertTrue(captor.getValue().isAtivo());
        assertSame(user, captor.getValue().getUser());

        // O que o service DEVOLVEU (id vem do mock)
        assertEquals(1, result.id());
        assertEquals(1, result.userId());
    }

    @Test
    @DisplayName("Criar carrinho: deve lançar exceção quando o usuário não existe ou está inativo")
    void createCartUserNotFound() {
        when(userRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundEx.class, () -> cartService.createCart(buildDto(99)));

        verify(cartRepository, never()).existsByUserIdAndAtivoTrue(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Criar carrinho: deve lançar exceção quando o usuário já tem um carrinho ativo")
    void createCartAlreadyExists() {
        when(userRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(user));
        when(cartRepository.existsByUserIdAndAtivoTrue(1)).thenReturn(true);

        assertThrows(CartAlreadyExistsEx.class, () -> cartService.createCart(buildDto(1)));

        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Alterar carrinho: deve trocar o usuário do carrinho e devolver DTO")
    void updateCart() throws CartAlreadyExistsEx, CartNotFoundEx, UserNotFoundEx {
        User newUser = new User();
        newUser.setId(2);
        newUser.setAtivo(true);

        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(2)).thenReturn(Optional.of(newUser));
        when(cartRepository.existsByUserIdAndAtivoTrueAndIdNot(2,1)).thenReturn(false);

        CartResponseDto result = cartService.updateCart(buildDto(2), 1);

        // A própria entidade foi alterada (o dirty checking grava, por isso não há verify(save))
        assertSame(newUser, cart.getUser());

        assertEquals(1, result.id());
        assertEquals(2, result.userId());
    }

    @Test
    @DisplayName("Alterar carrinho: deve lançar exceção quando o carrinho não existe ou está inativo")
    void updateCartNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.updateCart(buildDto(2), 99));

        verify(userRepository, never()).findByIdAndAtivoTrue(any());
    }

    @Test
    @DisplayName("Alterar carrinho: deve lançar exceção quando o novo usuário não existe ou está inativo")
    void updateCartUserNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundEx.class, () -> cartService.updateCart(buildDto(99), 1));

        // Não pode ter alterado o dono do carrinho
        assertSame(user, cart.getUser());
    }

    @Test
    @DisplayName("Alterar carrinho: deve aceitar quando o usuário informado já é o dono do carrinho")
    void updateCartSameUser() throws CartNotFoundEx, UserNotFoundEx,CartAlreadyExistsEx {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(user));
        when(cartRepository.existsByUserIdAndAtivoTrueAndIdNot(1, 1)).thenReturn(false);

        CartResponseDto result = cartService.updateCart(buildDto(1), 1);

        assertSame(user, cart.getUser());
        assertEquals(1, result.id());
        assertEquals(1, result.userId());

        verify(cartRepository).existsByUserIdAndAtivoTrueAndIdNot(1, 1);
    }

    @Test
    @DisplayName("Alterar carrinho: deve lançar exceção quando o novo usuário já tem um carrinho ativo")
    void updateCartUserAlreadyHasCart() {
        User newUser = new User();
        newUser.setId(2);
        newUser.setAtivo(true);

        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(2)).thenReturn(Optional.of(newUser));
        when(cartRepository.existsByUserIdAndAtivoTrueAndIdNot(2,1)).thenReturn(true);

        assertThrows(CartAlreadyExistsEx.class, () -> cartService.updateCart(buildDto(2), 1));

        // Não pode ter alterado o dono do carrinho
        assertSame(user, cart.getUser());
    }

    @Test
    @DisplayName("Listar carrinhos: deve devolver página de DTOs apenas com carrinhos ativos")
    void findAllCarts() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Cart> page = new PageImpl<>(List.of(cart), pageable, 1);
        when(cartRepository.findAllByAtivoTrue(pageable)).thenReturn(page);

        Page<CartResponseDto> result = cartService.findAllCarts(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().get(0).id());
        assertEquals(1, result.getContent().get(0).userId());
    }

    @Test
    @DisplayName("Buscar carrinho por id: deve devolver DTO quando o carrinho existe")
    void findCartById() throws Exception {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));

        CartResponseDto result = cartService.findCartById(1);

        assertEquals(1, result.id());
        assertEquals(1, result.userId());
    }

    @Test
    @DisplayName("Buscar carrinho por id: deve lançar exceção quando o carrinho não existe ou está inativo")
    void findCartByIdNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.findCartById(99));
    }

    @Test
    @DisplayName("Inativar carrinho: deve marcar o carrinho como inativo (soft delete)")
    void inativarCart() throws CartNotFoundEx {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));

        cartService.inativarCart(1);

        assertFalse(cart.isAtivo());
    }

    @Test
    @DisplayName("Inativar carrinho: deve lançar exceção quando o carrinho não existe ou já está inativo")
    void inativarCartNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.inativarCart(99));
    }

    @Test
    @DisplayName("Buscar carrinho do usuário: deve devolver DTO quando o usuário tem carrinho ativo")
    void findCartByUser() throws Exception {
        when(userRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));

        CartResponseDto result = cartService.findCartByUser(1);

        assertEquals(1, result.id());
        assertEquals(1, result.userId());
    }

    @Test
    @DisplayName("Buscar carrinho do usuário: deve lançar exceção quando o usuário não existe ou está inativo")
    void findCartByUserUserNotFound() {
        when(userRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundEx.class, () -> cartService.findCartByUser(99));

        verify(cartRepository, never()).findByUserIdAndAtivoTrue(any());
    }

    @Test
    @DisplayName("Buscar carrinho do usuário: deve lançar exceção quando o usuário não tem carrinho ativo")
    void findCartByUserCartNotFound() {
        when(userRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserIdAndAtivoTrue(1)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.findCartByUser(1));
    }
}