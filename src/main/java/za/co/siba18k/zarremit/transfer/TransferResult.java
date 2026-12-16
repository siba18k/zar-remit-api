package za.co.siba18k.zarremit.transfer;

/** Wraps a Transfer with a flag indicating whether it was freshly executed or replayed from idempotency cache. */
public record TransferResult(Transfer transfer, boolean replayed) {
}
