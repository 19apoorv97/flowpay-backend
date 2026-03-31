package com.flowpay.repository;

import com.flowpay.entity.PoolLedger;
import com.flowpay.entity.User;
import com.flowpay.enums.PoolLedgerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface PoolLedgerRepository extends JpaRepository<PoolLedger, UUID> {
    List<PoolLedger> findByUserOrderByDepositedAtAsc(User user);
    List<PoolLedger> findByStatusOrderByDepositedAtAsc(PoolLedgerStatus status);

    @Query("SELECT pl FROM PoolLedger pl WHERE pl.user = :user AND pl.depositedAt BETWEEN :start AND :end ORDER BY pl.depositedAt ASC")
    List<PoolLedger> findByUserAndDepositedAtBetween(
            @Param("user") User user,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("SELECT pl FROM PoolLedger pl WHERE pl.user.id = :userId ORDER BY pl.depositedAt DESC")
    List<PoolLedger> findByUserIdOrderByDepositedAtDesc(@Param("userId") UUID userId);

    Page<PoolLedger> findAll(Pageable pageable);

    @Query("SELECT COALESCE(SUM(pl.depositAmount), 0) FROM PoolLedger pl WHERE pl.user.id = :userId")
    java.math.BigDecimal sumDepositsByUserId(@Param("userId") UUID userId);
}
