package com.skillconnect.enrollment.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/enrollments", "/api/enrollments/*/cancel").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/enrollments", "/api/enrollments/stats").hasRole("ADMIN")
                        .requestMatchers("/api/payments/**").hasRole("STUDENT")
                        // analytics and payouts
                        .requestMatchers("/api/analytics/admin", "/api/admin/payouts/**").hasRole("ADMIN")
                        .requestMatchers("/api/analytics/instructor/**").hasAnyRole("INSTRUCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/payouts/my").hasRole("INSTRUCTOR")
                        // chat: only students and instructors, the service checks who belongs to which conversation
                        .requestMatchers("/api/chat/**").hasAnyRole("STUDENT", "INSTRUCTOR")
                        // assignments
                        .requestMatchers(HttpMethod.POST, "/api/assignments").hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/assignments/submissions/*/grade").hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.POST, "/api/assignments/*/submit").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/assignments/my").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/assignments/*/submissions").hasAnyRole("INSTRUCTOR", "ADMIN")
                        .anyRequest().authenticated())     // includes GET /api/enrollments/my
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000"));
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}