package za.co.siba18k.zarremit.common;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import za.co.siba18k.zarremit.wallet.DuplicateWalletException;
import za.co.siba18k.zarremit.wallet.InsufficientFundsException;
import za.co.siba18k.zarremit.wallet.WalletNotFoundException;

/**
 * One place that converts exceptions into consistent JSON errors, using the
 * RFC 9457 "Problem Details" standard that Spring supports out of the box.
 *
 * C# comparison: an exception-handling middleware or IExceptionFilter.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(WalletNotFoundException.class)
    public ProblemDetail notFound(WalletNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Wallet not found", ex.getMessage());
    }

    @ExceptionHandler(DuplicateWalletException.class)
    public ProblemDetail duplicate(DuplicateWalletException ex) {
        return problem(HttpStatus.CONFLICT, "Duplicate wallet", ex.getMessage());
    }

    @ExceptionHandler(InsufficientFundsException.class)
    public ProblemDetail insufficientFunds(InsufficientFundsException ex) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Insufficient funds", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badArgument(IllegalArgumentException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail typeMismatch(MethodArgumentTypeMismatchException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request",
                "'%s' is not a valid value for %s".formatted(ex.getValue(), ex.getName()));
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
