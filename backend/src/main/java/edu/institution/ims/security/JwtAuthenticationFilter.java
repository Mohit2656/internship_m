package edu.institution.ims.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Arrays;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwt; private final CustomUserDetailsService users; private final String cookieName;
    public JwtAuthenticationFilter(JwtService jwt, CustomUserDetailsService users, @Value("${app.jwt.cookie-name:ims_auth}") String cookieName) {
        this.jwt = jwt; this.users = users; this.cookieName = cookieName;
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String token = request.getCookies() == null ? null : Arrays.stream(request.getCookies()).filter(c -> cookieName.equals(c.getName())).map(Cookie::getValue).findFirst().orElse(null);
        if (token == null) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7).trim();
            }
        }
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                JwtService.ParsedToken parsed = jwt.parseToken(token);
                var principal = users.loadById(parsed.userId());
                if (principal.isEnabled() && parsed.tokenVersion() == principal.tokenVersion()) {
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
                }
            } catch (UsernameNotFoundException | IllegalArgumentException | io.jsonwebtoken.JwtException ignored) { }
        }
        chain.doFilter(request, response);
    }
}

