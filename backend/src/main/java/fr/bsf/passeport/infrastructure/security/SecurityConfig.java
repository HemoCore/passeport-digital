package fr.bsf.passeport.infrastructure.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.DispatcherType;

/** Every API route requires a token of bsf-auth and a role that gives access to the Passeport. */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        AuthenticationEntryPoint unauthenticated = unauthenticated(exceptionResolver);
        AccessDeniedHandler accessDenied = accessDenied(exceptionResolver);

        return http
                // No cookie and no server session: the token is sent in the Authorization header,
                // so there is nothing for a CSRF attack to reuse
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/status", "/api/v1/auth/config").permitAll()
                        // Also for users without access, so that the front-end can tell them
                        .requestMatchers(HttpMethod.GET, "/api/v1/me").authenticated()
                        // Closed by address, so that a route without @PreAuthorize never opens to the other space
                        .requestMatchers("/api/v1/apprentice/**").hasAuthority(CurrentUserAuthentication.APPRENTICE_SPACE)
                        .requestMatchers("/api/v1/validator/**").hasAuthority(CurrentUserAuthentication.VALIDATOR_SPACE)
                        .anyRequest().hasAnyAuthority(CurrentUserAuthentication.APPRENTICE_SPACE,
                                CurrentUserAuthentication.VALIDATOR_SPACE))
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(new CurrentUserConverter()))
                        .authenticationEntryPoint(unauthenticated)
                        .accessDeniedHandler(accessDenied))
                .exceptionHandling(Customizer.withDefaults())
                .build();
    }

    /** 401 and 403: header of the Bearer standard, then body in the common error format. */
    private static AuthenticationEntryPoint unauthenticated(HandlerExceptionResolver exceptionResolver) {
        BearerTokenAuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();
        return (request, response, ex) -> {
            bearer.commence(request, response, ex);
            exceptionResolver.resolveException(request, response, null, ex);
        };
    }

    private static AccessDeniedHandler accessDenied(HandlerExceptionResolver exceptionResolver) {
        BearerTokenAccessDeniedHandler bearer = new BearerTokenAccessDeniedHandler();
        return (request, response, ex) -> {
            bearer.handle(request, response, ex);
            exceptionResolver.resolveException(request, response, null, ex);
        };
    }
}
