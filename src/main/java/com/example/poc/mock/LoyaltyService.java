package com.example.poc.mock;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LoyaltyService {

    private static final Logger log = LoggerFactory.getLogger(LoyaltyService.class);
    private final FailureSimulator failures;

    public LoyaltyService(FailureSimulator failures) {
        this.failures = failures;
    }

    public int award(String orderId, String customerEmail, BigDecimal amount, String failAt) {
        failures.maybeFail("loyalty", failAt);
        int points = amount.intValue();
        log.info("[LOYALTY] awarded {} points to {} for order {}", points, customerEmail, orderId);
        return points;
    }

    public void revoke(String orderId, String customerEmail, int points) {
        log.info("[LOYALTY] COMPENSATION: revoked {} points from {} for order {}", points, customerEmail, orderId);
    }
}
