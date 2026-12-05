package br.edu.utfpr.participa.config;

import br.edu.utfpr.participa.comum.ErroDTO;
import br.edu.utfpr.participa.usuario.ParticipaUserDetails;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class FiltroAceiteTermo extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;

    public FiltroAceiteTermo(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String caminho = request.getServletPath();
        return !caminho.startsWith("/api/")
                || caminho.startsWith("/api/auth/")
                || ("GET".equals(request.getMethod()) && "/api/eu".equals(caminho))
                || ("POST".equals(request.getMethod()) && "/api/eu/aceite-termo".equals(caminho));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !autenticacao.isAuthenticated()
                || autenticacao instanceof AnonymousAuthenticationToken
                || !(autenticacao.getPrincipal() instanceof ParticipaUserDetails principal)
                || principal.getUsuario().isAceiteTermo()) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), new ErroDTO("aceite-pendente"));
    }
}
