package me.taubsie.dungeonhub.server.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenApiCustomizer securitySchemeCustomizer() {
        return openApi -> {
            if(openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }

            openApi.getComponents().addSecuritySchemes(
                    "AccessToken",
                    new SecurityScheme()
                            .type(SecurityScheme.Type.OPENIDCONNECT)
                            .openIdConnectUrl("https://auth.dungeon-hub.net/realms/dungeon-hub/.well-known/openid-configuration")
            );

            openApi.addSecurityItem(
                    new SecurityRequirement()
                            .addList("AccessToken")
            );
        };
    }

    /**
     * Adds JSON null to the enum values of nullable properties. Without this, the enum constraint
     * of a schema like {@code type: [string, null]} with {@code enum: [A, B]} rejects null even
     * though the type allows it.
     */
    @Bean
    public OpenApiCustomizer nullableEnumCustomizer() {
        return openApi -> {
            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
                return;
            }

            for (Schema<?> schema : openApi.getComponents().getSchemas().values()) {
                if (schema.getProperties() == null) {
                    continue;
                }

                for (Schema<?> property : schema.getProperties().values()) {
                    // a nullable enum must accept JSON null, otherwise the enum constraint
                    // rejects it even though the type allows it
                    if (property.getEnum() != null && property.getTypes() != null
                            && property.getTypes().contains("null") && !property.getEnum().contains(null)) {
                        property.getEnum().add(null);
                    }
                }
            }
        };
    }
}
