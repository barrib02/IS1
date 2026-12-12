package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class SecurityConfig {

    // Cifra las contraseñas utilizando BCrypt.
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Guarda la autenticación en la sesión HTTP.
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            SecurityContextRepository securityContextRepository) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

                .authorizeHttpRequests(auth -> auth

                        // Páginas y recursos públicos.
                        .requestMatchers("/", "/index.html", "/login.html",
                                "/registro.html", "/search.html",
                                "/work.html", "/resenas.html",
                                "/valoraciones.html", "/perfil.html",
                                "/lista.html", "/usuario.html",
                                "/conexiones.html",
                                "/css/**", "/js/**", "/images/**",
                                "/favicon.ico", "/subir-obra.html",
                                "/mis-obras.html",
                                "/validar-obras.html", "/estado-validacion.html", "/reportes.html", "/moderadores.html",
                                "/notificaciones.html",
                                "/creador.html", "/publicas.html", "/recuperar-password.html",
                                "/restablecer-password.html")
                        .permitAll()

                        // Registro, login y recuperación de contraseña.
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/registro", "/api/auth/login",
                                "/api/auth/recuperar-password",
                                "/api/auth/restablecer-password")
                        .permitAll()

                        // Consultas públicas: obras, similares, creadores y relacionados.
                        .requestMatchers(HttpMethod.GET,
                                "/api/auth/verificar", "/search", "/work/*", "/sugerencias",
                                "/explorar/**",
                                "/work/*/similares", "/work/*/mismo-creador",
                                "/creador/*", "/creador/*/relacionados",
                                "/api/obras/externas/similares",
                                "/api/creadores/externos/**", "/api/creadores/buscar")
                        .permitAll()

                        // Cierre de sesión.
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout").authenticated()

                        // Consultas públicas de APIs externas.
                        .requestMatchers(HttpMethod.GET, "/api/tmdb/**", "/api/googlebooks/**", "/api/rawg/**")
                        .permitAll()

                        // Consultas públicas de reseñas y valoraciones.
                        .requestMatchers(HttpMethod.GET, "/api/resenas/**", "/api/valoraciones/**").permitAll()

                        // Estados personales.
                        .requestMatchers("/users/*/works/*/estado").authenticated()

                        // Publicar, editar o eliminar contenido.
                        .requestMatchers("/api/resenas/**", "/api/valoraciones/**").authenticated()

                        .requestMatchers("/work/*/estado").authenticated()

                        .requestMatchers("/api/perfil/**", "/api/favoritos/**", "/api/listas/**",
                                "/api/progreso/**", "/api/estadisticas/**",
                                "/configuracion.html", "/api/exportar/**")
                        .authenticated()

                        // El resto queda protegido por defecto.
                        .anyRequest().authenticated());

        return http.build();
    }
}