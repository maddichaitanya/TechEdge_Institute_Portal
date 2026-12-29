package com.techedge.portal.config;

import com.techedge.portal.repository.UserRepository;
import com.techedge.portal.security.JwtAuthFilter;
import com.techedge.portal.security.JwtTokenProvider;
import com.techedge.portal.security.RestAuthHandlers;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtTokenProvider tokenProvider,
                                    UserRepository userRepository,
                                    RestAuthHandlers handlers) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .exceptionHandling(e -> e.authenticationEntryPoint(handlers).accessDeniedHandler(handlers))
                .authorizeHttpRequests(auth -> auth
                        // ORDER MATTERS: the first matching rule wins

                        // ---- 1. auth (public) ----
                        .requestMatchers("/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/refresh").permitAll()

                        // ---- 2. admin-only reads, BEFORE the public GET rules ----
                        .requestMatchers("/api/v1/courses/all", "/api/v1/offers/all",
                                "/api/v1/feedback/pending").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/exams/all", "/api/v1/exams/*/questions",
                                "/api/v1/exams/*/attempts").hasRole("ADMIN")

                        // ---- 3. public reads ----
                        .requestMatchers(HttpMethod.GET, "/api/v1/courses/**", "/api/v1/batches/**",
                                "/api/v1/offers", "/api/v1/placements/**",
                                "/api/v1/companies", "/api/v1/feedback").permitAll()

                        // ---- 4. catalogue writes: everything else is admin only ----
                        .requestMatchers("/api/v1/courses/**", "/api/v1/batches/**",
                                "/api/v1/offers/**").hasRole("ADMIN")

                        // ---- 5. enrollments ----
                        .requestMatchers(HttpMethod.POST, "/api/v1/enrollments").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/enrollments/my").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/enrollments/*").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/enrollments").hasRole("ADMIN")
                        .requestMatchers("/api/v1/enrollments/*/approve", "/api/v1/enrollments/*/reject",
                                "/api/v1/enrollments/*/status", "/api/v1/enrollments/*/payment").hasRole("ADMIN")
                        // GET /enrollments/{id} stays authenticated: the service allows only the owner or an admin

                        // ---- 6. placements, companies, feedback ----
                        .requestMatchers(HttpMethod.POST, "/api/v1/placements", "/api/v1/companies").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/placements/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/placements/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/feedback").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/feedback/*/approve").hasRole("ADMIN")
                        // DELETE /feedback/{id} stays authenticated: the service allows the owner or an admin

                        // ---- 7. exams: admin rules FIRST, then the student rules ----
                        .requestMatchers(HttpMethod.POST, "/api/v1/exams", "/api/v1/exams/*/questions").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/exams/*", "/api/v1/exams/*/questions/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/exams/*/questions/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/exams/*/active").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/exams", "/api/v1/exams/*").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/exams/*/attempts").hasRole("STUDENT")

                        // ---- 8. attempts ----
                        .requestMatchers(HttpMethod.GET, "/api/v1/attempts/my").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/attempts/*").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/attempts/*/answers").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/attempts/*/submit").hasRole("STUDENT")
                        // GET /attempts/{id}/result stays authenticated: the service allows the owner or an admin

                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthFilter(tokenProvider, userRepository),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of("http://127.0.0.1:5500", "http://localhost:5500"));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", c);
        return source;
    }
}