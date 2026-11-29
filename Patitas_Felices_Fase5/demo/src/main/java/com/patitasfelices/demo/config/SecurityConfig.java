package com.patitasfelices.demo.config;

import com.patitasfelices.demo.security.JwtAuthenticationFilter;
import com.patitasfelices.demo.security.JwtService;
import com.patitasfelices.demo.security.LoginSuccessHandler;
import com.patitasfelices.demo.security.UsuarioDetailsService;
import com.patitasfelices.demo.security.ValidacionSesionFilter;
import com.patitasfelices.demo.service.UsuarioService;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity 
public class SecurityConfig {

    private static final String JSON_401 =
            "{\"error\":\"No autenticado: envía un token JWT válido en la cabecera Authorization: Bearer <token>\"}";
    private static final String JSON_403 =
            "{\"error\":\"No tienes permisos para esta operación\"}";

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuracion) throws Exception {
        return configuracion.getAuthenticationManager();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, JwtService jwtService,
            UsuarioDetailsService usuarioDetailsService) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable()) 
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .logout(logout -> logout.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/solicitudes/*/estado").hasRole("ADMIN")
                .requestMatchers("/api/**").hasAnyRole("USER", "ADMIN"))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> escribirJson(res, 401, JSON_401))
                .accessDeniedHandler((req, res, e) -> escribirJson(res, 403, JSON_403)))
            .addFilterBefore(new JwtAuthenticationFilter(jwtService, usuarioDetailsService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static void escribirJson(jakarta.servlet.http.HttpServletResponse res, int status, String cuerpo)
            throws java.io.IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(cuerpo);
    }

    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http, LoginSuccessHandler loginSuccessHandler,
            UsuarioService usuarioService) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
                .requestMatchers("/Img/**", "/Js/**", "/estilos/**", "/logo.ico", "/favicon.ico",
                        "/error", "/error/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/", "/mascotas", "/mascotas/*", "/adoptar", "/contacto",
                        "/login", "/registro").permitAll()
                .requestMatchers(HttpMethod.POST, "/registro", "/contacto").permitAll()
                .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                .requestMatchers("/mascotas/*/adoptar", "/mis-solicitudes")
                    .hasAnyRole("USER", "ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/procesar-login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(loginSuccessHandler)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout") 
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll());
        http.addFilterBefore(new ValidacionSesionFilter(usuarioService), AuthorizationFilter.class);
        return http.build();
    }
}
