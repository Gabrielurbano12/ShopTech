package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ICategoryRepository extends JpaRepository<Category, Integer> {




    Optional<Category> findByIdAndAtivoTrue(Integer categoryId);

    Page<Category> findAllByAtivoTrue(Pageable pageable);

    boolean existsByCategoriaAndAtivoTrue(String categoria);

    boolean existsByCategoriaAndIdNotAndAtivoTrue(String categoria, Integer id);

    List<Category> findAllByIdInAndAtivoTrue(Collection<Integer> ids);

    boolean existsByCategoriaAndAtivoTrueAndIdNot(String categoria, Integer id);
}