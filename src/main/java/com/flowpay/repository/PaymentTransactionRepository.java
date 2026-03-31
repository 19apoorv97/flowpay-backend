package com.flowpay.repository;

import com.flowpay.entity.PaymentTransaction;
import com.flowpay.entity.User;
import com.flowpay.enums.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {
    Page<PaymentTransaction> findByStatus(TransactionStatus status, Pageable pageable);
    List<PaymentTransaction> findByUser(User user);
    Optional<PaymentTransaction> findByBankReferenceId(String bankReferenceId);
    Page<PaymentTransaction> findAll(Pageable pageable);

    @Query("SELECT pt FROM PaymentTransaction pt WHERE pt.cardStatement.card.id = :cardId ORDER BY pt.initiatedAt DESC")
    List<PaymentTransaction> findByCardId(@Param("cardId") UUID cardId);
}
