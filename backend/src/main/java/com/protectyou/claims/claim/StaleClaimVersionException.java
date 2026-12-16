package com.protectyou.claims.claim;

import java.util.LinkedHashMap;
import java.util.Map;

import com.protectyou.claims.common.ConflictException;

/** The client sent an old claim version: someone else changed the claim. HTTP 409. */
public class StaleClaimVersionException extends ConflictException {

    public StaleClaimVersionException(Long claimId, Long requestVersion, Long currentVersion) {
        super("Claim " + claimId + " was changed by someone else. Reload and try again.",
                properties(requestVersion, currentVersion));
    }

    private static Map<String, Object> properties(Long requestVersion, Long currentVersion) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("requestVersion", requestVersion);
        properties.put("currentVersion", currentVersion);
        return properties;
    }
}
