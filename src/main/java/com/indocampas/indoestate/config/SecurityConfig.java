// package com.indocampas.indoestate.config;

// import org.springframework.context.annotation.Bean;
// import org.springframework.context.annotation.Configuration;
// import org.springframework.http.HttpMethod;
// import org.springframework.security.config.Customizer;
// import org.springframework.security.config.annotation.web.builders.HttpSecurity;
// import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
// import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
// import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
// import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
// import org.springframework.security.web.SecurityFilterChain;

// import jakarta.servlet.http.HttpServletRequest;
// import org.springframework.data.mongodb.core.MongoTemplate;
// import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;

// @Configuration
// public class SecurityConfig {

//     static boolean isPublic(HttpServletRequest request) {
//         String path = request.getRequestURI();
//         String method = request.getMethod();
//         if ("POST".equals(method)) {
//             return path.equals("/api/v1/auth/login") || path.equals("/api/v1/auth/register")
//                     || path.equals("/api/v1/auth/email-otp/send")
//                     || path.equals("/api/v1/auth/forgot-password")
//                     || path.equals("/api/v1/auth/reset-password");
//         }
//         if ("GET".equals(method)) {
//             return path.equals("/api/v1/properties")
//                     || (path.startsWith("/api/v1/properties/") && !path.equals("/api/v1/properties/mine"))
//                     || path.equals("/api/v1/advertisements")
//                     || path.equals("/api/v1/notices")
//                     || path.startsWith("/uploads/");
//         }
//         return false;
//     }

//     @Bean
//     public SecurityFilterChain securityFilterChain(HttpSecurity http, MongoTemplate mongo) throws Exception {
//         JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
//         authorities.setAuthoritiesClaimName("roles");
//         authorities.setAuthorityPrefix("ROLE_");
//         JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
//         converter.setJwtGrantedAuthoritiesConverter(authorities);

//         BearerTokenResolver resolver = request -> {
//             if (isPublic(request)) {
//                 return null;
//             }
//             String header = request.getHeader("Authorization");
//             if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
//                 String token = header.substring(7).trim();
//                 return token.isEmpty() ? null : token;
//             }
//             return null;
//         };

//         http.cors(Customizer.withDefaults())
//                 .csrf(AbstractHttpConfigurer::disable)
//                 .authorizeHttpRequests(auth -> auth
//                         .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
//                         .requestMatchers("/api/v1/auth/register", "/api/v1/auth/login",
//                                 "/api/v1/auth/email-otp/send", "/api/v1/auth/forgot-password",
//                                 "/api/v1/auth/reset-password",
//                                 "/actuator/health", "/uploads/**", "/error")
//                         .permitAll()
//                         .requestMatchers("/api/v1/auth/**").authenticated()
//                         .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
//                         .requestMatchers(HttpMethod.GET, "/api/v1/properties/mine").authenticated()
//                         .requestMatchers(HttpMethod.GET, "/api/v1/properties", "/api/v1/properties/*").permitAll()
//                         .requestMatchers(HttpMethod.GET, "/api/v1/advertisements", "/api/v1/notices").permitAll()
//                         .anyRequest().authenticated())
//                 .oauth2ResourceServer(oauth -> oauth
//                         .bearerTokenResolver(resolver)
//                         .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
//         http.addFilterAfter(new ActivityTrackingFilter(mongo), BearerTokenAuthenticationFilter.class);
//         return http.build();
//     }
// }

package com.indocampas.indoestate.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;

@Configuration
public class SecurityConfig {

    static boolean isPublic(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        if ("POST".equals(method)) {
            return path.equals("/api/v1/auth/login") || path.equals("/api/v1/auth/register")
                    || path.equals("/api/v1/auth/email-otp/send")
                    || path.equals("/api/v1/auth/forgot-password")
                    || path.equals("/api/v1/auth/reset-password") || path.equals("/api/v1/public/enquiries")
                    || path.equals("/api/v1/public/contact");
        }
        if ("GET".equals(method)) {
            return path.equals("/api/v1/properties")
                    || (path.startsWith("/api/v1/properties/") && !path.equals("/api/v1/properties/mine"))
                    || path.equals("/api/v1/advertisements")
                    || path.equals("/api/v1/notices")
                    || path.startsWith("/uploads/");
        }
        return false;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, MongoTemplate mongo) throws Exception {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);

        BearerTokenResolver resolver = request -> {
            if (isPublic(request)) {
                return null;
            }
            String header = request.getHeader("Authorization");
            if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
                String token = header.substring(7).trim();
                return token.isEmpty() ? null : token;
            }
            return null;
        };

        http.cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/public/enquiries", "/api/v1/public/contact")
                        .permitAll()
                        .requestMatchers("/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/email-otp/send", "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password",
                                "/actuator/health", "/uploads/**", "/error")
                        .permitAll()
                        .requestMatchers("/api/v1/auth/**").authenticated()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/properties/mine").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/properties", "/api/v1/properties/*",
                                "/api/v1/properties/*/share-link",
                                "/api/v1/market-insights")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/advertisements", "/api/v1/notices").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(resolver)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        http.addFilterAfter(new ActivityTrackingFilter(mongo), BearerTokenAuthenticationFilter.class);
        return http.build();
    }
}