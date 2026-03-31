package com.flowpay.repository;

import com.flowpay.entity.CardStatement;
import com.flowpay.entity.MandatePull;
import com.flowpay.enums.MandatePullStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MandatePullRepository extends JpaRepository<MandatePull, UUID> {
    List<MandatePull> findByScheduledDateAndStatus(LocalDate scheduledDate, MandatePullStatus status);
    Optional<MandatePull> findByCardStatement(CardStatement cardStatement);
    Optional<MandatePull> findByNachReferenceId(String nachReferenceId);
}
