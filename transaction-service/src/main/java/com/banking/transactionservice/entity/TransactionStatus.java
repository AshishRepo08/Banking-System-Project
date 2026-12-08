package com.banking.transactionservice.entity;

/**
 * Transaction Lifecycle Flow:
 *
 * PENDING -> PROCESSING -> COMPLETED (clean transaction)
 *                       -> PENDING_VERIFICATION (suspicious detected)
 *                          -> COMPLETED (verified)
 *                          -> FLAGGED (SAGA REFUND)
 *                      -> FAILED                                // FAILED means transaction failed due to some technical reason
 *                      -> FLAGGED                               //FLAGGED Transaction means : Might be :
 *                                                                                  1. OTP Expired
 *                                                                                  2. OTP entered by user didn't match the system generated OTP.
 *
 */
public enum TransactionStatus {
    PENDING,
    PROCESSING,
    PENDING_VERIFICATION,
    COMPLETED,
    FAILED,
    FLAGGED
}
