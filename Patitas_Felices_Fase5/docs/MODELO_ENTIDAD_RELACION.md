# Modelo Entidad-Relación – Patitas Felices

Base de datos: `db_patitas_felices` (MySQL) · 7 tablas, normalizadas hasta 3FN.

## Diagrama (Mermaid – se visualiza directamente en GitHub)

```mermaid
erDiagram
    ROLES ||--o{ USUARIOS : "tiene"
    USUARIOS ||--o{ SOLICITUDES : "realiza"
    CATEGORIAS ||--o{ MASCOTAS : "clasifica"
    MASCOTAS ||--o{ SOLICITUDES : "recibe"
    RAZAS ||--o{ MASCOTAS : "describe"

    ROLES {
        bigint id PK
        varchar nombre UK
    }
    USUARIOS {
        bigint id PK
        varchar nombre
        varchar email UK
        varchar telefono "opcional, 9 dígitos"
        varchar password "hash BCrypt"
        bigint rol_id FK
    }
    CATEGORIAS {
        bigint id PK
        varchar nombre
        varchar descripcion
    }
    MASCOTAS {
        bigint id PK
        varchar nombre
        bigint raza_id FK
        int edad_valor
        varchar edad_unidad "MESES|ANIOS"
        varchar sexo "MACHO|HEMBRA"
        varchar tamano "PEQUENO|MEDIANO|GRANDE"
        double peso
        varchar personalidad
        text descripcion
        varchar imagen
        bigint categoria_id FK
        varchar estado "DISPONIBLE|ADOPTADA"
    }
    RAZAS {
        bigint id PK
        varchar nombre UK
    }
    MENSAJES_CONTACTO {
        bigint id PK
        varchar nombre_completo
        varchar email
        text mensaje
        datetime fecha_envio
        varchar estado_lectura "NO_LEIDO|LEIDO"
    }
    SOLICITUDES {
        bigint id PK
        varchar nombre_completo
        varchar telefono
        text motivo
        varchar dni "8 dígitos"
        varchar estado "PENDIENTE|EN_REVISION|APROBADA|RECHAZADA"
        date fecha_solicitud
        bigint mascota_id FK
        bigint usuario_id FK
    }
```

## Esquema simplificado

```
ROL 1 ──── N USUARIO 1 ──── N SOLICITUD N ──── 1 MASCOTA N ──── 1 CATEGORIA
```

## Tablas, claves y relaciones

| Tabla | Clave primaria | Claves foráneas | Relación |
|---|---|---|---|
| `roles` | `id` | – | 1 rol → N usuarios |
| `usuarios` | `id` | `rol_id → roles.id` | N usuarios → 1 rol · 1 usuario → N solicitudes |
| `categorias` | `id` | – | 1 categoría → N mascotas |
| `razas` | `id` | – | 1 raza → N mascotas |
| `mascotas` | `id` | `categoria_id → categorias.id`, `raza_id → razas.id` | N mascotas → 1 categoría · N mascotas → 1 raza · 1 mascota → N solicitudes |
| `mensajes_contacto` | `id` | – | Sin relaciones: respaldo del formulario /contacto |
| `solicitudes` | `id` | `mascota_id → mascotas.id`, `usuario_id → usuarios.id` | N solicitudes → 1 mascota · N solicitudes → 1 usuario |

## Reglas de integridad

- Eliminar una **categoría** con mascotas está bloqueado (la app muestra un mensaje); ya no borra las mascotas en cascada.
- Eliminar una **mascota** con solicitudes está bloqueado (`ON DELETE RESTRICT` en `fk_solicitudes_mascota`; la web y la API lo avisan antes con un mensaje/409). El historial de adopciones nunca se borra en cascada. Solo se elimina una mascota sin solicitudes.
- `mascotas.estado` es `DISPONIBLE` o `ADOPTADA` (`CHECK`). Se pone `ADOPTADA` al aprobar una solicitud y esa misma transacción rechaza las demás solicitudes activas de la mascota. Una mascota `ADOPTADA` no recibe nuevas solicitudes.
- Las solicitudes `APROBADA` y `RECHAZADA` son finales: no se reabren ni se eliminan. Solo una solicitud activa (Pendiente / En revisión) puede eliminarse.
- Eliminar un **usuario** deja sus solicitudes sin dueño (`usuario_id = NULL`).
- `usuarios.email`, `roles.nombre` y `razas.nombre` son únicos.
- Una **raza** con mascotas asociadas no se puede eliminar.
- Un usuario no puede tener dos solicitudes **activas** (Pendiente / En revisión) sobre la misma mascota (regla en `SolicitudService`; un `UNIQUE` fijo bloquearía volver a postular tras un rechazo).
- `usuarios.password` guarda únicamente el hash BCrypt.
- Todo usuario tiene rol (`usuarios.rol_id` obligatorio) y toda solicitud pertenece a una mascota (`solicitudes.mascota_id` obligatorio).

## Validaciones (Bean Validation + HTML5 en el cliente)

| Entidad | Campo | Regla |
|---|---|---|
| Usuario | nombre | `@NotBlank`, `@Size(3–100)`, solo letras y espacios |
| Usuario | email | `@NotBlank`, `@Email(regexp)` con TLD completo, único (validado en controlador) |
| Usuario | telefono | opcional, `@Pattern(\d{9})`; se autorrellena en las solicitudes |
| Usuario | password | Política en `PoliticaPassword`: 8–60 caracteres, mayúscula, dígito y carácter especial; se guarda hasheada |
| Categoria | nombre | `@NotBlank`, `@Size(3–50)` |
| Raza | nombre | `@NotBlank`, `@Size(2–60)`, letras/espacios/guiones, único |
| Mascota | nombre | `@NotBlank`, `@Size(2–50)`, solo letras y espacios |
| Mascota | raza | obligatoria (selector del catálogo `razas`) |
| Mascota | edadValor / edadUnidad | `@Min(1) @Max(30)` + enum `MESES`/`ANIOS` |
| Mascota | sexo / tamano | enums obligatorios (`@Enumerated(STRING)`) |
| Mascota | peso | `@NotNull`, `@Positive`, `@DecimalMax(120)` |
| Mascota | personalidad | opcional, letras/espacios/comas, máx. 50 |
| Mascota | descripcion | `@NotBlank`, `@Size(10–1000)` |
| Mascota | categoria | obligatoria |
| Mascota | estado | `DISPONIBLE`/`ADOPTADA`; no se asigna desde formularios ni desde la API de mantenimiento |
| Solicitud | dni | `@NotBlank`, `@Pattern(\d{8})` (ingresado manualmente) |
| Solicitud | nombreCompleto | `@NotBlank`, `@Size(3–100)`, solo letras y espacios |
| Solicitud | telefono | `@NotBlank`, `@Pattern(\d{9})` |
| Solicitud | motivo | `@NotBlank`, `@Size(10–500)` |
| Contacto | nombre / email / mensaje | letras, `@Email(regexp)` con TLD, `@Size(10–1000)` |
