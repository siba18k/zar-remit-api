package za.co.siba18k.zarremit.common;

import java.util.Map;
import java.util.TreeMap;

import jakarta.validation.ConstraintViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import za.co.siba18k.zarremit.fx.UnsupportedCurrencyException;
import za.co.siba18k.zarremit.transfer.IdempotencyConflictException;
import za.co.siba18k.zarremit.transfer.TransferNotFoundException;
import za.co.siba18k.zarremit.wallet.DuplicateWalletException;
import za.co.siba18k.zarremit.wallet.InsufficientFundsException;
import za.co.siba18k.zarremit.wallet.WalletNotFoundException;
import za.co.siba18k.zarremit.webhook.InvalidWebhookSignatureException;

/**
 * Converts domain and validation exceptions into consistent RFC 9457 Problem Details JSON.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidWebhookSignatureException.class)
    public ProblemDetail invalidWebhookSignature(InvalidWebhookSignatureException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Invalid webhook signature", ex.getMessage());
    }

    @ExceptionHandler(WalletNotFoundException.class)
    public ProblemDetail walletNotFound(WalletNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Wallet not found", ex.getMessage());
    }

    @ExceptionHandler(TransferNotFoundException.class)
    public ProblemDetail transferNotFound(TransferNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Transfer not found", ex.getMessage());
    }

    @ExceptionHandler(DuplicateWalletException.class)
    public ProblemDetail duplicateWallet(DuplicateWalletException ex) {
        return problem(HttpStatus.CONFLICT, "Duplicate wallet", ex.getMessage());
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ProblemDetail idempotencyConflict(IdempotencyConflictException ex) {
        return problem(HttpStatus.CONFLICT, "Idempotency conflict", ex.getMessage());
    }

    @ExceptionHandler(InsufficientFundsException.class)
    public ProblemDetail insufficientFunds(InsufficientFundsException ex) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Insufficient funds", ex.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, UnsupportedCurrencyException.class})
    public ProblemDetail badArgument(RuntimeException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", ex.getMessage());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail missingHeader(MissingRequestHeaderException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Missing required header",
                "Required header '%s' is missing".formatted(ex.getHeaderName()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail typeMismatch(MethodArgumentTypeMismatchException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request",
                "'%s' is not a valid value for %s".formatted(ex.getValue(), ex.getName()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail constraintViolation(ConstraintViolationException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Validation failed", ex.getMessage());
    }

    /** Bean Validation failures (@NotBlank, @Pattern, ...) return every field error at once. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new TreeMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Validation failed",
                "One or more fields are invalid");
        pd.setProperty("errors", errors);
        return pd;
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        return pd;
    }
}
