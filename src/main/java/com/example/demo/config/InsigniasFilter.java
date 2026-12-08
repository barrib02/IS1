package com.example.demo.config;

import java.io.IOException;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.demo.repository.UsuarioRepository;
import com.example.demo.service.InsigniaService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Tras cada acción que modifica datos y termina bien, comprueba si el usuario gana una insignia.
@Component
public class InsigniasFilter extends OncePerRequestFilter {

	private final InsigniaService insigniaService;
	private final UsuarioRepository usuarioRepository;

	public InsigniasFilter(InsigniaService insigniaService, UsuarioRepository usuarioRepository) {
		this.insigniaService = insigniaService;
		this.usuarioRepository = usuarioRepository;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		chain.doFilter(request, response);
		try {
			if (!debeEvaluar(request, response)) {
				return;
			}
			Authentication auth = SecurityContextHolder.getContext().getAuthentication();
			if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
				return;
			}
			usuarioRepository.findByEmail(auth.getName()).ifPresent(u -> insigniaService.evaluar(u.getId()));
		} catch (RuntimeException e) {
			System.err.println("No se han podido evaluar las insignias: " + e.getClass().getSimpleName());
		}
	}

	private boolean debeEvaluar(HttpServletRequest request, HttpServletResponse response) {
		String metodo = request.getMethod();
		if ("GET".equals(metodo) || "HEAD".equals(metodo) || "OPTIONS".equals(metodo)) {
			return false;
		}
		if (response.getStatus() >= 400) {
			return false;
		}
		String ruta = request.getRequestURI();
		return !(ruta.startsWith("/api/auth/") || ruta.startsWith("/api/notificaciones")
				|| ruta.startsWith("/api/preferencias-notificaciones") || ruta.startsWith("/api/cuenta/"));
	}
}