package com.protectyou.claims.common;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** The data changed since the client read it (stale version). Mapped to HTTP 409. */
public class ConflictException extends RuntimeException {

    private final Map<String, Object> properties;

    public ConflictException(String message, Map<String, Object> properties) {
        super(message);
        this.properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
    }

    public Map<String, Object> getProperties() {
        return properties;
    }
}
