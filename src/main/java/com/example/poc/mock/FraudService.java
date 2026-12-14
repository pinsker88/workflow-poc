package com.example.poc.mock;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class FraudService {

    private static final Logger log = LoggerFactory.getLogger(FraudService.class);
    private final FailureSimulator failures;

    public FraudService(FailureSimulator failures) {
        this.failures = failures;
    }

    public void check(String orderId, String customerEmail, BigDecimal amount, String failAt) {
        failures.maybeFail("fraud", failAt);
        log.info("[FRAUD] order {} for {} ({}) passed fraud check", orderId, customerEmail, amount);
    }
}
