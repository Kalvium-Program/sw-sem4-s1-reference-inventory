package app.security;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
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
    SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwtFilter, ProblemAuthHandlers handlers,
                                    @Value("${app.frame-ancestors}") String frameAncestors) throws Exception {
        http
            // Stateless token API: no cookie session, so CSRF protection is not needed.
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            // The demo screen is embedded in lessons. It holds only shared demo data, so any site may frame it.
            // Set FRAME_ANCESTORS to limit this, for example "'self' https://*.kalvium.community".
            .headers(h -> h
                .frameOptions(f -> f.disable())
                .contentSecurityPolicy(c -> c.policyDirectives("frame-ancestors " + frameAncestors)))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(handlers).accessDeniedHandler(handlers))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                .requestMatchers("/api/auth/me").authenticated()
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/", "/index.html", "/favicon.svg", "/assets/**", "/app.js", "/styles.css").permitAll()

                // Suppliers: everyone logged in can read; ADMIN and MANAGER can change
                .requestMatchers(HttpMethod.GET, "/api/suppliers/**").authenticated()
                .requestMatchers("/api/suppliers/**").hasAnyRole("ADMIN", "MANAGER")

                // Products: everyone logged in can read; ADMIN and MANAGER change products and adjust stock
                .requestMatchers(HttpMethod.GET, "/api/products/**", "/api/stock-movements/**", "/api/reports/**", "/api/dashboard").authenticated()
                .requestMatchers("/api/products/**").hasAnyRole("ADMIN", "MANAGER")

                // Purchase requests: STAFF raise; MANAGER decides and receives; ADMIN can do all
                .requestMatchers(HttpMethod.POST, "/api/purchase-requests").hasAnyRole("STAFF", "MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/purchase-requests/*/cancel").hasAnyRole("STAFF", "MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/purchase-requests/*/approve", "/api/purchase-requests/*/reject",
                        "/api/purchase-requests/*/receive").hasAnyRole("MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/purchase-requests/**").authenticated()

                // Users: ADMIN only
                .requestMatchers("/api/users/**", "/api/admin/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String origins) {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/api/**", c);
        // Lets the lesson page check whether the free host has woken up. Read-only and public.
        CorsConfiguration health = new CorsConfiguration();
        health.setAllowedOrigins(List.of("*"));
        health.setAllowedMethods(List.of("GET"));
        src.registerCorsConfiguration("/actuator/health", health);
        return src;
    }
}
