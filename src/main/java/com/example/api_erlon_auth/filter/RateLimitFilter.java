package com.example.api_erlon_auth.filter;

import com.example.api_erlon_auth.service.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;

    public RateLimitFilter(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String clientIp = request.getRemoteAddr();
        String key = "global:" + clientIp;

        if (!rateLimitService.isAllowed(key)) {
            response.setStatus(429);
            response.getWriter().write("Muitas requisições. Tente novamente mais tarde.");
            return;
        }

        // continua para o controller
        filterChain.doFilter(request, response);
    }
}
