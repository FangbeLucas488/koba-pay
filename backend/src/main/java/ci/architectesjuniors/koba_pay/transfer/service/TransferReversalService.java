package ci.architectesjuniors.koba_pay.transfer.service;

import java.util.UUID;

import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;

/**
 * Back-office use case: cancel a transfer that was sent to the wrong person.
 * Sending a transfer lives in {@link TransferService}; this service only reverses one.
 */
public interface TransferReversalService {

    /**
     * Takes the money back from the recipient and refunds the sender.
     * <p>
     * Allowed only if the transfer is the sender's last transaction, has not been reversed
     * yet, and the recipient still has enough balance.
     *
     * @param transferReference reference shared by the two legs of the transfer to cancel
     * @return the refund transaction seen by the sender
     */
    TransactionResponse reverse(UUID transferReference);
}