package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface IProductRepository extends JpaRepository<Product, Integer> {

    boolean existsByProdutoAndAtivoTrue(String produto);

    Optional<Product> findByIdAndAtivoTrue(Integer id);

    Page<Product> findAllByAtivoTrue(Pageable pageable);

    boolean existsByProdutoAndIdNotAndAtivoTrue(String produto, Integer id);


    boolean existsByProdutoAndAtivoTrueAndIdNot(String produto, Integer id);

    // Verifica e baixa o estoque em um único comando.
    // Retorna 1 se conseguiu baixar e 0 se não havia estoque suficiente.
    @Modifying
    @Query("""
            update Product p set p.estoque = p.estoque - :quantidade
            where p.id = :id and p.ativo = true and p.estoque >= :quantidade
            """)
    int baixarEstoque(@Param("id") Integer id, @Param("quantidade") Integer quantidade);

    // Devolve ao estoque as unidades de um pedido cancelado
    @Modifying
    @Query("update Product p set p.estoque = p.estoque + :quantidade where p.id = :id")
    int devolverEstoque(@Param("id") Integer id, @Param("quantidade") Integer quantidade);

    // Soma as unidades que chegaram. Retorna 0 se o produto não existe ou está inativo.
    @Modifying
    @Query("update Product p set p.estoque = p.estoque + :quantidade where p.id = :id and p.ativo = true")
    int reporEstoque(@Param("id") Integer id, @Param("quantidade") Integer quantidade);
}

