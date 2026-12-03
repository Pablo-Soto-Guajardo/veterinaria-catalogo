package cl.duoc.catalogo.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
  info = @Info(
    title = "Veterinaria San Marcos - Catálogo API",
    version = "2.0",
    description = "Microservicio de catálogo: categorías, productos e inventario. "
      + "La escritura requiere el JWT de un ADMIN emitido por Auth"),
  security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
  name = "bearerAuth",
  type = SecuritySchemeType.HTTP,
  scheme = "bearer",
  bearerFormat = "JWT"
)
@SecurityScheme(
  name = "servicioApiKey",
  type = SecuritySchemeType.APIKEY,
  in = SecuritySchemeIn.HEADER,
  paramName = "X-Api-Key"
)
public class OpenApiConfig {}
