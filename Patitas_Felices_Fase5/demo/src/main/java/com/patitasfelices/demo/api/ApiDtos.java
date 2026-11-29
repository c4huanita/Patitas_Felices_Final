package com.patitasfelices.demo.api;

import com.patitasfelices.demo.model.Mascota;
import com.patitasfelices.demo.model.Sexo;
import com.patitasfelices.demo.model.Tamano;
import com.patitasfelices.demo.model.UnidadEdad;
import com.patitasfelices.demo.model.SolicitudAdopcion;
import com.patitasfelices.demo.validation.Validaciones;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class ApiDtos {

    private ApiDtos() {}

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio")
            @Email(regexp = Validaciones.EMAIL_REGEX, message = Validaciones.EMAIL_MENSAJE) String email,
            @NotBlank(message = "La contraseña es obligatoria") String password) {}

    public record LoginResponse(String token, String tipo, String email, String rol, long expiraEnSegundos) {}

    public record MascotaApi(Long id, String nombre, String raza, String edad, String sexo, String tamano,
            Double peso, String personalidad, String descripcion, String categoria, String imagen,
            Long razaId, Long categoriaId, Integer edadValor, String edadUnidad, String sexoCodigo,
            String tamanoCodigo, String estado) {

        public static MascotaApi desde(Mascota m) {
            return new MascotaApi(m.getId(), m.getNombre(), m.getNombreRaza(), m.getEdad(),
                    m.getSexo() == null ? null : m.getSexo().getEtiqueta(),
                    m.getTamano() == null ? null : m.getTamano().getEtiqueta(),
                    m.getPeso(), m.getPersonalidad(), m.getDescripcion(),
                    m.getCategoria() == null ? null : m.getCategoria().getNombre(), m.getImagen(),
                    m.getRaza() == null ? null : m.getRaza().getId(),
                    m.getCategoria() == null ? null : m.getCategoria().getId(),
                    m.getEdadValor(),
                    m.getEdadUnidad() == null ? null : m.getEdadUnidad().name(),
                    m.getSexo() == null ? null : m.getSexo().name(),
                    m.getTamano() == null ? null : m.getTamano().name(),
                    m.getEstado() == null ? null : m.getEstado().name());
        }
    }

    public record MascotaRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 2, max = 50, message = "El nombre debe tener entre 2 y 50 caracteres")
            @Pattern(regexp = Validaciones.SOLO_LETRAS, message = "El nombre solo puede contener letras y espacios")
            String nombre,
            @NotNull(message = "Debes seleccionar una raza") Long razaId,
            @NotNull(message = "Debes seleccionar una categoría") Long categoriaId,
            @NotNull(message = "La edad es obligatoria")
            @Min(value = 1, message = "La edad debe ser como mínimo 1")
            @Max(value = 30, message = "La edad no puede superar 30") Integer edadValor,
            @NotNull(message = "La unidad de la edad es obligatoria (MESES o ANIOS)") UnidadEdad edadUnidad,
            @NotNull(message = "El sexo es obligatorio (MACHO o HEMBRA)") Sexo sexo,
            @NotNull(message = "El tamaño es obligatorio (PEQUENO, MEDIANO o GRANDE)") Tamano tamano,
            @NotNull(message = "El peso es obligatorio")
            @Positive(message = "El peso debe ser mayor a 0 kg")
            @DecimalMax(value = "120.0", message = "El peso no puede superar los 120 kg") Double peso,
            @Size(max = 50, message = "La personalidad no puede superar los 50 caracteres")
            @Pattern(regexp = "^[\\p{L} ,]+$", message = "La personalidad solo puede contener letras, espacios y comas")
            String personalidad,
            @NotBlank(message = "La descripción es obligatoria")
            @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres")
            String descripcion) {}

    public record OpcionApi(Long id, String nombre) {}

    public record SolicitudApiRequest(
            @NotNull(message = "mascotaId es obligatorio") Long mascotaId,
            @NotBlank(message = "El DNI es obligatorio")
            @Pattern(regexp = "^\\d{8}$", message = "El DNI debe tener exactamente 8 dígitos") String dni,
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres")
            @Pattern(regexp = Validaciones.SOLO_LETRAS, message = "El nombre solo puede contener letras y espacios")
            String nombreCompleto,
            @NotBlank(message = "El teléfono es obligatorio")
            @Pattern(regexp = "^\\d{9}$", message = "El teléfono debe tener exactamente 9 dígitos") String telefono,
            @NotBlank(message = "El motivo es obligatorio")
            @Size(min = 10, max = 500, message = "El motivo debe tener entre 10 y 500 caracteres") String motivo) {}

    public record EstadoRequest(@NotBlank(message = "El estado es obligatorio") String estado) {}

    public record SolicitudApi(Long id, String dni, String nombreCompleto, String telefono, String motivo,
            String estado, LocalDate fechaSolicitud, Long mascotaId, String mascotaNombre, String usuarioEmail) {

        public static SolicitudApi desde(SolicitudAdopcion s) {
            return new SolicitudApi(s.getId(), s.getDni(), s.getNombreCompleto(), s.getTelefono(), s.getMotivo(),
                    s.getEstado() == null ? null : s.getEstado().name(), s.getFechaSolicitud(),
                    s.getMascota() == null ? null : s.getMascota().getId(),
                    s.getMascota() == null ? null : s.getMascota().getNombre(),
                    s.getUsuario() == null ? null : s.getUsuario().getEmail());
        }
    }

    public record Error(String error) {}
}
