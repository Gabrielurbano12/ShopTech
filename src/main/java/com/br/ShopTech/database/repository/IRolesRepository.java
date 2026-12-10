package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Roles;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IRolesRepository extends JpaRepository<Roles, Integer> {

    Optional<Roles> findByNome(String role);
}
