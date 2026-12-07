package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.CrudRepository;

public interface IOrderItemRepository extends JpaRepository<OrderItem, Integer> {


}
