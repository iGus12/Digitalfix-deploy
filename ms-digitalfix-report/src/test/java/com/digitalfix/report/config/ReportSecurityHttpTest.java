
package com.digitalfix.report.config;

import com.digitalfix.report.controller.ReportController;
import com.digitalfix.report.dto.KpiResponse;
import com.digitalfix.report.service.ReportService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
    "spring.security.oauth2.resourceserver.jwt.issuer-uri=",
    "spring.security.oauth2.resourceserver.jwt.audiences="
})
class ReportSecurityHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void debeRechazarSolicitudSinToken() throws Exception {

        mockMvc.perform(
                get("/api/report/kpis")
        ).andExpect(
                status().isUnauthorized()
        );
    }

    @Test
    void debeRechazarRolCliente() throws Exception {

        mockMvc.perform(
                get("/api/report/kpis")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_CLIENTE")
                        ))
        ).andExpect(
                status().isForbidden()
        );
    }

    @Test
    void debePermitirRolAdmin() throws Exception {

        configurarRespuestaKpis();

        mockMvc.perform(
                get("/api/report/kpis")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN")
                        ))
                        .accept(MediaType.APPLICATION_JSON)
        ).andExpect(
                status().isOk()
        );
    }

    @Test
    void debePermitirRolSupervisor() throws Exception {

        configurarRespuestaKpis();

        mockMvc.perform(
                get("/api/report/kpis")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_SUPERVISOR")
                        ))
                        .accept(MediaType.APPLICATION_JSON)
        ).andExpect(
                status().isOk()
        );
    }

    private void configurarRespuestaKpis() {

        KpiResponse respuesta = new KpiResponse(
                "last24h",
                0L,
                0L,
                0L,
                0L,
                0L,
                0L,
                0L,
                null
        );

        when(reportService.obtenerKpis(anyString()))
                .thenReturn(respuesta);
    }
}
