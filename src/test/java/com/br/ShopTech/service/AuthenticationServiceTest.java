package com.br.ShopTech.service;

import com.br.ShopTech.config.TokenProvider;
import com.br.ShopTech.database.model.Roles;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.IRolesRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoRequest.LoginRequestDto;
import com.br.ShopTech.dtoRequest.RegisterRequestDto;
import com.br.ShopTech.dtoResponse.TokenResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.EmailAlreadyExistsEx;
import com.br.ShopTech.exceptionTooManyRequests.TooManyLoginAttemptsEx;
import enums.RoleTypeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock private IUserRepository userRepository;
    @Mock private IRolesRepository rolesRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private TokenProvider tokenProvider;
    @Mock private LoginAttemptService loginAttemptService;

    @InjectMocks
    private AuthenticationService authenticationService;

    private RegisterRequestDto cadastro() {
        return new RegisterRequestDto("Fulano", "fulano@teste.com", "senhaForte123");
    }

    @Test
    @DisplayName("Cadastro: calcula o hash da senha UMA vez só e salva o hash (nunca a senha pura)")
    void registerEncodesPasswordOnce() throws Exception {
        Roles aluno = Roles.builder().nome(RoleTypeEnum.ROLE_CLIENTE.name()).build();
        when(userRepository.findByEmail("fulano@teste.com")).thenReturn(Optional.empty());
        when(rolesRepository.findByNome(RoleTypeEnum.ROLE_CLIENTE.name())).thenReturn(Optional.of(aluno));
        when(passwordEncoder.encode("senhaForte123")).thenReturn("$2a$hash");

        authenticationService.register(cadastro());

        verify(passwordEncoder, times(1)).encode("senhaForte123"); // antes eram 2 vezes
        ArgumentCaptor<User> salvo = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(salvo.capture());
        assertThat(salvo.getValue().getPassword()).isEqualTo("$2a$hash");
        assertThat(salvo.getValue().getRoles()).containsExactly(aluno);
    }

    @Test
    @DisplayName("Cadastro: e-mail já usado -> EmailAlreadyExistsEx, sem gastar tempo com hash")
    void registerDuplicatedEmail() {
        when(userRepository.findByEmail("fulano@teste.com")).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> authenticationService.register(cadastro()))
                .isInstanceOf(EmailAlreadyExistsEx.class);

        verifyNoInteractions(passwordEncoder);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Login: credenciais corretas devolvem o token gerado")
    void loginSuccess() {
        Authentication autenticado = new UsernamePasswordAuthenticationToken(new User(), null, List.of());
        when(authenticationManager.authenticate(any())).thenReturn(autenticado);
        when(tokenProvider.gerarToken(autenticado)).thenReturn("jwt-gerado");

        TokenResponseDto resposta = authenticationService.login(new LoginRequestDto("fulano@teste.com", "senhaForte123"));

        assertThat(resposta.token()).isEqualTo("jwt-gerado");
        verify(loginAttemptService).loginSucceeded("fulano@teste.com"); // zera o contador
        verify(loginAttemptService, never()).loginFailed(any());
    }

    @Test
    @DisplayName("Login: credenciais erradas propagam a MESMA BadCredentialsException (rastro preservado)")
    void loginWrongPassword() {
        BadCredentialsException original = new BadCredentialsException("Bad credentials");
        when(authenticationManager.authenticate(any())).thenThrow(original);

        assertThatThrownBy(() -> authenticationService.login(new LoginRequestDto("fulano@teste.com", "errada")))
                .isSameAs(original); // não é recriada: a causa original chega inteira ao log/handler

        verifyNoInteractions(tokenProvider);
        verify(loginAttemptService).loginFailed("fulano@teste.com"); // falha contada
        verify(loginAttemptService, never()).loginSucceeded(any());
    }

    @Test
    @DisplayName("Login: e-mail bloqueado -> 429 SEM nem conferir a senha (nem a senha certa passa)")
    void loginBlocked() {
        doThrow(new TooManyLoginAttemptsEx(600)).when(loginAttemptService).checkNotBlocked("fulano@teste.com");

        assertThatThrownBy(() -> authenticationService.login(new LoginRequestDto("fulano@teste.com", "senhaCerta123")))
                .isInstanceOf(TooManyLoginAttemptsEx.class);

        verifyNoInteractions(authenticationManager, tokenProvider);
    }
}
