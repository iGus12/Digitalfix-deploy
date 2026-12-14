
package com.digitalfix.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.Customizer;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${digitalfix.cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authz -> authz

                // ADMINISTRACION
                .requestMatchers("/api/bff/admin/**")
                .hasRole("Admin")

                // CLIENTES
                .requestMatchers("/api/bff/cliente/**")
                .hasRole("Cliente")

                // SUPERVISORES
                .requestMatchers("/api/bff/supervisor/**")
                .hasAnyRole("Supervisor", "Admin")

                // CATALOGO
                .requestMatchers(
                    "/api/bff/catalog/**",
                    "/api/catalog/**"
                )
                .hasAnyRole("Supervisor", "Admin")

                // AUDITORIA
                .requestMatchers(
                    "/api/bff/audit/**",
                    "/api/audit/**"
                )
                .hasAnyRole("Auditor", "Admin")

                // ORDENES DE TRABAJO
                .requestMatchers(
                    "/api/bff/workorders/**",
                    "/api/workorders/**"
                )
                .hasAnyRole("Admin", "Supervisor", "Cliente")

                // NOTIFICACIONES
                .requestMatchers("/api/bff/notificaciones/**")
                .hasAnyRole("Admin", "Supervisor", "Cliente", "Auditor")

                // REPORTERIA
                .requestMatchers(
                    "/api/bff/report/**",
                    "/api/report/**"
                )
                .hasAnyRole("Admin", "Supervisor")

                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(
                    jwtAuthenticationConverter()
                ))
            );

        return http.build();
    }

    // CONFIGURACION CORS
    @Bean
    CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        // ORIGENES PERMITIDOS MEDIANTE VARIABLE DE ENTORNO
        List<String> origins = Arrays.stream(
                allowedOrigins.split(",")
        )
        .map(String::trim)
        .filter(origin -> !origin.isEmpty())
        .toList();

        configuration.setAllowedOrigins(origins);

        configuration.setAllowedMethods(
            Arrays.asList(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
            )
        );

        configuration.setAllowedHeaders(
            Arrays.asList(
                "Authorization",
                "Content-Type"
            )
        );

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }

    // CONVERSION DE ROLES MICROSOFT ENTRA ID
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter grantedAuthoritiesConverter =
            new JwtGrantedAuthoritiesConverter();

        grantedAuthoritiesConverter.setAuthoritiesClaimName("roles");
        grantedAuthoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtAuthenticationConverter =
            new JwtAuthenticationConverter();

        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(
            grantedAuthoritiesConverter
        );

        return jwtAuthenticationConverter;
    }
}
