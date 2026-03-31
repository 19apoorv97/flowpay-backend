package com.flowpay.repository;

import com.flowpay.entity.BondInvestment;
import com.flowpay.enums.BondStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BondInvestmentRepository extends JpaRepository<BondInvestment, UUID> {
    List<BondInvestment> findByStatus(BondStatus status);
    List<BondInvestment> findByStatusAndMaturityDateLessThanEqual(BondStatus status, LocalDate date);
    Optional<BondInvestment> findByBondRef(String bondRef);

    @Query("SELECT COALESCE(SUM(b.accruedInterest), 0) FROM BondInvestment b WHERE b.status = :status AND b.createdAt BETWEEN :start AND :end")
    java.math.BigDecimal sumAccruedInterestBetween(
            @Param("status") BondStatus status,
            @Param("start") java.time.LocalDateTime start,
            @Param("end") java.time.LocalDateTime end);

    @Query("SELECT COUNT(b) FROM BondInvestment b WHERE b.status = :status")
    long countByStatus(@Param("status") BondStatus status);
}
