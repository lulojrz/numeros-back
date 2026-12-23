package com.example.back_numeros.Config;

import com.example.back_numeros.Repository.UsuarioRepository;
import com.example.back_numeros.model.Usuario;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String PRODUCTION_ORIGIN = "https://colegiales.netlify.app";

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UsuarioRepository usuarioRepository,
            JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {

        AuthorizationManager<RequestAuthorizationContext> ancOrSupport =
                usuarioAccess(usuarioRepository, Set.of("ROLE_ANC"));
        AuthorizationManager<RequestAuthorizationContext> ancSmOrSupport =
                usuarioAccess(usuarioRepository, Set.of("ROLE_ANC", "ROLE_SM"));

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .logout(logout -> logout
                        .logoutUrl("/usuarios/logout")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/territorios/traer").permitAll()
                        .requestMatchers(HttpMethod.POST, "/usuarios/login").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/usuarios/cambiar-contrasena").permitAll()
                        .requestMatchers(HttpMethod.POST, "/usuarios/crear").access(ancOrSupport)
                        .requestMatchers(HttpMethod.PUT, "/usuarios/editar/**").access(ancOrSupport)
                        .requestMatchers(HttpMethod.DELETE, "/**").access(ancOrSupport)
                        .requestMatchers(
                                "/api/agregar",
                                "/api/turnos/puntos",
                                "/api/turnos/puntos/{id}",
                                "/api/turnos/generar",
                                "/api/turnos/crear",
                                "/api/turnos/obtener",
                                "/api/turnos/todos",
                                "/reporte/traer",
                                "/api/numeros/estadisticas",
                                "/usuarios/habilitados/publica",
                                "/api/numeros/reservar-lote",
                                "/api/numeros/liberar-lote",
                                "/api/numeros/reiniciar-contesta-lote",
                                "/api/numeros/por-eliminar",
                                "/usuarios/conductores"
                                ,"/asignaciones",
                                "/departamentos/agregar",
                                "/disponibilidades/traer",
                                "/edificios/agregar",
                                "/manzanas/agregar",
                                "/salidas/agregar",
                                "/territorios/agregar",
                                "/territorios/asignaciones"


                        ).access(ancSmOrSupport)
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private AuthorizationManager<RequestAuthorizationContext> usuarioAccess(
            UsuarioRepository usuarioRepository, Set<String> privilegiosPermitidos) {
        return (authentication, context) -> {
            Authentication currentUser = authentication.get();
            if (currentUser == null || !currentUser.isAuthenticated()) {
                return new AuthorizationDecision(false);
            }

            boolean autorizado = usuarioRepository.findByUsuario(currentUser.getName())
                    .map(usuario -> privilegiosPermitidos.contains(usuario.getPrivilegio())
                            || esSoporte(usuario))
                    .orElse(false);
            return new AuthorizationDecision(autorizado);
        };
    }

    private boolean esSoporte(Usuario usuario) {
        String asignacion = usuario.getAsignacion();
        if (asignacion == null) return false;
        String normalizada = Normalizer.normalize(asignacion, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .trim()
                .toLowerCase(Locale.ROOT);
        return normalizada.equals("soporte");
    }

    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilterRegistration(
            CorsConfigurationSource corsConfigurationSource) {
        FilterRegistrationBean<CorsFilter> registration =
                new FilterRegistrationBean<>(new CorsFilter(corsConfigurationSource));
        registration.setName("corsFilter");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${CORS_ORIGINS:}") String corsOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Stream.concat(
                        Stream.of(PRODUCTION_ORIGIN),
                        Arrays.stream(corsOrigins.split(",")))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .distinct()
                .toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH", "HEAD"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}