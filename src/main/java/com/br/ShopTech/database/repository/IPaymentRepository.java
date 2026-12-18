package com.br.ShopTech.database.repository;

import com.br.ShopTech.database.model.Payment;
import enums.StatusPagamentoEnum;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;


public interface IPaymentRepository extends JpaRepository<Payment, Integer> {

    Page<Payment> findByUserId(Pageable pageable, Integer userId);

    Optional<Payment> findByIdAndUserId(Integer id, Integer userId);

    boolean existsByOrderIdAndStatusIn(Integer orderId, Collection<StatusPagamentoEnum> status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Integer id);
}
