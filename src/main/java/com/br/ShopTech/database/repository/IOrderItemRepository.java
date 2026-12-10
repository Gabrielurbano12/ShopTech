package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.model.OrderItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface IOrderItemRepository extends JpaRepository<OrderItem, Integer> {

    Page<OrderItem> findByOrderId(Pageable pageable, Integer orderId);

   boolean existsByOrderIdAndProductId(Integer orderId, Integer productId);


   Optional<OrderItem>findByOrderId(Integer orderId);

   Optional<OrderItem> findByIdAndOrderId(Integer orderId, Integer userId);
}
