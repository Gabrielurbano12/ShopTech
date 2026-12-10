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
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import enums.RoleTypeEnum;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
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

        passwordEncoder.encode(dto.getPassword());
    }

    public TokenResponseDto login(LoginRequestDto dto) throws EmailAlreadyExistsEx {
        try {
          Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword()));
          String token = tokenProvider.gerarToken(authentication);

          return new TokenResponseDto(token, expirationTime);

        }catch (BadCredentialsException e){
            throw new BadCredentialsException("Incorrect email or password");

        }catch (Exception e){
            throw e;
        }
    }
}
