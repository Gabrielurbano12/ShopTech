package com.br.ShopTech.controller;


import com.br.ShopTech.dtoRequest.UserRequestDto;
import com.br.ShopTech.dtoResponse.UserResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.EmailAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.TeleponeAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import com.br.ShopTech.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;



@Controller
@RequiredArgsConstructor
@Validated
@RequestMapping("/v1/user")
public class UserController {

    private final UserService userService;

    // Busca usuario ativo pelo id, responsabilidade do proprio usuario e de administradores
    @GetMapping("/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public UserResponseDto getUserById(@PathVariable Integer userId) throws UserNotFoundEx {
        return userService.findByUserId(userId);
    }

    // Busca todos os usuarios ativos
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<UserResponseDto> getAllUsers(Pageable pageable) {
        return userService.findAllUsers(pageable);
    }

    // altera as informacoes do proprio usuario
    @PutMapping("/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public void updateUser(@RequestBody @Valid UserRequestDto userDto, @PathVariable Integer userId) throws UserNotFoundEx, EmailAlreadyExistsEx, TeleponeAlreadyExistsEx {
        userService.updateUser(userDto,userId);
    }

    // Metodo que inativa o usuario, responsabilidade de administradores
    @PatchMapping("/{userId}/inativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativarUser(@PathVariable Integer userId) throws UserNotFoundEx {
        userService.inativarUsuario(userId);
    }
}
