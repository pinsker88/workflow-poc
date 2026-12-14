package com.example.poc.delegate;

import com.example.poc.mock.ExternalServiceException;
import com.example.poc.mock.FraudService;
import com.example.poc.mock.InventoryService;
import com.example.poc.mock.LoyaltyService;
import com.example.poc.mock.NotificationService;
import com.example.poc.mock.OrderValidationService;
import com.example.poc.mock.PaymentService;
import com.example.poc.mock.ShippingService;
import java.math.BigDecimal;
import org.flowable.engine.delegate.BpmnError;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JavaDelegate beans referenced from order-process.bpmn20.xml via ${beanName}.
 * Forward steps wrap mock failures into a BPMN error (ORDER_FAILED) so the process
 * routes to the compensation throw event; compensation handlers undo completed steps.
 */
@Configuration
public class OrderDelegates {

    public static final String ORDER_FAILED = "ORDER_FAILED";
    private static final Logger log = LoggerFactory.getLogger(OrderDelegates.class);

    // ---------- forward steps ----------

    @Bean
    JavaDelegate validateOrderDelegate(OrderValidationService validation) {
        return step("validate", ex -> validation.validate(
                orderId(ex), str(ex, "productId"), quantity(ex), amount(ex), failAt(ex)));
    }

    @Bean
    JavaDelegate reserveInventoryDelegate(InventoryService inventory) {
        return step("reserve", ex -> ex.setVariable("reservationId",
                inventory.reserve(orderId(ex), str(ex, "productId"), quantity(ex), failAt(ex))));
    }

    @Bean
    JavaDelegate fraudCheckDelegate(FraudService fraud) {
        return step("fraud", ex -> fraud.check(orderId(ex), str(ex, "customerEmail"), amount(ex), failAt(ex)));
    }

    @Bean
    JavaDelegate chargePaymentDelegate(PaymentService payment) {
        return step("payment", ex -> ex.setVariable("paymentId",
                payment.charge(orderId(ex), amount(ex), failAt(ex))));
    }

    @Bean
    JavaDelegate createShipmentDelegate(ShippingService shipping) {
        return step("shipment", ex -> ex.setVariable("shipmentId",
                shipping.createShipment(orderId(ex), str(ex, "productId"), quantity(ex), failAt(ex))));
    }

    @Bean
    JavaDelegate awardLoyaltyDelegate(LoyaltyService loyalty) {
        return step("loyalty", ex -> ex.setVariable("loyaltyPoints",
                loyalty.award(orderId(ex), str(ex, "customerEmail"), amount(ex), failAt(ex))));
    }

    @Bean
    JavaDelegate sendConfirmationDelegate(NotificationService notification) {
        return step("notification", ex -> {
            notification.sendConfirmation(orderId(ex), str(ex, "customerEmail"), failAt(ex));
            ex.setVariable("orderStatus", "COMPLETED");
        });
    }

    // ---------- compensation handlers ----------

    @Bean
    JavaDelegate releaseInventoryDelegate(InventoryService inventory) {
        return ex -> inventory.release(orderId(ex), str(ex, "reservationId"));
    }

    @Bean
    JavaDelegate refundPaymentDelegate(PaymentService payment) {
        return ex -> payment.refund(orderId(ex), str(ex, "paymentId"), amount(ex));
    }

    @Bean
    JavaDelegate cancelShipmentDelegate(ShippingService shipping) {
        return ex -> shipping.cancelShipment(orderId(ex), str(ex, "shipmentId"));
    }

    @Bean
    JavaDelegate revokeLoyaltyDelegate(LoyaltyService loyalty) {
        return ex -> loyalty.revoke(orderId(ex), str(ex, "customerEmail"), (Integer) ex.getVariable("loyaltyPoints"));
    }

    // ---------- failure path ----------

    @Bean
    JavaDelegate sendFailureNotificationDelegate(NotificationService notification) {
        return ex -> {
            notification.sendFailure(orderId(ex), str(ex, "customerEmail"), str(ex, "failureReason"));
            ex.setVariable("orderStatus", "FAILED");
        };
    }

    // ---------- helpers ----------

    private static JavaDelegate step(String name, JavaDelegate body) {
        return ex -> {
            log.info("--> step '{}' (order {})", name, orderId(ex));
            try {
                body.execute(ex);
            } catch (ExternalServiceException e) {
                log.warn("<-- step '{}' FAILED: {} -> starting compensation", name, e.getMessage());
                ex.setVariable("failedStep", name);
                ex.setVariable("failureReason", e.getMessage());
                throw new BpmnError(ORDER_FAILED, e.getMessage());
            }
        };
    }

    private static String orderId(DelegateExecution ex) {
        return str(ex, "orderId");
    }

    private static String failAt(DelegateExecution ex) {
        return str(ex, "failAt");
    }

    private static String str(DelegateExecution ex, String name) {
        Object v = ex.getVariable(name);
        return v == null ? null : v.toString();
    }

    private static int quantity(DelegateExecution ex) {
        Object v = ex.getVariable("quantity");
        return v == null ? 0 : ((Number) v).intValue();
    }

    private static BigDecimal amount(DelegateExecution ex) {
        Object v = ex.getVariable("amount");
        return v == null ? null : new BigDecimal(v.toString());
    }
}
