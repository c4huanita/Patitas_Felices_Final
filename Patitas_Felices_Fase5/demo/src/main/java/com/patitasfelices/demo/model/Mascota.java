package com.patitasfelices.demo.model;

import com.patitasfelices.demo.validation.Validaciones;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

@Entity
@Table(name = "mascotas")
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 50, message = "El nombre debe tener entre 2 y 50 caracteres")
    @Pattern(regexp = Validaciones.SOLO_LETRAS, message = "El nombre solo puede contener letras y espacios")
    @Column(nullable = false, length = 50)
    private String nombre;

    @NotNull(message = "Debes seleccionar una raza")
    @ManyToOne
    @JoinColumn(name = "raza_id")
    private Raza raza;

    @NotNull(message = "La edad es obligatoria")
    @Min(value = 1, message = "La edad debe ser como mínimo 1")
    @Max(value = 30, message = "La edad no puede superar 30")
    @Column(name = "edad_valor")
    private Integer edadValor;

    @NotNull(message = "Selecciona la unidad de la edad (meses o años)")
    @Enumerated(EnumType.STRING)
    @Column(name = "edad_unidad", length = 10)
    private UnidadEdad edadUnidad;

    @NotNull(message = "El sexo es obligatorio")
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Sexo sexo;

    @NotNull(message = "El tamaño es obligatorio")
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Tamano tamano;

    @NotNull(message = "El peso es obligatorio")
    @Positive(message = "El peso debe ser mayor a 0 kg")
    @DecimalMax(value = "120.0", message = "El peso no puede superar los 120 kg")
    private Double peso;

    @Size(max = 50, message = "La personalidad no puede superar los 50 caracteres")
    @Pattern(regexp = "^[\\p{L} ,]+$", message = "La personalidad solo puede contener letras, espacios y comas")
    @Column(length = 50)
    private String personalidad;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres")
    @Column(columnDefinition = "TEXT")
    private String descripcion;

    private String imagen;

    @NotNull(message = "Debes seleccionar una categoría")
    @ManyToOne
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

   
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20) NOT NULL DEFAULT 'DISPONIBLE'")
    private EstadoMascota estado = EstadoMascota.DISPONIBLE;

    @OneToMany(mappedBy = "mascota")
    private List<SolicitudAdopcion> solicitudes;

    public Mascota() {}

    @Transient
    public String getEdad() {
        if (edadValor == null || edadUnidad == null) {
            return "-";
        }
        return edadValor + " " + (edadValor == 1 ? edadUnidad.getSingular() : edadUnidad.getPlural());
    }

    @Transient
    public String getNombreRaza() {
        return raza == null ? "" : raza.getNombre();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Raza getRaza() { return raza; }
    public void setRaza(Raza raza) { this.raza = raza; }
    public Integer getEdadValor() { return edadValor; }
    public void setEdadValor(Integer edadValor) { this.edadValor = edadValor; }
    public UnidadEdad getEdadUnidad() { return edadUnidad; }
    public void setEdadUnidad(UnidadEdad edadUnidad) { this.edadUnidad = edadUnidad; }
    public Sexo getSexo() { return sexo; }
    public void setSexo(Sexo sexo) { this.sexo = sexo; }
    public Tamano getTamano() { return tamano; }
    public void setTamano(Tamano tamano) { this.tamano = tamano; }
    public Double getPeso() { return peso; }
    public void setPeso(Double peso) { this.peso = peso; }
    public String getPersonalidad() { return personalidad; }
    public void setPersonalidad(String personalidad) { this.personalidad = personalidad; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public EstadoMascota getEstado() { return estado; }
    public void setEstado(EstadoMascota estado) { this.estado = estado; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public List<SolicitudAdopcion> getSolicitudes() { return solicitudes; }
    public void setSolicitudes(List<SolicitudAdopcion> solicitudes) { this.solicitudes = solicitudes; }
}
