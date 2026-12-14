package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;


public interface IOrderRepository extends JpaRepository<Order, Integer> {

    Optional<Order> findByIdAndUserId(Integer id, Integer userId);

    // As duas consultas abaixo travam o pedido (SELECT ... FOR UPDATE) até o fim da transação:
    // criar e aprovar pagamentos do mesmo pedido acontece um de cada vez.

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id and o.user.id = :userId")
    Optional<Order> findByIdAndUserIdForUpdate(@Param("id") Integer id, @Param("userId") Integer userId);



}
