package com.flowpay.repository;

import com.flowpay.entity.CardStatement;
import com.flowpay.entity.CreditCard;
import com.flowpay.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CardStatementRepository extends JpaRepository<CardStatement, UUID> {
    Optional<CardStatement> findByCardAndStatementMonth(CreditCard card, String statementMonth);
    List<CardStatement> findByCardOrderByStatementMonthDesc(CreditCard card);

    @Query("SELECT cs FROM CardStatement cs WHERE cs.paymentStatus IN :statuses AND cs.dueDate <= :dueDate ORDER BY cs.dueDate ASC")
    List<CardStatement> findPendingByDueDateLessThanEqual(
            @Param("statuses") List<PaymentStatus> statuses,
            @Param("dueDate") LocalDate dueDate);

    @Query("SELECT cs FROM CardStatement cs WHERE cs.card.user.id = :userId ORDER BY cs.statementMonth DESC")
    List<CardStatement> findByCardUserId(@Param("userId") UUID userId);

    @Query("SELECT cs FROM CardStatement cs WHERE cs.card.user.id = :userId AND cs.statementMonth = :month")
    List<CardStatement> findByCardUserIdAndMonth(@Param("userId") UUID userId, @Param("month") String month);
}
