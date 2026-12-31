package com.ltm.Infravault.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("roles");

        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return authenticationConverter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtConverter
    ) throws Exception {

        AuthenticationEntryPoint unauthorizedHandler =
                (request, response, exception) -> {

                    new BearerTokenAuthenticationEntryPoint()
                            .commence(request, response, exception);

                    response.setContentType("application/json");

                    response.getWriter().write("""
                            {
                              "success": false,
                              "status": 401,
                              "error": "Unauthorized",
                              "message": "Valid authentication is required"
                            }
                            """);
                };

        AccessDeniedHandler forbiddenHandler =
                (request, response, exception) -> {

                    new BearerTokenAccessDeniedHandler()
                            .handle(request, response, exception);

                    response.setContentType("application/json");

                    response.getWriter().write("""
                            {
                              "success": false,
                              "status": 403,
                              "error": "Forbidden",
                              "message": "You do not have permission to access this resource"
                            }
                            """);
                };

        http

                .csrf(AbstractHttpConfigurer::disable)

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .logout(AbstractHttpConfigurer::disable)

                .requestCache(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // Public health endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/health",
                                "/actuator/health"
                        ).permitAll()

                        // Public authentication endpoints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/auth/register",
                                "/auth/login"
                        ).permitAll()

                        // Authenticated user endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/auth/me"
                        ).hasAnyRole("USER", "ADMIN")

                        // Admin-only endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/auth/admin-check"
                        ).hasRole("ADMIN")

                        // Deny all other endpoints
                        .anyRequest().denyAll()
                )

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                unauthorizedHandler
                        )

                        .accessDeniedHandler(
                                forbiddenHandler
                        )
                )

                .oauth2ResourceServer(oauth2 -> oauth2

                        .authenticationEntryPoint(
                                unauthorizedHandler
                        )

                        .accessDeniedHandler(
                                forbiddenHandler
                        )

                        .jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtConverter
                                )
                        )
                );

        return http.build();
    }
}