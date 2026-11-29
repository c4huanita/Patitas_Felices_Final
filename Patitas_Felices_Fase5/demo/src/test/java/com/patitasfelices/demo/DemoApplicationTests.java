package com.patitasfelices.demo;

import com.patitasfelices.demo.api.ApiDtos.MascotaApi;
import com.patitasfelices.demo.model.EstadoMascota;
import com.patitasfelices.demo.model.EstadoSolicitud;
import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.model.Tamano;
import com.patitasfelices.demo.model.UnidadEdad;
import com.patitasfelices.demo.security.Autoridades;
import com.patitasfelices.demo.security.JwtService;
import com.patitasfelices.demo.validation.PoliticaPassword;
import com.patitasfelices.demo.validation.Validaciones;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas unitarias que no requieren MySQL ni levantar Spring. */
class DemoApplicationTests {

    @Test
    void correoExigeDominioCompleto() {
        assertTrue("usuario@gmail.com".matches(Validaciones.EMAIL_REGEX));
        assertFalse("ana@correo.com.pe".matches(Validaciones.EMAIL_REGEX)); // debe terminar en .com
        assertFalse("dcopn@gmail".matches(Validaciones.EMAIL_REGEX));
        assertFalse("petitashely@gmail".matches(Validaciones.EMAIL_REGEX));
    }

    @Test
    void correoAceptaDominiosHabitualesYRechazaMalFormados() {
        for (String ok : new String[] {"luucahuana@gmail.com", "admin@patitas.com", "ana@hotmail.com",
                "ana@correo.mi-dominio.com", "A.B+c@Gmail.COM"}) {
            assertTrue(ok.matches(Validaciones.EMAIL_REGEX), ok);
        }
        for (String mal : new String[] {"ana@gmail.", "ana@.com", "ana@gmail..com", "ana@-x.com",
                "ana@gmail.es", "ana@gmail.org", "ana@gmail.com.pe", "ana@com", "ana perez@gmail.com", "@gmail.com", "ana@gmail.com "}) {
            assertFalse(mal.matches(Validaciones.EMAIL_REGEX), mal);
        }
    }

    @Test
    void politicaDePassword() {
        assertNotNull(PoliticaPassword.validar("123456"));
        assertNotNull(PoliticaPassword.validar("Coquito123"));
        assertNull(PoliticaPassword.validar("Coquito@123"));
    }

    @Test
    void bcryptGeneraHashUnidireccional() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("Coquito@123");
        assertTrue(hash.startsWith("$2"));
        assertEquals(60, hash.length());
        assertTrue(encoder.matches("Coquito@123", hash));
        assertFalse(encoder.matches("otra", hash));
    }

    @Test
    void enumsYEdadSeMuestranBien() {
        assertEquals("Pequeño", Tamano.PEQUENO.toString());
        assertEquals(EstadoSolicitud.EN_REVISION, EstadoSolicitud.desdeTexto("En revisión"));
        assertThrows(IllegalArgumentException.class, () -> EstadoSolicitud.desdeTexto("xx"));

        Mascota m = new Mascota();
        m.setEdadValor(1);
        m.setEdadUnidad(UnidadEdad.ANIOS);
        assertEquals("1 año", m.getEdad());
        m.setEdadValor(4);
        m.setEdadUnidad(UnidadEdad.MESES);
        assertEquals("4 meses", m.getEdad());
    }

    @Test
    void estadosDeAdopcionSonCoherentes() {
        // Mascota: modelo simple DISPONIBLE / ADOPTADA; una mascota nueva nace disponible
        assertEquals(2, EstadoMascota.values().length);
        assertEquals(EstadoMascota.DISPONIBLE, new Mascota().getEstado());
        assertEquals("Disponible", EstadoMascota.DISPONIBLE.toString());
        assertEquals("ADOPTADA", EstadoMascota.ADOPTADA.name());
        // Solicitud: APROBADA y RECHAZADA son finales; PENDIENTE y EN_REVISION siguen activas
        assertTrue(EstadoSolicitud.PENDIENTE.isActiva());
        assertTrue(EstadoSolicitud.EN_REVISION.isActiva());
        assertFalse(EstadoSolicitud.APROBADA.isActiva());
        assertFalse(EstadoSolicitud.RECHAZADA.isActiva());
    }

    @Test
    void laApiExponeElEstadoDeLaMascota() {
        Mascota m = new Mascota();
        assertEquals("DISPONIBLE", MascotaApi.desde(m).estado());
        m.setEstado(EstadoMascota.ADOPTADA);
        assertEquals("ADOPTADA", MascotaApi.desde(m).estado());
    }

    private static final String SECRETO = "clave-de-pruebas-para-jwt-de-al-menos-32-caracteres";

    @Test
    void jwtSeGeneraYSeValida() {
        JwtService jwt = new JwtService(SECRETO, 60);
        String token = jwt.generar("admin@patitas.com", "Administrador");

        var datos = jwt.validar(token);
        assertNotNull(datos);
        assertEquals("admin@patitas.com", datos.getSubject());
        assertEquals("Administrador", datos.get("rol", String.class));
    }

    @Test
    void jwtAlteradoSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, 60);
        String token = jwt.generar("ana@gmail.com", "Adoptante");

        assertNull(jwt.validar(token + "x"), "firma alterada");
        assertNull(jwt.validar("basura"), "token mal formado");
        assertNull(new JwtService("otra-clave-distinta-de-al-menos-32-caracteres-xx", 60).validar(token),
                "firmado con otra clave");
    }

    @Test
    void jwtVencidoSeRechaza() {
        // El servicio ya no admite duraciones <= 0, así que el token vencido se fabrica con la misma clave y emisor
        Date hace = new Date(System.currentTimeMillis() - 60_000L);
        String vencido = Jwts.builder()
                .issuer("patitas-felices")
                .subject("a@b.com")
                .claim("rol", "Adoptante")
                .issuedAt(new Date(hace.getTime() - 60_000L))
                .expiration(hace)
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
        assertNull(new JwtService(SECRETO, 60).validar(vencido), "token vencido");
    }

    @Test
    void jwtExigeSecretoLargoYDuracionPositiva() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corta", 60), "secreto menor a 32 bytes");
        assertThrows(IllegalStateException.class, () -> new JwtService(null, 60), "secreto ausente");
        assertThrows(IllegalStateException.class, () -> new JwtService(SECRETO, 0), "duración cero");
        assertThrows(IllegalStateException.class, () -> new JwtService(SECRETO, -1), "duración negativa");
    }

    @Test
    void rolesSeTraducenAAutoridades() {
        assertEquals("ROLE_ADMIN", Autoridades.deRol("Administrador"));
        assertEquals("ROLE_USER", Autoridades.deRol("Adoptante"));
        assertEquals("Administrador", Autoridades.nombreRol("ROLE_ADMIN"));
    }
}
