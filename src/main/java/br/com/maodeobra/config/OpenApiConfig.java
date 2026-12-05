package br.com.maodeobra.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Documentação interativa da API (Swagger UI em /swagger-ui.html).
 * <p>
 * Todos os endpoints exigem o token JWT, exceto os marcados com {@code @SecurityRequirements}
 * vazio (cadastro, login e refresh). No Swagger, o token é informado no botão "Authorize".
 * Pode ser desligada com a variável SWAGGER_HABILITADO=false.
 */
@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
        info = @Info(
                title = "Mão de Obra — API",
                version = "v1",
                description = """
                        Cotação de empresas de construção e reforma.

                        **Como usar:** cadastre-se em *POST /api/auth/cadastro* (ou use o admin inicial), \
                        faça login em *POST /api/auth/login*, copie o `accessToken` e cole no botão **Authorize**. \
                        O token vale 15 minutos."""),
        security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_TOKEN))
@SecurityScheme(
        name = OpenApiConfig.ESQUEMA_TOKEN,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Cole aqui o accessToken devolvido por POST /api/auth/login")
public class OpenApiConfig {

    public static final String ESQUEMA_TOKEN = "token";
}
