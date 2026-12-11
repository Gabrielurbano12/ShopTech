package com.br.ShopTech.config;

import com.br.ShopTech.database.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Usa o DaoAuthenticationProvider real (o mesmo que o AuthenticationManager usa no login),
 * para provar que o Spring Security respeita o User.isEnabled().
 */
class DisabledUserLoginTest {

    private static final String EMAIL = "fulano@teste.com";
    private static final String SENHA = "senha-correta";

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private User user;
    private DaoAuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1);
        user.setEmail(EMAIL);
        user.setPassword(encoder.encode(SENHA));
        user.setAtivo(true);

        // "Banco" de mentira: só conhece este usuário
        provider = new DaoAuthenticationProvider(username -> user);
        provider.setPasswordEncoder(encoder);
    }

    private Authentication login(String senha) {
        return provider.authenticate(new UsernamePasswordAuthenticationToken(EMAIL, senha));
    }

    @Test
    @DisplayName("Usuário ativo com senha correta consegue fazer login")
    void activeUserCanLogin() {
        Authentication auth = login(SENHA);

        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getPrincipal()).isSameAs(user);
    }

    @Test
    @DisplayName("Segurança: usuário inativado NÃO consegue fazer login, mesmo com a senha correta")
    void inactiveUserCannotLogin() {
        user.setAtivo(false);

        assertThatThrownBy(() -> login(SENHA))
                .isInstanceOf(DisabledException.class);
    }

    @Test
    @DisplayName("Senha errada continua sendo recusada")
    void wrongPasswordIsRejected() {
        assertThatThrownBy(() -> login("senha-errada"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("isEnabled() deve refletir o campo ativo")
    void isEnabledReflectsAtivo() {
        assertThat(user.isEnabled()).isTrue();
        user.setAtivo(false);
        assertThat(user.isEnabled()).isFalse();
    }
}
