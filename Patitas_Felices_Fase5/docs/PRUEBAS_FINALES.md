# Pruebas finales – Patitas Felices

Usa **datos y cuentas de prueba**; no ejecutes borrados sobre datos reales ni guardes tokens o contraseñas en capturas.
Anota en la columna *Resultado* «Aprobado» o «Falló», con fecha y la captura que lo respalda.

## 1. Arranque reproducible
```powershell
cd demo
.\mvnw.cmd clean test
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```
Antes: MySQL encendido y `application-local.properties` completo (MySQL, `app.jwt.secret`, `app.admin.password`). Web: <http://localhost:8085>.

| # | Comprobación | Esperado | Resultado |
|---|---|---|---|
| 1 | `clean test` | BUILD SUCCESS (pruebas unitarias en verde) | |
| 2 | `clean package` | BUILD SUCCESS | |
| 3 | `spring-boot:run` con MySQL | `Started PatitasFelicesApplication` | |

## 2. API REST con JWT (Postman o `pruebas-seguridad.http`)
Variables de la colección: `baseUrl = http://localhost:8085`, `tokenAdmin`, `tokenUser`. En peticiones privadas: *Authorization → Bearer Token* (sin escribir la palabra Bearer en el campo).

| # | Petición | Esperado | Resultado |
|---|---|---|---|
| 4 | `GET /api/mascotas` sin token o con token alterado | 401 | |
| 5 | `POST /api/auth/login` correcto / contraseña incorrecta | 200 con token / 401 | |
| 6 | `GET /api/mascotas` y `/api/mascotas/{id}` con JWT | 200 (404 si el id no existe) | |
| 7 | `GET /api/admin/categorias` y `/api/admin/razas`: USER / ADMIN | 403 / 200 | |
| 8 | `POST /api/admin/mascotas`: USER / ADMIN válido / ADMIN inválido | 403 / 201 / 400 | |
| 9 | `PUT /api/admin/mascotas/{id}`: ADMIN / USER | 200 / 403 | |
| 10 | `DELETE /api/admin/mascotas/{id}`: sin historial / con historial | 204 / 409 | |
| 11 | `GET /api/solicitudes`: USER A, USER B, ADMIN | propias / propias / todas | |
| 12 | `POST /api/solicitudes`: nueva / duplicada / mascota adoptada | 201 / 409 / 409 | |
| 13 | `PATCH /api/solicitudes/{id}/estado`: USER / ADMIN / segunda aprobación | 403 / 200 / 409 | |
| 14 | JWT anterior tras cambiar el rol o eliminar al usuario | permisos actuales / 401 | |

Cuerpos de ejemplo: `docs/API_REST_JWT.md`. Para probar la expiración, usa temporalmente `app.jwt.expiration-minutes=1`, espera, comprueba el 401 y restaura 60.

## 3. Aplicación web (Thymeleaf)
| # | Comprobación | Esperado | Resultado |
|---|---|---|---|
| 15 | Visitante: `/`, `/mascotas`, `/mascotas/{id}`, `/adoptar`, `/contacto` | 200 sin iniciar sesión | |
| 16 | Visitante en `/admin` o `/mis-solicitudes` | redirige a `/login` | |
| 17 | Adoptante en `/admin` | 403 | |
| 18 | Registro público | crea siempre un **Adoptante** | |
| 19 | Login y logout (logout es POST con CSRF) | funcionan sin error 500 | |
| 20 | Adopción: enviar solicitud (DNI de 8 dígitos); DNI inválido | se guarda / muestra error de campo | |
| 21 | ADMIN aprueba una solicitud | mascota `ADOPTADA`, las demás activas `RECHAZADA` | |
| 22 | Mascota adoptada | sin botón «Adoptar»; el servidor rechaza nuevas solicitudes | |
| 23 | CRUD mascotas, categorías, razas y usuarios | crear, listar, editar y eliminar con validaciones | |
| 24 | Borrar mascota / categoría / raza con registros asociados | mensaje claro, no se borra | |
| 25 | Formulario POST sin token CSRF (entorno de prueba) | 403 | |

## 4. Revisión visual (DevTools → Device Toolbar)
| Ancho | Criterio | Resultado |
|---|---|---|
| 390 px (celular) | sin scroll horizontal de la página, menú hamburguesa accesible, tablas con scroll dentro de su contenedor | |
| 768 px (tablet) | tarjetas en dos columnas, panel admin sin superposiciones | |
| 1440 px (escritorio) | tarjetas alineadas, fotos sin deformar | |
| Teclado | Tab/Enter/Escape; foco visible; botones con texto | |
| Consola | sin errores JavaScript ni recursos faltantes | |

Pantallas a revisar: index, catálogo, detalle, login/registro, mis solicitudes y cada pantalla del panel.

## 5. Evidencia en MySQL (BD de pruebas)
```sql
SELECT id, nombre, estado FROM mascotas;
SELECT mascota_id, estado, COUNT(*) AS cantidad FROM solicitudes GROUP BY mascota_id, estado;
-- Debe devolver 0 filas (una sola aprobación por mascota):
SELECT mascota_id, COUNT(*) AS aprobadas FROM solicitudes WHERE estado='APROBADA' GROUP BY mascota_id HAVING COUNT(*) > 1;
-- Contraseñas con formato BCrypt, sin mostrar el hash completo:
SELECT id, email, LENGTH(password) AS longitud_hash, LEFT(password,4) AS prefijo FROM usuarios;
SHOW CREATE TABLE solicitudes;  -- RESTRICT para mascota y SET NULL para usuario
```

## 6. Guion de exposición (sugerido)
1. Arquitectura: Spring MVC + Thymeleaf (web) y `/api/**` stateless con JWT; una sola base MySQL.
2. Público y responsivo: index, catálogo y detalle en celular y escritorio.
3. Adoptante: registro, login, solicitud de adopción y «Mis solicitudes».
4. Administrador: dos CRUD completos (mascotas y categorías), usuarios, aprobar una solicitud y ver la mascota `ADOPTADA`.
5. JWT en Postman: login 200, 401 sin token, 403 de un USER en la API admin y 200 de un ADMIN.
6. Cierre: BCrypt en la BD, CSRF activo y reparto de roles del grupo.
