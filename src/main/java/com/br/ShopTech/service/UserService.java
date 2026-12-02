package com.br.ShopTech.service;


import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoRequest.UserRequestDto;
import com.br.ShopTech.dtoResponse.UserResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.EmailAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.TeleponeAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.UserNotFoundEx;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.Objects;

@Service
@AllArgsConstructor
public class UserService {

    private IUserRepository userRepository;

    @Transactional
    public UserResponseDto updateUser(UserRequestDto userDto, Integer userId) throws UserNotFoundEx, EmailAlreadyExistsEx, TeleponeAlreadyExistsEx {
        // Verifica se o usuário existe antes de atualizá-lo.
        User user = userRepository.findByIdAndAtivoTrue(userId)
                .orElseThrow(() -> new UserNotFoundEx("User not found"));

        // Verifica se o email ja esta cadastrado a um usuario
        if (!Objects.equals(user.getEmail(), userDto.getEmail())
                && userRepository.existsByEmail(userDto.getEmail())) {
            throw new EmailAlreadyExistsEx("Email already exists");
        }

        // Verifica se o telefone já esta cadastrado a um usuário
        if (!Objects.equals(user.getTelefone(), userDto.getTelefone())
                && userRepository.existsByTelefone(userDto.getTelefone())) {
            throw new TeleponeAlreadyExistsEx("Telefone already exists");
        }

        // Método na qual usuário consegue alterar nome, email e telefone
        user.setName(userDto.getName());
        user.setEmail(userDto.getEmail());
        user.setTelefone(userDto.getTelefone());
        user.setAtivo(true);

        // salva as alteracoes do usuario
        return new UserResponseDto(user.getId(),user.getName(),user.getEmail(), user.getTelefone());

    }

    // Metodo que busca usuario ativo pelo id e devolve o DTO
    @Transactional(readOnly = true)
    public UserResponseDto findByUserId(Integer userId) throws UserNotFoundEx {
        return toResponse(findActiveUser(userId));

        }

    // Metodo que retorna todos os usuarios ativos
    @Transactional(readOnly = true)
    public Page<UserResponseDto> findAllUsers(Pageable pageable) {
            return userRepository.findAllByAtivoTrue(pageable)
                .map(this::toResponse);
        }

    // Busca um unico usuario ativo pelo id (uso interno); inativo é tratado como inexistente
    @Transactional(readOnly = true)
    public User findActiveUser(Integer userId) throws UserNotFoundEx {
        return userRepository.findByIdAndAtivoTrue(userId)
                .orElseThrow(() -> new UserNotFoundEx("User not found"));
        }

    //Expõe as informações do usuario, sem senha
    private UserResponseDto toResponse(User user) {
        return new UserResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getTelefone()
        );
        }

    // Método que inativa o usuário, não é deletado
    @Transactional
    public void inativarUsuario(Integer userId) throws UserNotFoundEx {
        User user = findActiveUser(userId);

            user.setAtivo(false);
        }
}
