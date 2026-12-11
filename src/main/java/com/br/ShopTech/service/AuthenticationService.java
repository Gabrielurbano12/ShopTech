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
import enums.RoleTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final IUserRepository userRepository;
    private final IRolesRepository rolesRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenProvider tokenProvider;
    private final LoginAttemptService loginAttemptService;

    @Value("${jwt.expiration}")
    private long expirationTime;


    public void register(RegisterRequestDto dto) throws EmailAlreadyExistsEx {
        if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsEx("Email already in use");
        }

        Roles role = rolesRepository.findByNome(RoleTypeEnum.ROLE_ALUNO.name())
                .orElseGet(()-> rolesRepository.save(Roles.builder()
                        .nome(RoleTypeEnum.ROLE_ALUNO.name())
                        .build()));

        userRepository.save(User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .roles(Set.of(role))
                .password(passwordEncoder.encode(dto.getPassword()))
                .build());
    }

    public TokenResponseDto login(LoginRequestDto dto) {
        // 1) E-mail bloqueado por excesso de falhas? -> 429, sem nem conferir a senha
        loginAttemptService.checkNotBlocked(dto.getEmail());

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword()));
        } catch (BadCredentialsException e) {
            // 2) Senha errada (ou e-mail inexistente): conta a falha e relança a MESMA exceção,
            //    que segue até o ConflictExceptionHandler (401 "Invalid credentials")
            loginAttemptService.loginFailed(dto.getEmail());
            throw e;
        }

        // 3) Deu certo: zera o contador
        loginAttemptService.loginSucceeded(dto.getEmail());
        return new TokenResponseDto(tokenProvider.gerarToken(authentication), expirationTime);
    }
}
