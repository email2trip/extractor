package xyz.email2trip.server.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI extractorOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("email2trip API")
                        .description("Documentación de los endpoints HTTP de los servicios del módulo extractor.")
                        .version("1.0"));
    }

}
