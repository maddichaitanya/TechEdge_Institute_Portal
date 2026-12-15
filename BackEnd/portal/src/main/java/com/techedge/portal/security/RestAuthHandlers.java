package com.techedge.portal.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class RestAuthHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    @Override   // no/invalid token -> 401
    public void commence(HttpServletRequest req, HttpServletResponse res,
                         AuthenticationException ex) throws IOException {
        write(res, 401, "Authentication required or token invalid", req.getRequestURI());
    }

    @Override   // valid token, wrong role -> 403
    public void handle(HttpServletRequest req, HttpServletResponse res,
                       AccessDeniedException ex) throws IOException {
        write(res, 403, "You do not have permission to do this", req.getRequestURI());
    }

    private void write(HttpServletResponse res, int status, String message, String path) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        String safePath = path.replace("\\", "\\\\").replace("\"", "\\\"");
        res.getWriter().write("{\"success\":false,\"message\":\"" + message
                + "\",\"timestamp\":\"" + LocalDateTime.now()
                + "\",\"path\":\"" + safePath + "\"}");
    }
}