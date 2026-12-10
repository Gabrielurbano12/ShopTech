package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ICartRepository extends JpaRepository<Cart, Integer> {

    boolean existsByUserIdAndAtivoTrue(Integer id);

    Optional<Cart> findByIdAndAtivoTrue(Integer id);

    Page<Cart> findAllByAtivoTrue(Pageable pageable);

    Optional<Cart> findByUserIdAndAtivoTrue(Integer userId);

     boolean existsByUserIdAndAtivoTrueAndIdNot(Integer userId, Integer cartId);

    Optional<Cart> findByIdAndUserIdAndAtivoTrue(Integer cartId, Integer userId);

}
