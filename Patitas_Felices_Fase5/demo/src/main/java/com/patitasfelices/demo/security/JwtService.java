package com.patitasfelices.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private static final String EMISOR = "patitas-felices";

    private final SecretKey clave;
    private final long expiracionMinutos;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
            @Value("${app.jwt.expiration-minutes:60}") long expiracionMinutos) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes.");
        }
        if (expiracionMinutos <= 0) {
            throw new IllegalStateException("app.jwt.expiration-minutes debe ser mayor que cero.");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMinutos = expiracionMinutos;
    }

    public String generar(String email, String rol) {
        Date ahora = new Date();
        Date vence = new Date(ahora.getTime() + expiracionMinutos * 60_000L);
        return Jwts.builder()
                .issuer(EMISOR)
                .subject(email)
                .claim("rol", rol)
                .issuedAt(ahora)
                .expiration(vence)
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /** @return los datos del token, o null si está alterado, vencido o mal formado. */
    public Claims validar(String token) {
        try {
            return Jwts.parser().verifyWith(clave).requireIssuer(EMISOR).build()
                    .parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    public long getExpiracionSegundos() {
        return expiracionMinutos * 60L;
    }
}
