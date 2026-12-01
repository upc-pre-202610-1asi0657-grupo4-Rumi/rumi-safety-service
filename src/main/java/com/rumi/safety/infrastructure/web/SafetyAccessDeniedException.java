package com.rumi.safety.infrastructure.web;

/**
 * The signed-in user may not do this in the building (403): the building is not in its token, or its role is not a
 * building role.
 */
public class SafetyAccessDeniedException extends RuntimeException {

    public SafetyAccessDeniedException(String message) {
        super(message);
    }
}
