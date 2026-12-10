package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.User;
import com.br.ShopTech.dtoResponse.UserResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


public interface IUserRepository extends JpaRepository<User, Integer> {


    boolean existsByEmail(String email);

    Optional<User> findByIdAndAtivoTrue(Integer userId);

    Page<User> findAllByAtivoTrue(Pageable pageable);

    Optional<User> findByEmail(String email);




}
