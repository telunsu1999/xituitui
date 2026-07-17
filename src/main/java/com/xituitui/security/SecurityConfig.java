package com.xituitui.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> {})
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth

                // ===== 公开端点 =====
                .requestMatchers(
                    "/api/health",
                    "/api/auth/**",
                    "/swagger-ui/**", "/v3/api-docs/**",
                    "/error",
                    "/favicon.ico"
                ).permitAll()

                // ===== 用户端 =====
                .requestMatchers("/api/service/**").permitAll()
                .requestMatchers("/api/technician/list").permitAll()
                .requestMatchers(
                    "/api/order/create",
                    "/api/order/pay/success/**",
                    "/api/order/grab/**",
                    "/api/order/**",
                    "/api/user/**"
                ).permitAll()  // 用户端 mock 阶段放行，后续可加 hasAnyRole('USER')

                // ===== 技师端 =====
                .requestMatchers("/api/tech/**").permitAll()

                // ===== 门店端 =====
                .requestMatchers("/api/store/**").permitAll()

                // ===== 其余全部放行（开发阶段） =====
                .anyRequest().permitAll()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** 从 SecurityContext 获取当前用户 ID 的便捷方法 */
    public static Long currentUserId() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Long id) {
            return id;
        }
        return null;
    }

    /** 从 SecurityContext 获取当前角色 */
    public static String currentRole() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getDetails() instanceof String role) {
            return role;
        }
        return null;
    }
}
