package com.CleanPay.api.application.exception;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;

@Getter
public class IdempotencyConflictException extends RuntimeException {
    private final JsonNode responseBody;

    public IdempotencyConflictException(JsonNode responseBody) {
        super("Conflito de Idempotência: Operação já realizada.");
        System.out.println("responseBody = " + responseBody);
        this.responseBody = responseBody;
    }
}
