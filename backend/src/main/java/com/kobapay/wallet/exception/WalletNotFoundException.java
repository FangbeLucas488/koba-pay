// Represents a wallet lookup whose id or owner has no wallet.
package com.kobapay.wallet.exception;

// Shares the application-wide missing-resource response behavior.
import com.kobapay.common.exception.ResourceNotFoundException;

/** Signals that a requested wallet could not be found. */
public class WalletNotFoundException extends ResourceNotFoundException {
    /** Creates a client-safe missing-wallet message. */
    public WalletNotFoundException() {
        // Names the requested resource without exposing persistence details.
        super("Wallet was not found.");
    }
}