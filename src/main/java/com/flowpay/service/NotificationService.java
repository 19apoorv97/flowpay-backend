package com.flowpay.service;

import com.flowpay.entity.CashbackLedger;
import com.flowpay.entity.MandatePull;
import com.flowpay.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:noreply@flowpay.com}")
    private String fromEmail;

    @Value("${app.mail.admin-email:admin@flowpay.com}")
    private String adminEmail;

    @Async
    public void sendCashbackEmail(User user, CashbackLedger cashback) {
        String subject = "FlowPay Cashback Credited — " + cashback.getMonth();
        String body = String.format(
                "Hi %s,%n%nGreat news! Your FlowPay cashback for %s has been credited.%n%n" +
                "  Avg Pool Contribution : ₹%.2f%n" +
                "  Gross Bond Return Share: ₹%.2f%n" +
                "  Platform Fee (40%%)    : ₹%.2f%n" +
                "  Net Cashback (60%%)    : ₹%.2f%n%n" +
                "Your wallet balance has been updated. Thank you for being a FlowPay member!%n%n" +
                "Regards,%nFlowPay Team",
                user.getName(),
                cashback.getMonth(),
                cashback.getAvgPoolContribution(),
                cashback.getGrossBondReturnShare(),
                cashback.getPlatformFeeDeducted(),
                cashback.getNetCashback()
        );
        sendEmail(user.getEmail(), subject, body);
    }

    @Async
    public void sendMandateFailureEmail(User user, MandatePull pull) {
        String subject = "FlowPay — Auto-Debit Failed";
        String body = String.format(
                "Hi %s,%n%nYour auto-debit of ₹%.2f scheduled for %s has failed after %d attempt(s).%n%n" +
                "Please ensure sufficient funds in your linked bank account.%n" +
                "Contact support@flowpay.com for assistance.%n%n" +
                "Regards,%nFlowPay Team",
                user.getName(),
                pull.getPullAmount(),
                pull.getScheduledDate(),
                pull.getRetryCount()
        );
        sendEmail(user.getEmail(), subject, body);
        sendAdminAlertEmail("Mandate Pull Failed — User: " + user.getEmail(),
                "User " + user.getEmail() + " mandate pull of ₹" + pull.getPullAmount() +
                " failed after " + pull.getRetryCount() + " retries.");
    }

    @Async
    public void sendAdminAlertEmail(String subject, String body) {
        sendEmail(adminEmail, "[FlowPay Alert] " + subject, body);
    }

    @Async
    public void sendPaymentFailureAlert(String statementInfo, String reason) {
        sendAdminAlertEmail("Bill Payment Failed", "Statement: " + statementInfo + "\nReason: " + reason);
    }

    @Async
    public void sendPoolRedAlert(double ratio) {
        sendAdminAlertEmail("URGENT: Pool Liquidity RED",
                String.format("Pool liquidity has dropped to %.2f%%. Immediate action required!%n" +
                        "Consider early bond redemption or pausing new onboarding.", ratio));
    }

    private void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to {} — subject: {}", to, subject);
        } catch (Exception e) {
            log.warn("Failed to send email to {} — {}: {}", to, subject, e.getMessage());
        }
    }
}
