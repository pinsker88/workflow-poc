package com.example.poc.mock;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private final FailureSimulator failures;

    public InventoryService(FailureSimulator failures) {
        this.failures = failures;
    }

    public String reserve(String orderId, String productId, int quantity, String failAt) {
        failures.maybeFail("reserve", failAt);
        String reservationId = "RES-" + UUID.randomUUID();
        log.info("[INVENTORY] reserved {} x {} for order {} -> {}", quantity, productId, orderId, reservationId);
        return reservationId;
    }

    public void release(String orderId, String reservationId) {
        log.info("[INVENTORY] COMPENSATION: released reservation {} for order {}", reservationId, orderId);
    }
}
