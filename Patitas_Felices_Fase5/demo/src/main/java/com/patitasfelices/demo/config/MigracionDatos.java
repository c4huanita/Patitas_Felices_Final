package com.patitasfelices.demo.config;

import com.patitasfelices.demo.validation.Validaciones;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Order(1)
public class MigracionDatos implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MigracionDatos.class);
    private static final Pattern EDAD = Pattern.compile("(?i)^\\s*(\\d{1,3})\\s*(mes(?:es)?|a[ñn]os?)\\s*$");
    private static final Map<String, String> ALIAS_RAZA = Map.of(
            "mestiza", "Mestizo", "siamesa", "Siamés", "siames", "Siamés");

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public MigracionDatos(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        ejecutar("contraseñas", this::migrarContrasenas);
        ejecutar("estados de solicitud", this::migrarEstados);
        ejecutar("sexo y tamaño", this::migrarSexoYTamano);
        ejecutar("edad", this::migrarEdad);
        ejecutar("razas", this::migrarRazas);
    }

    private void ejecutar(String nombre, Runnable paso) {
        try {
            paso.run();
        } catch (Exception e) {
            log.error("No se pudo migrar {}. Revisa la base de datos.", nombre, e);
        }
    }

    private boolean existeColumna(String tabla, String columna) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                Integer.class, tabla, columna);
        return n != null && n > 0;
    }

    private void migrarContrasenas() {
        List<Map<String, Object>> filas = jdbc.queryForList(
                "SELECT id, password FROM usuarios WHERE password NOT LIKE '$2%'");
        for (Map<String, Object> fila : filas) {
            jdbc.update("UPDATE usuarios SET password = ? WHERE id = ?",
                    passwordEncoder.encode((String) fila.get("password")), fila.get("id"));
        }
        if (!filas.isEmpty()) {
            log.info("Contraseñas migradas a BCrypt: {}", filas.size());
        }
    }

    private void migrarEstados() {
        jdbc.update("UPDATE solicitudes SET estado = 'EN_REVISION' WHERE estado = 'En revisión'");
        jdbc.update("UPDATE solicitudes SET estado = 'PENDIENTE' WHERE estado = 'Pendiente'");
        jdbc.update("UPDATE solicitudes SET estado = 'APROBADA' WHERE estado = 'Aprobada'");
        jdbc.update("UPDATE solicitudes SET estado = 'RECHAZADA' WHERE estado = 'Rechazada'");
        jdbc.update("UPDATE solicitudes SET estado = 'PENDIENTE' WHERE estado IS NULL "
                + "OR estado NOT IN ('PENDIENTE','EN_REVISION','APROBADA','RECHAZADA')");
    }

    private void migrarSexoYTamano() {
        jdbc.update("UPDATE mascotas SET sexo = 'MACHO' WHERE sexo = 'Macho'");
        jdbc.update("UPDATE mascotas SET sexo = 'HEMBRA' WHERE sexo = 'Hembra'");
        jdbc.update("UPDATE mascotas SET tamano = 'PEQUENO' WHERE tamano IN ('Pequeño', 'Pequeno')");
        jdbc.update("UPDATE mascotas SET tamano = 'MEDIANO' WHERE tamano = 'Mediano'");
        jdbc.update("UPDATE mascotas SET tamano = 'GRANDE' WHERE tamano = 'Grande'");
        int sexo = jdbc.update("UPDATE mascotas SET sexo = NULL WHERE sexo IS NOT NULL AND sexo NOT IN ('MACHO','HEMBRA')");
        int tam = jdbc.update("UPDATE mascotas SET tamano = NULL WHERE tamano IS NOT NULL "
                + "AND tamano NOT IN ('PEQUENO','MEDIANO','GRANDE')");
        if (sexo + tam > 0) {
            log.warn("Mascotas con sexo/tamaño no reconocido (quedaron vacíos para corregir en el panel): {}", sexo + tam);
        }
    }

    private void migrarEdad() {
        if (!existeColumna("mascotas", "edad") || !existeColumna("mascotas", "edad_valor")) {
            return;
        }
        List<Map<String, Object>> filas = jdbc.queryForList(
                "SELECT id, edad FROM mascotas WHERE edad IS NOT NULL AND edad_valor IS NULL");
        for (Map<String, Object> fila : filas) {
            Matcher m = EDAD.matcher(String.valueOf(fila.get("edad")));
            if (!m.matches()) {
                log.warn("Mascota {}: la edad '{}' no se pudo convertir; edítala en el panel.", fila.get("id"), fila.get("edad"));
                continue;
            }
            String unidad = m.group(2).toLowerCase().startsWith("mes") ? "MESES" : "ANIOS";
            jdbc.update("UPDATE mascotas SET edad_valor = ?, edad_unidad = ? WHERE id = ?",
                    Integer.parseInt(m.group(1)), unidad, fila.get("id"));
        }
    }

    private void migrarRazas() {
        if (!existeColumna("mascotas", "raza") || !existeColumna("mascotas", "raza_id")) {
            return;
        }
        List<String> textos = jdbc.queryForList(
                "SELECT DISTINCT TRIM(raza) FROM mascotas WHERE raza IS NOT NULL AND raza_id IS NULL", String.class);
        for (String texto : textos) {
            String nombre = ALIAS_RAZA.getOrDefault(texto.toLowerCase(), texto);
            if (!nombre.matches(Validaciones.NOMBRE_RAZA) || nombre.length() > 60) {
                log.warn("La raza '{}' no es válida y no se migró; asígnala desde el panel.", texto);
                continue;
            }
            List<Long> ids = jdbc.queryForList("SELECT id FROM razas WHERE nombre = ?", Long.class, nombre);
            Long razaId;
            if (ids.isEmpty()) {
                jdbc.update("INSERT INTO razas (nombre) VALUES (?)", nombre);
                razaId = jdbc.queryForObject("SELECT id FROM razas WHERE nombre = ?", Long.class, nombre);
            } else {
                razaId = ids.get(0);
            }
            jdbc.update("UPDATE mascotas SET raza_id = ? WHERE raza_id IS NULL AND TRIM(raza) = ?", razaId, texto);
        }
    }
}
