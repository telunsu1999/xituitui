package com.xituitui.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            // 兼容旧 Mock Token
            if ("mock-token".equals(token)) {
                setContext(1L, "USER");
            } else if ("mock-tech-token".equals(token)) {
                setContext(1L, "TECHNICIAN");
            } else if ("mock-store-token".equals(token)) {
                setContext(1L, "STORE_ADMIN");
            } else {
                try {
                    Claims claims = jwtUtil.parse(token);
                    setContext(Long.valueOf(claims.getSubject()), claims.get("role", String.class));
                } catch (io.jsonwebtoken.ExpiredJwtException e) {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"Token 已过期，请重新登录\"}");
                    return;
                } catch (Exception e) {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"Token 无效\"}");
                    return;
                }
            }
        }
        // 无 Token 的请求：不设 SecurityContext，由 SecurityConfig 的 permitAll 路径处理

        chain.doFilter(request, response);
    }

    private void setContext(Long userId, String role) {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userId, null, authorities);
        auth.setDetails(role);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
