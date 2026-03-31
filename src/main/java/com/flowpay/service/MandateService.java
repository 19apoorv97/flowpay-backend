package com.flowpay.service;

import com.flowpay.client.nach.MandateSetupResult;
import com.flowpay.client.nach.NachMandateClient;
import com.flowpay.dto.request.MandateSetupRequest;
import com.flowpay.dto.response.MandateStatusResponse;
import com.flowpay.entity.User;
import com.flowpay.enums.MandateStatus;
import com.flowpay.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MandateService {

    private final UserRepository userRepository;
    private final NachMandateClient nachMandateClient;
    private final UserService userService;

    @Transactional
    public MandateStatusResponse setupMandate(UUID userId, MandateSetupRequest request) {
        User user = userService.findById(userId);

        MandateSetupResult result = nachMandateClient.setupMandate(userId, request.getBankAccountNumber());

        user.setMandateStatus(MandateStatus.ACTIVE);
        user.setMandateReferenceId(result.getMandateRef());
        userRepository.save(user);

        log.info("Mandate set up for user {} — ref={}", userId, result.getMandateRef());
        return MandateStatusResponse.builder()
                .mandateStatus(MandateStatus.ACTIVE)
                .mandateReferenceId(result.getMandateRef())
                .build();
    }

    @Transactional(readOnly = true)
    public MandateStatusResponse getMandateStatus(UUID userId) {
        User user = userService.findById(userId);
        return MandateStatusResponse.builder()
                .mandateStatus(user.getMandateStatus())
                .mandateReferenceId(user.getMandateReferenceId())
                .build();
    }

    @Transactional
    public void pauseMandate(UUID userId) {
        User user = userService.findById(userId);
        user.setMandateStatus(MandateStatus.PAUSED);
        userRepository.save(user);
        log.info("Mandate paused for user {}", userId);
    }

    @Transactional
    public void resumeMandate(UUID userId) {
        User user = userService.findById(userId);
        user.setMandateStatus(MandateStatus.ACTIVE);
        userRepository.save(user);
        log.info("Mandate resumed for user {}", userId);
    }
}
