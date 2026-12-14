package com.example.poc.web;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.variable.api.history.HistoricVariableInstance;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    public record OrderRequest(String productId, int quantity, double amount, String customerEmail, String failAt) {}

    public record OrderResponse(String orderId, String processInstanceId, String status,
                                String failedStep, String failureReason, java.util.List<String> executedSteps) {}

    private final RuntimeService runtimeService;
    private final HistoryService historyService;

    public OrderController(RuntimeService runtimeService, HistoryService historyService) {
        this.runtimeService = runtimeService;
        this.historyService = historyService;
    }

    @PostMapping
    public OrderResponse placeOrder(@RequestBody OrderRequest request) {
        String orderId = "ORD-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId", orderId);
        vars.put("productId", request.productId());
        vars.put("quantity", request.quantity());
        vars.put("amount", request.amount());
        vars.put("customerEmail", request.customerEmail());
        vars.put("failAt", request.failAt());

        // All tasks are synchronous, so the process has finished when this call returns.
        ProcessInstance pi = runtimeService.startProcessInstanceByKey("orderProcess", orderId, vars);

        Map<String, Object> result = new HashMap<>();
        for (HistoricVariableInstance v : historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(pi.getId()).list()) {
            result.put(v.getVariableName(), v.getValue());
        }
        var steps = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(pi.getId()).activityType("serviceTask")
                .orderByHistoricActivityInstanceStartTime().asc()
                .orderByHistoricActivityInstanceId().asc()
                .list().stream().map(HistoricActivityInstance::getActivityId).toList();

        return new OrderResponse(orderId, pi.getId(), (String) result.get("orderStatus"),
                (String) result.get("failedStep"), (String) result.get("failureReason"), steps);
    }
}
