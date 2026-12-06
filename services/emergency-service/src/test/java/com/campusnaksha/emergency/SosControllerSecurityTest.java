
package com.campusnaksha.emergency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campusnaksha.emergency.config.SecurityConfig;
import com.campusnaksha.emergency.config.SecurityErrorHandler;
import com.campusnaksha.emergency.controller.SosController;
import com.campusnaksha.emergency.dto.CreateSosRequest;
import com.campusnaksha.emergency.dto.SosResponse;
import com.campusnaksha.emergency.entity.SosStatus;
import com.campusnaksha.emergency.exception.GlobalExceptionHandler;
import com.campusnaksha.emergency.service.SosService;

@WebMvcTest(controllers = SosController.class)
@Import({
        SecurityConfig.class,
        SecurityErrorHandler.class,
        GlobalExceptionHandler.class
})
class SosControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SosService sosService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String VALID_BODY = """
            {
              "message": "Emergency near the library",
              "latitude": 18.4575,
              "longitude": 73.8371
            }
            """;

    @Test
    void missingJwtReturns401() throws Exception {

        mockMvc.perform(post("/api/sos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void guardCannotCreateSos() throws Exception {

        mockMvc.perform(post("/api/sos")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_GUARD")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotCreateStudentSos() throws Exception {

        mockMvc.perform(post("/api/sos")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCanCreateSos() throws Exception {

        UUID studentId = UUID.randomUUID();

        SosResponse response = new SosResponse(
                UUID.randomUUID(),
                studentId,
                "Emergency near the library",
                new BigDecimal("18.457500"),
                new BigDecimal("73.837100"),
                SosStatus.CREATED,
                Instant.now(),
                Instant.now()
        );

        when(sosService.createSos(
                eq(studentId),
                any(CreateSosRequest.class)
        )).thenReturn(response);

        mockMvc.perform(post("/api/sos")
                .with(jwt()
                        .jwt(token -> token.subject(
                                studentId.toString()
                        ))
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "ROLE_STUDENT"
                                )
                        ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.status").value("CREATED")
                );

        verify(sosService).createSos(
                eq(studentId),
                any(CreateSosRequest.class)
        );
    }

    @Test
    void invalidLatitudeReturns400() throws Exception {

        mockMvc.perform(post("/api/sos")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_STUDENT")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "message": "Need help",
                          "latitude": 95.0,
                          "longitude": 73.8371
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankMessageReturns400() throws Exception {

        mockMvc.perform(post("/api/sos")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_STUDENT")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "message": "  ",
                          "latitude": 18.4575,
                          "longitude": 73.8371
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentCanReadOwnHistory() throws Exception {

        UUID studentId = UUID.randomUUID();

        when(sosService.getMySosRequests(studentId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/sos/mine")
                .with(jwt()
                        .jwt(token -> token.subject(
                                studentId.toString()
                        ))
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "ROLE_STUDENT"
                                )
                        )))
                .andExpect(status().isOk());

        verify(sosService).getMySosRequests(studentId);
    }

    @Test
    void guardCannotReadStudentSosHistory() throws Exception {

        mockMvc.perform(get("/api/sos/mine")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_GUARD")
                )))
                .andExpect(status().isForbidden());
    }
}
