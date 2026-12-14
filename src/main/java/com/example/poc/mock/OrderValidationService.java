package com.example.poc.mock;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OrderValidationService {

    private static final Logger log = LoggerFactory.getLogger(OrderValidationService.class);
    private final FailureSimulator failures;

    public OrderValidationService(FailureSimulator failures) {
        this.failures = failures;
    }

    public void validate(String orderId, String productId, int quantity, BigDecimal amount, String failAt) {
        failures.maybeFail("validate", failAt);
        if (quantity <= 0 || amount == null || amount.signum() <= 0) {
            throw new ExternalServiceException("Invalid order: quantity=" + quantity + ", amount=" + amount);
        }
        log.info("[VALIDATION] order {} is valid (product={}, qty={}, amount={})", orderId, productId, quantity, amount);
    }
}
