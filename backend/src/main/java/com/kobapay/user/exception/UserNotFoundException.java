// Represents a profile lookup whose UUID does not exist.
package com.kobapay.user.exception;

// Shares the application-wide missing-resource response behavior.
import com.kobapay.common.exception.ResourceNotFoundException;

/** Signals that a requested user profile could not be found. */
public class UserNotFoundException extends ResourceNotFoundException {
    /** Creates a client-safe missing-user message. */
    public UserNotFoundException() {
        // Names the requested resource without exposing persistence details.
        super("User was not found.");
    }
}