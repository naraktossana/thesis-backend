package com.thesis.backend.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.thesis.backend.common.api.ApiResponse;
import com.thesis.backend.common.exception.GlobalExceptionHandler;
import com.thesis.backend.common.web.RequestIdFilter;
import com.thesis.backend.config.CorsProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Verifies the security wiring and the error envelope without a database. */
@WebMvcTest(controllers = SecurityWebTest.ProbeController.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityErrorHandlers.class, TokenService.class,
        GlobalExceptionHandler.class, RequestIdFilter.class, SecurityWebTest.Props.class,
        SecurityWebTest.ProbeController.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-0123456789abcdef0123456789",
        "app.jwt.issuer=thesis-backend",
        "app.jwt.access-token-ttl=PT15M",
        "app.cors.allowed-origins=http://localhost:5173"
})
class SecurityWebTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    TokenService tokenService;

    @Test
    void missingTokenReturns401Envelope() throws Exception {
        mvc.perform(get("/api/v1/probe"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(RequestIdFilter.HEADER))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.error.requestId").exists());
    }

    @Test
    void invalidTokenReturns401() throws Exception {
        mvc.perform(get("/api/v1/probe").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void validTokenReachesEndpoint() throws Exception {
        String token = tokenService.issueAccessToken("user-1", List.of("USER")).accessToken();

        mvc.perform(get("/api/v1/probe").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("user-1"));
    }

    @Test
    void missingRoleReturns403Envelope() throws Exception {
        String token = tokenService.issueAccessToken("user-1", List.of("USER")).accessToken();

        mvc.perform(get("/api/v1/probe/admin").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void adminRoleIsMappedFromRolesClaim() throws Exception {
        String token = tokenService.issueAccessToken("admin-1", List.of("ADMIN")).accessToken();

        mvc.perform(get("/api/v1/probe/admin").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void incomingRequestIdIsEchoed() throws Exception {
        mvc.perform(get("/api/v1/probe").header(RequestIdFilter.HEADER, "abc-123"))
                .andExpect(header().string(RequestIdFilter.HEADER, "abc-123"))
                .andExpect(jsonPath("$.error.requestId").value("abc-123"));
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class Props {
    }

    @RestController
    static class ProbeController {

        @GetMapping("/api/v1/probe")
        ApiResponse<String> probe(org.springframework.security.core.Authentication auth) {
            return ApiResponse.ok(auth.getName());
        }

        @PreAuthorize("hasRole('ADMIN')")
        @GetMapping("/api/v1/probe/admin")
        ApiResponse<String> admin() {
            return ApiResponse.ok("ok");
        }
    }
}
