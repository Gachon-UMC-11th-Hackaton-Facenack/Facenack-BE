package org.example.facenack.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI: /swagger-ui.html
 * 로그인 API로 받은 accessToken을 오른쪽 위 Authorize 버튼에 넣으면 인증이 필요한 API도 호출할 수 있다.
 */
@Configuration
public class SwaggerConfig {

    private static final String JWT = "JWT";

    @Bean
    OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("Facenack API").version("v1"))
                .components(new Components().addSecuritySchemes(JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(JWT));
    }
}
