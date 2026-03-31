package com.flowpay.repository;

import com.flowpay.entity.PoolAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PoolAccountRepository extends JpaRepository<PoolAccount, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PoolAccount p WHERE p.id = 1")
    Optional<PoolAccount> findByIdWithLock();

    @Query("SELECT p FROM PoolAccount p WHERE p.id = 1")
    Optional<PoolAccount> findSingleton();
}
