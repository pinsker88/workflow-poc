package com.example.poc.mock;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ShippingService {

    private static final Logger log = LoggerFactory.getLogger(ShippingService.class);
    private final FailureSimulator failures;

    public ShippingService(FailureSimulator failures) {
        this.failures = failures;
    }

    public String createShipment(String orderId, String productId, int quantity, String failAt) {
        failures.maybeFail("shipment", failAt);
        String shipmentId = "SHP-" + UUID.randomUUID();
        log.info("[SHIPPING] created shipment {} for order {} ({} x {})", shipmentId, orderId, quantity, productId);
        return shipmentId;
    }

    public void cancelShipment(String orderId, String shipmentId) {
        log.info("[SHIPPING] COMPENSATION: cancelled shipment {} for order {}", shipmentId, orderId);
    }
}
