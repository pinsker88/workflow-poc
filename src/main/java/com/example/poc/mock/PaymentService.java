package com.example.poc.mock;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final FailureSimulator failures;

    public PaymentService(FailureSimulator failures) {
        this.failures = failures;
    }

    public String charge(String orderId, BigDecimal amount, String failAt) {
        failures.maybeFail("payment", failAt);
        String paymentId = "PAY-" + UUID.randomUUID();
        log.info("[PAYMENT] charged {} for order {} -> {}", amount, orderId, paymentId);
        return paymentId;
    }

    public void refund(String orderId, String paymentId, BigDecimal amount) {
        log.info("[PAYMENT] COMPENSATION: refunded {} (payment {}) for order {}", amount, paymentId, orderId);
    }
}
