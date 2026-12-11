package com.br.ShopTech.config;

import com.br.ShopTech.database.model.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.jsonwebtoken.security.WeakKeyException;

class TokenProviderTest {

    // Chave só para teste (HS256 exige no mínimo 32 bytes)
    private static final String KEY = "chave-de-teste-com-pelo-menos-32-bytes!!";

    private TokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new TokenProvider();
        ReflectionTestUtils.setField(tokenProvider, "key", KEY);
        ReflectionTestUtils.setField(tokenProvider, "expirationTime", 60_000L);
        tokenProvider.init(); // o Spring chamaria sozinho (@PostConstruct); no teste chamamos à mão
    }

    private String gerarTokenPara(User user) {
        return tokenProvider.gerarToken(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    @Test
    @DisplayName("O token identifica o usuário pelo ID (subject), não pelo e-mail")
    void tokenSubjectIsUserId() {
        User user = new User();
        user.setId(42);
        user.setEmail("fulano@teste.com");

        String token = gerarTokenPara(user);

        assertThat(tokenProvider.isTokenValid(token)).isTrue();
        assertThat(tokenProvider.getUserId(token)).isEqualTo(42);
    }

    @Test
    @DisplayName("Segurança: trocar o e-mail depois do login não muda a quem o token pertence")
    void emailChangeDoesNotAffectToken() {
        User user = new User();
        user.setId(42);
        user.setEmail("antigo@teste.com");
        String token = gerarTokenPara(user);

        user.setEmail("novo@teste.com"); // usuário troca de e-mail

        assertThat(tokenProvider.getUserId(token)).isEqualTo(42);
    }

    @Test
    @DisplayName("Token antigo com e-mail no subject: getUserId lança NumberFormatException (o filtro trata)")
    void legacyEmailTokenThrows() {
        String tokenAntigo = Jwts.builder()
                .subject("fulano@teste.com")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(KEY.getBytes()))
                .compact();

        assertThat(tokenProvider.isTokenValid(tokenAntigo)).isTrue(); // assinatura ok...
        assertThatThrownBy(() -> tokenProvider.getUserId(tokenAntigo)) // ...mas não tem id
                .isInstanceOf(NumberFormatException.class);
    }

    @Test
    @DisplayName("Token assinado com outra chave é inválido")
    void tokenWithOtherKeyIsInvalid() {
        String forjado = Jwts.builder()
                .subject("1")
                .signWith(Keys.hmacShaKeyFor("outra-chave-qualquer-com-32-bytes-ou-mais".getBytes()))
                .compact();

        assertThat(tokenProvider.isTokenValid(forjado)).isFalse();
    }

    @Test
    @DisplayName("Texto qualquer, vazio ou nulo não é token válido (e não lança exceção)")
    void garbageIsInvalid() {
        assertThat(tokenProvider.isTokenValid("isto-nao-e-um-jwt")).isFalse();
        assertThat(tokenProvider.isTokenValid("")).isFalse();
        assertThat(tokenProvider.isTokenValid(null)).isFalse();
    }

    @Test
    @DisplayName("Fail-fast: chave JWT curta demais impede a aplicação de subir")
    void weakKeyFailsAtStartup() {
        TokenProvider comChaveFraca = new TokenProvider();
        ReflectionTestUtils.setField(comChaveFraca, "key", "curta");

        assertThatThrownBy(comChaveFraca::init)
                .isInstanceOf(WeakKeyException.class);
    }
}
