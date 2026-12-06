
package com.campusnaksha.emergency;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campusnaksha.emergency.config.SecurityConfig;
import com.campusnaksha.emergency.config.SecurityErrorHandler;
import com.campusnaksha.emergency.controller.GuardController;
import com.campusnaksha.emergency.dto.CreateGuardRequest;
import com.campusnaksha.emergency.dto.GuardResponse;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.exception.GlobalExceptionHandler;
import com.campusnaksha.emergency.service.GuardService;

@WebMvcTest(controllers = GuardController.class)
@Import({
        SecurityConfig.class,
        SecurityErrorHandler.class,
        GlobalExceptionHandler.class
})
class GuardControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GuardService guardService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void noTokenReturns401() throws Exception {

        mockMvc.perform(get("/api/guards"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentCannotListGuards() throws Exception {

        mockMvc.perform(get("/api/guards")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_STUDENT")
                )))
                .andExpect(status().isForbidden());
    }

    @Test
    void guardCannotListAllGuards() throws Exception {

        mockMvc.perform(get("/api/guards")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_GUARD")
                )))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanListGuards() throws Exception {

        when(guardService.getAllGuards())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/guards")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                )))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void studentCannotCreateGuard() throws Exception {

        String body = """
                {
                  "userId": "%s",
                  "employeeNumber": "GUARD-001"
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/guards")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_STUDENT")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateGuard() throws Exception {

        UUID userId = UUID.randomUUID();

        GuardResponse response = new GuardResponse(
                UUID.randomUUID(),
                userId,
                "GUARD-001",
                GuardStatus.OFFLINE,
                null,
                null,
                null,
                null,
                null,
                0L
        );

       when(guardService.createGuard(
        any(CreateGuardRequest.class),
        anyString()
)).thenReturn(response);

        String body = """
                {
                  "userId": "%s",
                  "employeeNumber": "GUARD-001"
                }
                """.formatted(userId);

        mockMvc.perform(post("/api/guards")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());
    }
}
