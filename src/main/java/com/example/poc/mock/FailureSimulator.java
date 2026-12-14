package com.example.poc.mock;

import org.springframework.stereotype.Component;

/**
 * Lets a caller force a mocked external call to fail by passing failAt=<step>.
 */
@Component
public class FailureSimulator {

    public void maybeFail(String step, String failAt) {
        if (step.equalsIgnoreCase(failAt)) {
            throw new ExternalServiceException("Simulated failure in step '" + step + "'");
        }
    }
}
