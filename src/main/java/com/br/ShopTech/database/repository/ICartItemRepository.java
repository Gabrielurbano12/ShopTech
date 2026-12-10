package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.CartItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;

public interface ICartItemRepository extends JpaRepository<CartItem, Integer> {

    Optional<CartItem> findByCartIdAndProductId(Integer cartId, Integer productId);

    Page<CartItem>findByCartId(Pageable pageable, Integer cartId);

    Optional<CartItem> findByIdAndCartId(Integer id, Integer cartId);

    boolean existsByCartIdAndProductId(Integer cartId, Integer productId);

    Optional<CartItem> findByIdAndCartIdAndCartUserId(Integer id, Integer cartId, Integer userId);

}
