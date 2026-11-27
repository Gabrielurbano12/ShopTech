package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Category;
import com.br.ShopTech.database.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ICategoryRepository extends JpaRepository<Category, Integer> {


    Optional<Category> findByIdAndAtivoTrue(Integer id);

    Page<Category> findAllByAtivoTrue(Pageable pageable);

    boolean existsByCategoriaAndAtivoTrue(String categoria);

    boolean existsByCategoriaAndIdNotAndAtivoTrue(String categoria, Integer id);
}