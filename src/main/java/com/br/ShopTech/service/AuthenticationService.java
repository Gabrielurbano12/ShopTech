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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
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

        Roles role = rolesRepository.findByNome(RoleTypeEnum.ROLE_CLIENTE.name())
                .orElseGet(()-> rolesRepository.save(Roles.builder()
                        .nome(RoleTypeEnum.ROLE_CLIENTE.name())
                        .build()));

        userRepository.save(User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .roles(Set.of(role))
                .password(passwordEncoder.encode(dto.getPassword()))
                .build());
    }

    public TokenResponseDto login(LoginRequestDto dto) {
        loginAttemptService.checkNotBlocked(dto.getEmail());

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword()));
        } catch (AuthenticationException e) {
            log.warn("Falha de login: email={} motivo={}",
                    sanitizar(dto.getEmail()), e.getClass().getSimpleName()); //mostra o tipo real
            loginAttemptService.loginFailed(dto.getEmail());
            throw e;
        }

        loginAttemptService.loginSucceeded(dto.getEmail());
        return new TokenResponseDto(tokenProvider.gerarToken(authentication), expirationTime);
    }

    private String sanitizar(String valor) {
        return valor == null ? "null" : valor.replaceAll("[\r\n]", "_");
    }
}
