package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


public interface IUserRepository extends JpaRepository<User, Integer> {


    boolean existsByEmail(String email);

    boolean existsByTelefone(String telefone);

    Optional<User> findByIdAndAtivoTrue(Integer userId);

    Page<User> findAllByAtivoTrue(Pageable pageable);


}
