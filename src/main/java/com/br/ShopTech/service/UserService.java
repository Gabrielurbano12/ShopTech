package com.br.ShopTech.service;


import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoRequest.UserRequestDto;
import com.br.ShopTech.dtoResponse.UserResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.EmailAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UserService {

    private final IUserRepository userRepository;

    @Transactional
    public UserResponseDto updateUser(UserRequestDto userDto, Integer userId) throws UserNotFoundEx, EmailAlreadyExistsEx{
        // Verifica se o usuário existe antes de atualizá-lo.
        User user = findActiveUser(userId);

        // Verifica se o email ja esta cadastrado a um usuario
        if (!Objects.equals(user.getEmail(), userDto.getEmail())
                && userRepository.existsByEmail(userDto.getEmail())) {
            throw new EmailAlreadyExistsEx("Email already in use");
        }

        // Método na qual usuário consegue alterar nome, email e telefone
        user.setName(userDto.getName());
        user.setEmail(userDto.getEmail());
        user.setAtivo(true);

        // salva as alteracoes do usuario
        return new UserResponseDto(user.getId(),user.getName(),user.getEmail());

    }

    // Metodo que busca usuario ativo pelo id e devolve o DTO
    @Transactional(readOnly = true)
    public UserResponseDto findByUserId(Integer id) throws UserNotFoundEx {
        return toResponse(findActiveUser(id));
        }

    // Metodo que retorna todos os usuarios ativos
    @Transactional(readOnly = true)
    public Page<UserResponseDto> findAllUsers(Pageable pageable) {
            return userRepository.findAllByAtivoTrue(pageable)
                .map(this::toResponse);
        }

    //Busca um unico usuario ativo pelo id (uso interno); inativo é tratado como inexistente
    private User findActiveUser(Integer userId) throws UserNotFoundEx {
        return userRepository.findByIdAndAtivoTrue(userId)
                .orElseThrow(() -> new UserNotFoundEx("User not found"));
        }

    //Expõe as informações do usuario, sem senha
    private UserResponseDto toResponse(User user) {
        return new UserResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail()

        );
        }

    // Método que inativa o usuário, não é deletado
    @Transactional
    public void inativarUsuario(Integer userId) throws UserNotFoundEx {
        User user = findActiveUser(userId);

            user.setAtivo(false);
        }
}
