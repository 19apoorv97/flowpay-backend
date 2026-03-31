package com.flowpay.repository;

import com.flowpay.entity.User;
import com.flowpay.enums.MandateStatus;
import com.flowpay.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findAllByRole(Role role);
    List<User> findAllByMandateStatus(MandateStatus mandateStatus);
}
