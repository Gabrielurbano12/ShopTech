package com.br.ShopTech.service;


import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IUserRepository;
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

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    // Usuário dono do carrinho e um "outro" usuário, para testar acesso indevido
    private static final int DONO_ID = 1;
    private static final int OUTRO_USUARIO_ID = 2;
    private static final boolean ADMIN = true;
    private static final boolean NAO_ADMIN = false;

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
        user.setId(DONO_ID);
        user.setAtivo(true);

        cart = new Cart();
        cart.setId(1);
        cart.setUser(user);
        cart.setAtivo(true);
    }

    @Test
    @DisplayName("Criar carrinho: deve salvar carrinho ativo vinculado ao usuário e devolver DTO")
    void createCart() throws Exception {
        when(userRepository.findByIdAndAtivoTrue(DONO_ID)).thenReturn(Optional.of(user));
        when(cartRepository.existsByUserIdAndAtivoTrue(DONO_ID)).thenReturn(false);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        CartResponseDto result = cartService.createCart(DONO_ID);

        ArgumentCaptor<Cart> captor = ArgumentCaptor.forClass(Cart.class);
        verify(cartRepository).save(captor.capture());

        // O que o service ENVIOU ao save (ainda sem id)
        assertTrue(captor.getValue().isAtivo());
        assertSame(user, captor.getValue().getUser());

        // O que o service DEVOLVEU (id vem do mock)
        assertEquals(1, result.id());
        assertEquals(DONO_ID, result.userId());
    }

    @Test
    @DisplayName("Criar carrinho: deve lançar exceção quando o usuário não existe ou está inativo")
    void createCartUserNotFound() {
        when(userRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundEx.class, () -> cartService.createCart(99));

        verify(cartRepository, never()).existsByUserIdAndAtivoTrue(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Criar carrinho: deve lançar exceção quando o usuário já tem um carrinho ativo")
    void createCartAlreadyExists() {
        when(userRepository.findByIdAndAtivoTrue(DONO_ID)).thenReturn(Optional.of(user));
        when(cartRepository.existsByUserIdAndAtivoTrue(DONO_ID)).thenReturn(true);

        assertThrows(CartAlreadyExistsEx.class, () -> cartService.createCart(DONO_ID));

        verify(cartRepository, never()).save(any());
    }

    // Novo dono usado nos testes de transferência
    private User buildNovoDono() {
        User novoDono = new User();
        novoDono.setId(OUTRO_USUARIO_ID);
        novoDono.setAtivo(true);
        return novoDono;
    }

    @Test
    @DisplayName("Transferir carrinho: deve trocar o dono do carrinho e devolver DTO com o novo dono")
    void transferCart() throws Exception {
        User novoDono = buildNovoDono();
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(OUTRO_USUARIO_ID)).thenReturn(Optional.of(novoDono));
        when(cartRepository.existsByUserIdAndAtivoTrueAndIdNot(OUTRO_USUARIO_ID, 1)).thenReturn(false);

        CartResponseDto result = cartService.transferCart(1, OUTRO_USUARIO_ID);

        // A própria entidade foi alterada (o dirty checking grava, por isso não há verify(save))
        assertSame(novoDono, cart.getUser());
        assertEquals(1, result.id());
        assertEquals(OUTRO_USUARIO_ID, result.userId());
    }

    @Test
    @DisplayName("Transferir carrinho: deve lançar CartNotFoundEx quando o carrinho não existe ou está inativo")
    void transferCartNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.transferCart(99, OUTRO_USUARIO_ID));

        verify(userRepository, never()).findByIdAndAtivoTrue(any());
    }

    @Test
    @DisplayName("Transferir carrinho: deve lançar UserNotFoundEx quando o novo dono não existe ou está inativo")
    void transferCartUserNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundEx.class, () -> cartService.transferCart(1, 99));

        // O dono original continua o mesmo
        assertSame(user, cart.getUser());
    }

    @Test
    @DisplayName("Transferir carrinho: deve lançar CartAlreadyExistsEx quando o novo dono já tem outro carrinho ativo")
    void transferCartUserAlreadyHasCart() {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(OUTRO_USUARIO_ID)).thenReturn(Optional.of(buildNovoDono()));
        when(cartRepository.existsByUserIdAndAtivoTrueAndIdNot(OUTRO_USUARIO_ID, 1)).thenReturn(true);

        assertThrows(CartAlreadyExistsEx.class, () -> cartService.transferCart(1, OUTRO_USUARIO_ID));

        assertSame(user, cart.getUser());
    }

    @Test
    @DisplayName("Transferir carrinho: transferir para o próprio dono atual é aceito (não muda nada)")
    void transferCartToSameOwner() throws Exception {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
        when(userRepository.findByIdAndAtivoTrue(DONO_ID)).thenReturn(Optional.of(user));
        when(cartRepository.existsByUserIdAndAtivoTrueAndIdNot(DONO_ID, 1)).thenReturn(false);

        CartResponseDto result = cartService.transferCart(1, DONO_ID);

        assertSame(user, cart.getUser());
        assertEquals(DONO_ID, result.userId());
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
        assertEquals(DONO_ID, result.getContent().get(0).userId());
    }

    @Test
    @DisplayName("Buscar carrinho por id: o dono consegue ver o próprio carrinho")
    void findCartByIdOwner() throws Exception {
        when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, DONO_ID)).thenReturn(Optional.of(cart));

        CartResponseDto result = cartService.findCartById(1, DONO_ID, NAO_ADMIN);

        assertEquals(1, result.id());
        assertEquals(DONO_ID, result.userId());
        // Usuário comum nunca pode usar a busca "sem dono" (exclusiva do admin)
        verify(cartRepository, never()).findByIdAndAtivoTrue(anyInt());
    }

    @Test
    @DisplayName("Buscar carrinho por id (segurança): outro usuário NÃO consegue ver o carrinho alheio")
    void findCartByIdOtherUserBlocked() {
        // A busca filtra por dono: para o outro usuário, o carrinho "não existe"
        when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.findCartById(1, OUTRO_USUARIO_ID, NAO_ADMIN));

        verify(cartRepository, never()).findByIdAndAtivoTrue(anyInt());
    }

    @Test
    @DisplayName("Buscar carrinho por id: admin consegue ver o carrinho de qualquer usuário")
    void findCartByIdAdmin() throws Exception {
        when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));

        CartResponseDto result = cartService.findCartById(1, OUTRO_USUARIO_ID, ADMIN);

        assertEquals(1, result.id());
        assertEquals(DONO_ID, result.userId());
    }

    @Test
    @DisplayName("Buscar carrinho por id: deve lançar exceção quando o carrinho não existe ou está inativo")
    void findCartByIdNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.findCartById(99, DONO_ID, ADMIN));
    }

    @Test
    @DisplayName("Inativar carrinho: o dono consegue inativar o próprio carrinho (soft delete)")
    void inativarCart() throws CartNotFoundEx {
        when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, DONO_ID)).thenReturn(Optional.of(cart));

        cartService.inativarCart(1, DONO_ID, NAO_ADMIN);

        assertFalse(cart.isAtivo());
    }

    @Test
    @DisplayName("Inativar carrinho (segurança): outro usuário NÃO consegue inativar o carrinho alheio")
    void inativarCartOtherUserBlocked() {
        when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.inativarCart(1, OUTRO_USUARIO_ID, NAO_ADMIN));

        assertTrue(cart.isAtivo());
    }

    @Test
    @DisplayName("Inativar carrinho: deve lançar exceção quando o carrinho não existe ou já está inativo")
    void inativarCartNotFound() {
        when(cartRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.inativarCart(99, DONO_ID, ADMIN));
    }

    @Test
    @DisplayName("Buscar carrinho do usuário: deve devolver DTO quando o usuário tem carrinho ativo")
    void findCartByUser() throws Exception {
        when(cartRepository.findByUserIdAndAtivoTrue(DONO_ID)).thenReturn(Optional.of(cart));

        CartResponseDto result = cartService.findCartByUser(DONO_ID);

        assertEquals(1, result.id());
        assertEquals(DONO_ID, result.userId());
    }

    @Test
    @DisplayName("Segurança: o JSON do carrinho NÃO pode conter a senha (hash) nem o objeto User")
    void cartJsonMustNotExposeUserData() throws Exception {
        user.setEmail("dono@teste.com");
        user.setPassword("$2a$10$HASH_SECRETO_DO_DONO");

        Product product = new Product();
        product.setId(10);
        product.setProduto("Teclado");
        product.setPreco(new BigDecimal("20.00"));

        CartItem item = new CartItem();
        item.setId(100);
        item.setCart(cart);          // é por aqui (item -> cart -> user) que o hash vazava
        item.setProduct(product);
        item.setQuantidade(2);
        item.setPrecoUnitario(new BigDecimal("20.00"));
        item.setSubtotal(new BigDecimal("40.00"));
        cart.getItens().add(item);

        when(cartRepository.findByUserIdAndAtivoTrue(DONO_ID)).thenReturn(Optional.of(cart));

        CartResponseDto result = cartService.findCartByUser(DONO_ID);
        String json = JsonMapper.builder().build().writeValueAsString(result);

        // O item continua aparecendo, só com os campos públicos
        assertTrue(json.contains("\"nomeProduto\":\"Teclado\""), json);
        // Nada do usuário pode aparecer
        assertFalse(json.contains("HASH_SECRETO_DO_DONO"), json);
        assertFalse(json.contains("password"), json);
        assertFalse(json.contains("dono@teste.com"), json);
    }

    @Test
    @DisplayName("Buscar carrinho do usuário: deve lançar exceção quando o usuário não tem carrinho ativo")
    void findCartByUserCartNotFound() {
        when(cartRepository.findByUserIdAndAtivoTrue(DONO_ID)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundEx.class, () -> cartService.findCartByUser(DONO_ID));
    }
}
