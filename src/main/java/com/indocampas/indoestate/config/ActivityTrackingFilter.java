package com.indocampas.indoestate.config;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import com.indocampas.indoestate.users.model.User;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class ActivityTrackingFilter extends OncePerRequestFilter {

    private static final Duration THROTTLE = Duration.ofMinutes(15);

    private final MongoTemplate mongo;
    private final Map<String, Instant> lastWrite = new ConcurrentHashMap<>();

    public ActivityTrackingFilter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof JwtAuthenticationToken jwt && auth.isAuthenticated()) {
                boolean admin = auth.getAuthorities().stream()
                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
                String email = jwt.getToken().getSubject();
                if (!admin && email != null) {
                    touch(email);
                }
            }
        } catch (Exception ignored) {
        }
        chain.doFilter(request, response);
    }

    private void touch(String email) {
        Instant now = Instant.now();
        Instant prev = lastWrite.get(email);
        if (prev != null && Duration.between(prev, now).compareTo(THROTTLE) < 0) {
            return;
        }
        lastWrite.put(email, now);
        mongo.updateFirst(
                Query.query(Criteria.where("email").is(email)),
                new Update().set("lastActiveAt", now),
                User.class);
    }
}