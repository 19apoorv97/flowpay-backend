package com.flowpay.repository;

import com.flowpay.entity.CreditCard;
import com.flowpay.entity.User;
import com.flowpay.enums.StatementFetchMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CreditCardRepository extends JpaRepository<CreditCard, UUID> {
    List<CreditCard> findByUserAndIsActiveTrue(User user);
    Optional<CreditCard> findByIdAndUser(UUID id, User user);
    List<CreditCard> findByIsActiveTrueAndStatementFetchMethod(StatementFetchMethod method);
    List<CreditCard> findAllByIsActiveTrue();
}
