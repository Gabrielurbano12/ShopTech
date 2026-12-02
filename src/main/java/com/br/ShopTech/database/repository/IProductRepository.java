package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IProductRepository extends JpaRepository<Product, Integer> {

    boolean existsByProdutoAndAtivoTrue(String produto);

    Optional<Product> findByIdAndAtivoTrue(Integer id);

    Page<Product> findAllByAtivoTrue(Pageable pageable);

    boolean existsByProdutoAndIdNotAndAtivoTrue(String produto, Integer id);


    boolean existsByProdutoAndAtivoTrueAndIdNot(String produto, Integer id);
}

