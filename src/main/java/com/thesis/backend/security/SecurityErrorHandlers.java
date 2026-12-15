package com.thesis.backend.security;

import java.io.IOException;

import com.thesis.backend.common.api.ApiError;
import com.thesis.backend.common.api.ApiResponse;
import com.thesis.backend.common.exception.ErrorCode;
import com.thesis.backend.common.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;


@Component
public class SecurityErrorHandlers {

    private final JsonMapper jsonMapper;

    public SecurityErrorHandlers(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, ex) -> write(response, ErrorCode.UNAUTHORIZED);
    }

    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, ex) -> write(response, ErrorCode.FORBIDDEN);
    }

    private void write(HttpServletResponse response, ErrorCode code) throws IOException {
        response.setStatus(code.status().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        if (code == ErrorCode.UNAUTHORIZED) {
            response.setHeader("WWW-Authenticate", "Bearer");
        }
        ApiError error = new ApiError(code.name(), code.defaultMessage(), null, RequestIdFilter.current());
        jsonMapper.writeValue(response.getOutputStream(), ApiResponse.fail(error));
    }
}
