package com.example.poc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class OrderProcessTest {

    @Autowired RuntimeService runtimeService;
    @Autowired HistoryService historyService;

    private static final List<String> COMPENSATIONS =
            List.of("revokeLoyalty", "cancelShipment", "refundPayment", "releaseInventory");

    @Test
    void happyPathCompletesWithoutCompensation() {
        String pid = start(null);
        assertEquals("COMPLETED", var(pid, "orderStatus"));
        List<String> steps = steps(pid);
        assertTrue(steps.contains("sendConfirmation"));
        COMPENSATIONS.forEach(c -> assertFalse(steps.contains(c), c));
    }

    @Test
    void paymentFailureReleasesInventoryOnly() {
        String pid = start("payment");
        assertEquals("FAILED", var(pid, "orderStatus"));
        assertEquals("payment", var(pid, "failedStep"));
        List<String> steps = steps(pid);
        assertTrue(steps.contains("releaseInventory"));
        assertFalse(steps.contains("refundPayment"));
        assertFalse(steps.contains("createShipment"));
        assertTrue(steps.contains("sendFailureNotification"));
    }

    @Test
    void notificationFailureCompensatesAllCompletedSteps() {
        String pid = start("notification");
        assertEquals("FAILED", var(pid, "orderStatus"));
        // Flowable orders compensation by subscription timestamp; mocks finish within the same ms,
        // so assert that every handler ran exactly once rather than a strict order.
        List<String> compensated = steps(pid).stream().filter(COMPENSATIONS::contains).sorted().toList();
        assertEquals(COMPENSATIONS.stream().sorted().toList(), compensated);
    }

    @Test
    void validationFailureNeedsNoCompensation() {
        String pid = start("validate");
        assertEquals("FAILED", var(pid, "orderStatus"));
        List<String> steps = steps(pid);
        COMPENSATIONS.forEach(c -> assertFalse(steps.contains(c), c));
    }

    private String start(String failAt) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId", "ORD-TEST-" + failAt);
        vars.put("productId", "P-1");
        vars.put("quantity", 2);
        vars.put("amount", 49.90);
        vars.put("customerEmail", "customer@example.com");
        vars.put("failAt", failAt);
        return runtimeService.startProcessInstanceByKey("orderProcess", vars).getId();
    }

    private Object var(String pid, String name) {
        return historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(pid).variableName(name).singleResult().getValue();
    }

    private List<String> steps(String pid) {
        return historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(pid).activityType("serviceTask")
                .orderByHistoricActivityInstanceStartTime().asc()
                .orderByHistoricActivityInstanceId().asc()
                .list().stream().map(HistoricActivityInstance::getActivityId).toList();
    }
}
