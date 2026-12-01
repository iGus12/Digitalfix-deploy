
package com.digitalfix.report.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.core.convert.converter.Converter;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {

    private Converter<Jwt, AbstractAuthenticationToken> converter;

    @BeforeEach
    void configurar() {

        SecurityConfig securityConfig = new SecurityConfig();

        converter = securityConfig.jwtAuthenticationConverter();
    }

    @Test
    void debeReconocerRolAdmin() {

        Jwt jwt = Jwt.withTokenValue("token-prueba")
                .header("alg", "none")
                .claim("sub", "usuario-admin")
                .claim("roles", List.of("ADMIN"))
                .build();

        AbstractAuthenticationToken autenticacion =
                converter.convert(jwt);

        assertNotNull(autenticacion);

        assertTrue(
                autenticacion.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_ADMIN")
                        )
        );
    }

    @Test
    void debeReconocerRolSupervisor() {

        Jwt jwt = Jwt.withTokenValue("token-prueba")
                .header("alg", "none")
                .claim("sub", "usuario-supervisor")
                .claim("roles", List.of("SUPERVISOR"))
                .build();

        AbstractAuthenticationToken autenticacion =
                converter.convert(jwt);

        assertNotNull(autenticacion);

        assertTrue(
                autenticacion.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_SUPERVISOR")
                        )
        );
    }

    @Test
    void noDebeAsignarRolesSiElTokenNoLosContiene() {

        Jwt jwt = Jwt.withTokenValue("token-prueba")
                .header("alg", "none")
                .claim("sub", "usuario-sin-roles")
                .build();

        AbstractAuthenticationToken autenticacion =
                converter.convert(jwt);

        assertNotNull(autenticacion);

        assertTrue(
                autenticacion.getAuthorities().isEmpty()
        );
    }
}
