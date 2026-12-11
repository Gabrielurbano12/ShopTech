package com.br.ShopTech.controller;

import org.springframework.web.bind.annotation.ResponseStatus;

import org.springframework.http.HttpStatus;

import com.br.ShopTech.dtoRequest.LoginRequestDto;
import com.br.ShopTech.dtoRequest.RegisterRequestDto;
import com.br.ShopTech.dtoResponse.TokenResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.EmailAlreadyExistsEx;
import com.br.ShopTech.service.AuthenticationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/v1/auth")
public class AuthController {

    private final AuthenticationService authenticationService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@RequestBody @Valid RegisterRequestDto dto) throws EmailAlreadyExistsEx{
        authenticationService.register(dto);
    }

    @PostMapping("/login")
    public TokenResponseDto login(@RequestBody @Valid LoginRequestDto loginRequestDto) {
       return authenticationService.login(loginRequestDto);
    }
}
