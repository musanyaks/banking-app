package com.banking.security;

import com.banking.entity.AuditLog;
import com.banking.repository.AuditLogRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

/** Records every change request and blocks a repeated Idempotency-Key. Runs after Spring Security. */
@Component
@RequiredArgsConstructor
public class AuditFilter extends OncePerRequestFilter {
    private final AuditLogRepository logs;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest r) {
        return !r.getRequestURI().startsWith("/api/") || r.getMethod().equals("GET") || r.getMethod().equals("OPTIONS");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        AuditLog log = new AuditLog();
        log.setActor(auth == null ? "anonymous" : auth.getName());
        log.setAction(req.getMethod() + " " + req.getRequestURI());
        String key = req.getHeader("Idempotency-Key");
        boolean money = req.getRequestURI().startsWith("/api/transactions/");
        if (money && key != null && key.length() <= 100) log.setRequestKey(log.getActor() + "|" + key);
        try {
            log = logs.saveAndFlush(log);
        } catch (DataIntegrityViolationException e) {
            res.setStatus(409);
            res.setContentType("application/json");
            res.getWriter().write("{\"success\":false,\"message\":\"Already processed. Check your history.\"}");
            return;
        }
        int status = 500;
        try {
            chain.doFilter(req, res);
            status = res.getStatus();
        } finally {
            log.setStatus(status);
            if (status >= 400) log.setRequestKey(null); // nothing moved, so allow a retry
            logs.save(log);
        }
    }
}
