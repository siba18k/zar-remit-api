package za.co.siba18k.zarremit.fx;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public FX quote endpoints for cross-border ZAR remittances. */
@RestController
@RequestMapping("/api/v1/fx")
@Validated
public class FxController {

    private final FxQuoteService fxQuoteService;

    public FxController(FxQuoteService fxQuoteService) {
        this.fxQuoteService = fxQuoteService;
    }

    @GetMapping("/rates")
    public Map<String, BigDecimal> rates() {
        return fxQuoteService.supportedRates();
    }

    @GetMapping("/quotes")
    public FxQuote quote(
            @RequestParam @NotNull @DecimalMin("10.00") @DecimalMax("50000.00") @Digits(integer = 7, fraction = 2)
            BigDecimal amountZar,
            @RequestParam @NotBlank String to) {
        return fxQuoteService.quote(amountZar, to);
    }
}
