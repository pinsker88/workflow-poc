package com.example.poc.mock;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final FailureSimulator failures;

    public NotificationService(FailureSimulator failures) {
        this.failures = failures;
    }

    public void sendConfirmation(String orderId, String customerEmail, String failAt) {
        failures.maybeFail("notification", failAt);
        log.info("[NOTIFICATION] sent confirmation for order {} to {}", orderId, customerEmail);
    }

    public void sendFailure(String orderId, String customerEmail, String reason) {
        log.info("[NOTIFICATION] sent FAILURE notice for order {} to {}: {}", orderId, customerEmail, reason);
    }
}
