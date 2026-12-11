package com.br.ShopTech.config;

import com.br.ShopTech.database.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.br.ShopTech.service.UserDetailsServiceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    private static final String TOKEN = "token-assinado-valido";
    private static final String EMAIL = "fulano@teste.com";
    private static final Integer USER_ID = 1;

    @Mock
    private TokenProvider tokenProvider;

    @Mock
    private UserDetailsServiceImpl userDetailsService;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    @AfterEach
    void limparContexto() {
        // O SecurityContext é guardado por thread: limpar para um teste não vazar no outro
        SecurityContextHolder.clearContext();
    }

    private User buildUser(boolean ativo) {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        user.setAtivo(ativo);
        return user;
    }

    private MockFilterChain executarFiltroComToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + TOKEN);
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);
        return chain;
    }

    @Test
    @DisplayName("Deve autenticar o usuário ativo quando o token é válido")
    void shouldAuthenticateActiveUser() throws Exception {
        User ativo = buildUser(true);
        when(tokenProvider.isTokenValid(TOKEN)).thenReturn(true);
        when(tokenProvider.getUserId(TOKEN)).thenReturn(USER_ID);
        when(userDetailsService.loadUserById(USER_ID)).thenReturn(ativo);

        MockFilterChain chain = executarFiltroComToken();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isSameAs(ativo);
        assertThat(chain.getRequest()).isNotNull(); // a requisição seguiu adiante
    }

    @Test
    @DisplayName("Segurança: NÃO deve autenticar usuário inativado, mesmo com token válido emitido antes")
    void shouldNotAuthenticateInactiveUser() throws Exception {
        when(tokenProvider.isTokenValid(TOKEN)).thenReturn(true);
        when(tokenProvider.getUserId(TOKEN)).thenReturn(USER_ID);
        when(userDetailsService.loadUserById(USER_ID)).thenReturn(buildUser(false));

        MockFilterChain chain = executarFiltroComToken();

        // Sem autenticação no contexto -> o SecurityConfiguration responde 401 nas rotas protegidas
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    @DisplayName("Não deve autenticar quando o token é inválido ou expirado")
    void shouldNotAuthenticateInvalidToken() throws Exception {
        when(tokenProvider.isTokenValid(TOKEN)).thenReturn(false);

        executarFiltroComToken();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("Token antigo (subject = e-mail, de antes da mudança para id) é ignorado sem erro 500")
    void shouldIgnoreLegacyEmailToken() throws Exception {
        when(tokenProvider.isTokenValid(TOKEN)).thenReturn(true);
        when(tokenProvider.getUserId(TOKEN)).thenThrow(new NumberFormatException("For input string: \"" + EMAIL + "\""));

        MockFilterChain chain = executarFiltroComToken();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull(); // não estourou: a requisição seguiu (e vira 401 se a rota exigir login)
    }
}
