package com.arnav.authsystem.auth;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.arnav.authsystem.service.UserDetailsServiceImpl;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private final PasswordEncoder passwordEncoder;
    private final UserDetailsServiceImpl userDetailsServiceImpl;

    public SecurityConfig(PasswordEncoder passwordEncoder, UserDetailsServiceImpl userDetailsServiceImpl) {
        this.passwordEncoder = passwordEncoder;
        this.userDetailsServiceImpl = userDetailsServiceImpl;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                // Filter-chain auth failures happen before MVC, so return the same JSON error shape here.
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(401);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"error\":\"Authentication required\"}");
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(403);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"error\":\"You are not allowed to access this resource\"}");
                        }))
                .authorizeHttpRequests(auth -> auth
                        // Public HTML, static assets and authentication endpoints.
                        .requestMatchers("/", "/index.html", "/login.html", "/signup.html",
                                "/dashboard.html", "/services.html", "/apply-provider.html", "/my-bookings.html", "/my-services.html",
                                "/availability.html", "/provider-bookings.html", "/provider-applications.html",
                                "/css/**", "/js/**", "/favicon.ico",
                                "/auth/v1/login", "/auth/v1/signup").permitAll()

                        // Admin-only operations.
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // Provider management operations. Provider approval is checked in the service layer too.
                        .requestMatchers(HttpMethod.GET, "/api/services/mine", "/api/availability/mine")
                                .hasRole("PROVIDER")
                        .requestMatchers("/api/availability/**").hasRole("PROVIDER")
                        .requestMatchers(HttpMethod.POST, "/api/services").hasRole("PROVIDER")
                        .requestMatchers(HttpMethod.PUT, "/api/services/**").hasRole("PROVIDER")
                        .requestMatchers(HttpMethod.DELETE, "/api/services/**").hasRole("PROVIDER")
                        .requestMatchers(HttpMethod.POST, "/api/services/*/slots/generate").hasRole("PROVIDER")

                        // Customer-only booking creation and provider-application submission.
                        .requestMatchers(HttpMethod.POST, "/api/bookings").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.PUT, "/api/bookings/*/cancel").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/providers/application").hasRole("CUSTOMER")

                        // All remaining API calls require a valid JWT. /api/me is included here.
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .authenticationProvider(authenticationProvider())
                .build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsServiceImpl);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
