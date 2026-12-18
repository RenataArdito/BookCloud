package cloud9.bookcloud.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "BookCloud API",
        version = "1.0",
        description = "Manage a personal reading shelf: catalogue books, track reading status and read shelf statistics. "
                + "Errors follow RFC 9457 (application/problem+json)."))
public class OpenApiConfig {
}
