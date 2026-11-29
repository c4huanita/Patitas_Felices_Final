# API REST protegida con JWT – Patitas Felices

Base URL local: `http://localhost:8085` · Formato: JSON · Autenticación: `Authorization: Bearer <token>`

## Flujo de autenticación
```mermaid
sequenceDiagram
    participant C as Postman
    participant S as Spring Security
    participant J as JwtService
    participant A as API (/api/**)
    C->>S: POST /api/auth/login {email, password}
    S->>S: AuthenticationManager + UsuarioDetailsService + BCrypt
    S->>J: generar(email, rol)
    J-->>C: token JWT (HS256, vence en 60 min)
    C->>A: GET /api/mascotas  + Authorization: Bearer token
    A->>J: JwtAuthenticationFilter valida firma y vencimiento
    J-->>A: usuario + rol (ROLE_ADMIN / ROLE_USER)
    A-->>C: 200 OK (o 401 / 403)
```

## Endpoints
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | Público | Entrega el JWT. Cuerpo: `{"email","password"}` |
| GET | `/api/mascotas?categoriaId=` | USER, ADMIN | Lista el catálogo (filtro opcional) |
| GET | `/api/mascotas/{id}` | USER, ADMIN | Detalle de una mascota (404 si no existe) |
| GET | `/api/solicitudes` | USER, ADMIN | ADMIN: todas · USER: solo las suyas |
| POST | `/api/solicitudes` | USER, ADMIN | Crea una solicitud a nombre del usuario del token (409 si la mascota ya fue adoptada o ya hay una solicitud activa) |
| PATCH | `/api/solicitudes/{id}/estado` | **Solo ADMIN** | Cuerpo: `{"estado":"APROBADA"}`. Aprobar adopta la mascota y rechaza las demás solicitudes activas; una solicitud final (APROBADA/RECHAZADA) no cambia (409) |
| GET | `/api/admin/categorias`, `/api/admin/razas` | **Solo ADMIN** | Opciones para los formularios |
| POST | `/api/admin/mascotas` | **Solo ADMIN** | Crea una mascota (201) |
| PUT | `/api/admin/mascotas/{id}` | **Solo ADMIN** | Edita una mascota (200) |
| DELETE | `/api/admin/mascotas/{id}` | **Solo ADMIN** | Elimina (204); 404 si no existe; 409 si tiene solicitudes (historial) |

Códigos: `200/201` correcto · `400` datos inválidos · `401` sin token o token inválido/vencido · `403` rol insuficiente · `404` no existe · `409` regla de negocio o conflicto (mascota ya adoptada, solicitud activa duplicada, decisión final ya tomada, mascota con historial, conflicto de integridad en la BD).

## Estado de la mascota (ciclo de adopción)
Cada mascota devuelta por la API incluye `"estado"`: `DISPONIBLE` o `ADOPTADA` (solo lectura).
- `APROBADA` en una solicitud equivale a adopción confirmada: la mascota pasa a `ADOPTADA` y las demás solicitudes activas de esa mascota quedan `RECHAZADA` (misma transacción, con bloqueo de la fila de la mascota).
- `EN_REVISION` es un estado de la **solicitud**, no de la mascota. `APROBADA` y `RECHAZADA` son finales: no se reabren ni se borran.
- `POST`/`PUT /api/admin/mascotas` **no** aceptan `estado`: lo controla el servicio de adopciones.

## Ejemplos con curl
```bash
# 1) Login (reemplaza la contraseña por la de tu administrador)
curl -s -X POST http://localhost:8085/api/auth/login -H "Content-Type: application/json" \
     -d '{"email":"admin@patitas.com","password":"CONTRASEÑA_DEL_ADMIN"}'

# 2) Usar el token
TOKEN="pega_aquí_el_token"
curl -s http://localhost:8085/api/mascotas -H "Authorization: Bearer $TOKEN"

# 3) Crear una solicitud
curl -s -X POST http://localhost:8085/api/solicitudes -H "Authorization: Bearer $TOKEN" \
     -H "Content-Type: application/json" \
     -d '{"mascotaId":1,"dni":"12345678","nombreCompleto":"Ana Perez","telefono":"987654321","motivo":"Tengo casa con jardín"}'

# 4) Sin token -> 401
curl -i http://localhost:8085/api/solicitudes
```

## Cuerpo para crear o editar una mascota
```json
{ "nombre": "Rocky", "razaId": 1, "categoriaId": 2, "edadValor": 3, "edadUnidad": "ANIOS",
  "sexo": "MACHO", "tamano": "MEDIANO", "peso": 12.5, "personalidad": "Leal",
  "descripcion": "Perro joven, cariñoso y muy activo." }
```
Valores: `edadUnidad` = MESES | ANIOS · `sexo` = MACHO | HEMBRA · `tamano` = PEQUENO | MEDIANO | GRANDE.

## Roles y rutas web (Spring Security)
| Ruta | Acceso |
|---|---|
| `/`, `/mascotas`, `/mascotas/{id}`, `/adoptar`, `/contacto`, `/login`, `/registro`, estáticos | Público |
| `POST /mascotas/{id}/adoptar`, `/mis-solicitudes` | USER, ADMIN |
| `/admin/**` (usuarios, categorías, razas, mascotas, solicitudes) | **ADMIN** |
| `/api/**` | JWT (ver tabla anterior) |

El rol «Administrador» de la BD equivale a `ROLE_ADMIN`; «Adoptante» equivale a `ROLE_USER`. Un rol distinto o ausente se rechaza (no inicia sesión ni autentica el JWT).
La aplicación web usa sesión + CSRF (cerrar sesión es un POST); la API es *stateless* y no usa cookies.
