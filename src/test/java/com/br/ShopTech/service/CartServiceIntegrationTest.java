package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CartAlreadyExistsEx;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes com o banco H2 real: as restrições do banco (ex.: UNIQUE) só aparecem aqui,
 * nunca em testes com mocks.
 */
// Banco H2 em memória nasce vazio: cria as tabelas a partir das entidades e apaga no fim.
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(CartService.class)
@DisplayName("CartService - integração com o banco")
class CartServiceIntegrationTest {

    @Autowired
    private CartService cartService;

    @Autowired
    private ICartRepository cartRepository;

    @Autowired
    private EntityManager em;

    private User persistUser(String email) {
        User user = new User();
        user.setName("Cliente Teste");
        user.setEmail(email);
        user.setPassword("hash-qualquer");
        user.setAtivo(true);
        em.persist(user);
        return user;
    }

    @Test
    @DisplayName("Usuário que apagou o carrinho consegue criar um novo (o antigo fica como histórico)")
    void canCreateNewCartAfterDeletingOld() throws Exception {
        User user = persistUser("cliente@teste.com");
        CartResponseDto primeiro = cartService.createCart(user.getId());
        cartService.inativarCart(primeiro.id(), user.getId(), false);

        CartResponseDto segundo = cartService.createCart(user.getId());
        em.flush(); // força o INSERT a chegar no banco agora (é aí que o UNIQUE reclamava)

        assertThat(segundo.id()).isNotEqualTo(primeiro.id());
        assertThat(cartRepository.findByUserIdAndAtivoTrue(user.getId()))
                .get().extracting(Cart::getId).isEqualTo(segundo.id());
        assertThat(cartRepository.count()).isEqualTo(2); // o inativo continua no banco
    }

    @Test
    @DisplayName("Regra de negócio continua: não pode ter DOIS carrinhos ativos")
    void cannotHaveTwoActiveCarts() throws Exception {
        User user = persistUser("cliente@teste.com");
        cartService.createCart(user.getId());

        assertThatThrownBy(() -> cartService.createCart(user.getId()))
                .isInstanceOf(CartAlreadyExistsEx.class);
    }

    @Test
    @DisplayName("Admin consegue transferir carrinho para quem tem só carrinho inativo")
    void canTransferToUserWithInactiveCart() throws Exception {
        User destino = persistUser("destino@teste.com");
        CartResponseDto antigoDoDestino = cartService.createCart(destino.getId());
        cartService.inativarCart(antigoDoDestino.id(), destino.getId(), false);

        User origem = persistUser("origem@teste.com");
        CartResponseDto carrinho = cartService.createCart(origem.getId());

        CartResponseDto transferido = cartService.transferCart(carrinho.id(), destino.getId());
        em.flush();

        assertThat(transferido.userId()).isEqualTo(destino.getId());
    }
}
