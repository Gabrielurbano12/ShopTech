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

    // Credenciais erradas -> o AuthenticationManager lança BadCredentialsException,
    // que sobe sozinha até o ConflictExceptionHandler (401 "Invalid credentials").
    // Não é preciso try/catch aqui.
    public TokenResponseDto login(LoginRequestDto dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword()));

        return new TokenResponseDto(tokenProvider.gerarToken(authentication), expirationTime);
    }
}
