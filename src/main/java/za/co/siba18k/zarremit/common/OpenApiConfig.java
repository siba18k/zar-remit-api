package za.co.siba18k.zarremit.common;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configures interactive OpenAPI 3 / Swagger UI docs at /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI zarRemitOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ZAR-Remit API")
                        .version("1.0.0")
                        .description("Cross-border remittance, ZAR wallet, idempotent transfer, and HMAC-SHA256 signed payment webhook REST API.")
                        .contact(new Contact()
                                .name("Sibahle Tanaka Dube")
                                .url("https://github.com/siba18k")));
    }
}
