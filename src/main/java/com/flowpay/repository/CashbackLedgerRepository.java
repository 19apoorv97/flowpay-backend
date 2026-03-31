package com.flowpay.repository;

import com.flowpay.entity.CashbackLedger;
import com.flowpay.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CashbackLedgerRepository extends JpaRepository<CashbackLedger, UUID> {
    List<CashbackLedger> findByUserOrderByMonthDesc(User user);
    List<CashbackLedger> findByMonth(String month);
    Optional<CashbackLedger> findByUserAndMonth(User user, String month);

    @Query("SELECT COALESCE(SUM(cl.netCashback), 0) FROM CashbackLedger cl WHERE cl.user.id = :userId")
    BigDecimal sumNetCashbackByUserId(@Param("userId") UUID userId);

    @Query("SELECT COALESCE(SUM(cl.netCashback), 0) FROM CashbackLedger cl WHERE cl.month = :month")
    BigDecimal sumNetCashbackByMonth(@Param("month") String month);

    @Query("SELECT COALESCE(SUM(cl.platformFeeDeducted), 0) FROM CashbackLedger cl WHERE cl.month = :month")
    BigDecimal sumPlatformFeeByMonth(@Param("month") String month);
}
