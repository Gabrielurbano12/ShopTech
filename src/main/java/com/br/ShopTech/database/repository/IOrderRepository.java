package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;



public interface IOrderRepository extends JpaRepository<Order, Integer> {

}
