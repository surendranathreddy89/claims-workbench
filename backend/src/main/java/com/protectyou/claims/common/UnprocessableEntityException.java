package com.protectyou.claims.common;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A well-formed request that breaks a business rule. Mapped to HTTP 422.
 * properties are copied into the problem+json response.
 */
public class UnprocessableEntityException extends RuntimeException {

    private final Map<String, Object> properties;

    public UnprocessableEntityException(String message, Map<String, Object> properties) {
        super(message);
        this.properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
    }

    public Map<String, Object> getProperties() {
        return properties;
    }
}
