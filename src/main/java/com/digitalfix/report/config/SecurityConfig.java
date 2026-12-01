
package com.digitalfix.report.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.core.convert.converter.Converter;

import java.util.List;
import java.util.ArrayList;

@Configuration
@Profile("!local")
public class SecurityConfig {

    // CONFIGURACION PRINCIPAL DE SEGURIDAD
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            // API REST sin sesiones
            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            // Desactivar CSRF para esta API REST
            .csrf(csrf -> csrf.disable())

            // AUTORIZACION DE ENDPOINTS
            .authorizeHttpRequests(auth -> auth

                // Monitoreo publico
                .requestMatchers("/actuator/health")
                .permitAll()

                // Reportes operacionales
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/report/**"
                )
                .hasAnyRole(
                    "ADMIN",
                    "SUPERVISOR",
                    "OPERADOR",
                    "AUDITOR"
                )

                // Bloquear las demas solicitudes
                .anyRequest()
                .denyAll()
            )

            // VALIDACION JWT
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(
                        jwtAuthenticationConverter()
                    )
                )
            );

        return http.build();
    }

    // CONVERTIR LOS ROLES DEL TOKEN
    @Bean
    public Converter<Jwt, AbstractAuthenticationToken>
            jwtAuthenticationConverter() {

        return jwt -> {

            List<SimpleGrantedAuthority> authorities =
                    new ArrayList<>();

            List<String> roles = jwt.getClaimAsStringList("roles");

            if (roles != null) {

                for (String role : roles) {

                    authorities.add(
                        new SimpleGrantedAuthority(
                            "ROLE_" + role.toUpperCase()
                        )
                    );
                }
            }

            return new JwtAuthenticationToken(
                    jwt,
                    authorities
            );
        };
    }
}
