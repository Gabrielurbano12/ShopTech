package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


public interface IOrderRepository extends JpaRepository<Order, Integer> {

    Optional<Order> findByIdAndUserId(Integer id, Integer userId);



}
