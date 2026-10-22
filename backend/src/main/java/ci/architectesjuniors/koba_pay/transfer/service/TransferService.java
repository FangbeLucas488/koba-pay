package ci.architectesjuniors.koba_pay.transfer.service;

import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transfer.dto.TransferRequest;

/**
 * Business logic of peer-to-peer transfers between KobaPay users.
 *
 * <p>
 * A transfer is recorded as two linked transactions that share the same
 * transfer reference:
 * a {@code WITHDRAWAL} on the sender's wallet and a {@code DEPOSIT} on the
 * recipient's wallet.
 * Each one points to the wallet on the other side, so both users can see who
 * sent or received the money.
 */
public interface TransferService {

    /**
     * Moves money from the sender's wallet to the wallet of the user owning the
     * given phone number.
     * Everything happens in one database transaction: either both legs are
     * recorded, or none is.
     *
     * @param senderUserId id of the authenticated user who sends the money
     * @param request      recipient phone number, amount and optional note
     * @return the sender-side transaction (type {@code WITHDRAWAL}), including the
     *         recipient as counterparty
     * @throws ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException        unknown
     *                                                                                      recipient,
     *                                                                                      or
     *                                                                                      transfer
     *                                                                                      to
     *                                                                                      oneself
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException    a
     *                                                                                      wallet
     *                                                                                      is
     *                                                                                      missing
     * @throws ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException the
     *                                                                                      sender's
     *                                                                                      balance
     *                                                                                      is
     *                                                                                      too
     *                                                                                      low
     */
    TransactionResponse transfer(Long senderUserId, TransferRequest request);
}
