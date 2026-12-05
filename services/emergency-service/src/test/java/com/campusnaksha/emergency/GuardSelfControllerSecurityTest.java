
package com.campusnaksha.emergency;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campusnaksha.emergency.config.SecurityConfig;
import com.campusnaksha.emergency.config.SecurityErrorHandler;
import com.campusnaksha.emergency.controller.GuardSelfController;
import com.campusnaksha.emergency.exception.GlobalExceptionHandler;
import com.campusnaksha.emergency.service.GuardService;

@WebMvcTest(controllers = GuardSelfController.class)
@Import({
        SecurityConfig.class,
        SecurityErrorHandler.class,
        GlobalExceptionHandler.class
})
class GuardSelfControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GuardService guardService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void missingJwtReturns401() throws Exception {

        mockMvc.perform(get("/api/guards/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentCannotAccessGuardProfile() throws Exception {

        mockMvc.perform(get("/api/guards/me")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_STUDENT")
                )))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotUpdateGuardLocation() throws Exception {

        mockMvc.perform(put("/api/guards/me/location")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "latitude": 18.4575,
                          "longitude": 73.8371
                        }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void guardCanAccessOwnProfile() throws Exception {

        UUID userId = UUID.randomUUID();

        mockMvc.perform(get("/api/guards/me")
                .with(jwt()
                        .jwt(token -> token.subject(userId.toString()))
                        .authorities(
                                new SimpleGrantedAuthority("ROLE_GUARD")
                        )))
                .andExpect(status().isOk());

        verify(guardService).getOwnProfile(userId);
    }

    @Test
    void guardCanUpdateLocation() throws Exception {

        UUID userId = UUID.randomUUID();

        mockMvc.perform(put("/api/guards/me/location")
                .with(jwt()
                        .jwt(token -> token.subject(userId.toString()))
                        .authorities(
                                new SimpleGrantedAuthority("ROLE_GUARD")
                        ))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "latitude": 18.4575,
                          "longitude": 73.8371
                        }
                        """))
                .andExpect(status().isOk());
    }

    @Test
    void invalidLatitudeReturns400() throws Exception {

        mockMvc.perform(put("/api/guards/me/location")
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_GUARD")
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "latitude": 95.0,
                          "longitude": 73.8371
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(guardService);
    }
}
