# Patitas Felices – Entrega final (Spring Security + JWT)

Aplicación web dinámica: **Spring Boot 3.2 · Thymeleaf · Bootstrap 5 · Spring Data JPA/Hibernate · MySQL · Bean Validation · BCrypt · JWT**.
Requisitos: JDK 17 o superior (probado con 21), MySQL 8 y Maven Wrapper (incluido).

## Cómo ejecutar
1. Tener MySQL encendido en `localhost:3306`. Para una instalación nueva, ejecuta el único script
   `database/script_patitas_felices.sql` completo en MySQL Workbench **antes de iniciar Spring Boot**. Crea la base
   `db_patitas_felices`, sus siete tablas y los datos de ejemplo. Si tu base ya está actualizada, no necesitas ejecutarlo:
   puedes iniciar la aplicación normalmente con los mismos datos. El script no borra tablas ni vuelve a cargar ejemplos
   en una base existente. No es una migración de estructuras antiguas o incompletas (ver indicaciones más abajo).
2. **Definir los secretos** (ver «Secretos y variables»): la forma más simple es copiar
   `demo/src/main/resources/application-local.properties.example` como `application-local.properties` y completarlo
   (contraseña de MySQL, `app.jwt.secret` y `app.admin.password`). `JWT_SECRET` es obligatoria: sin ella la aplicación no arranca.
3. En la carpeta `demo/`:  `./mvnw spring-boot:run`  (Windows: `.\mvnw.cmd spring-boot:run`) o ejecuta
   `PatitasFelicesApplication` desde VS Code (con las mismas variables en su entorno privado, no en un `launch.json` compartido).
4. Abrir <http://localhost:8085>.

### Secretos y variables
Ningún secreto va en el código ni en el ZIP. PowerShell, desde `demo/`:
```powershell
# Clave JWT aleatoria (se usa como texto UTF-8, 32+ bytes). Guárdala en privado: si cambia, los tokens previos dejan de valer.
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes); $rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)

$env:DB_USERNAME = "root"
$cred = Get-Credential -UserName root -Message 'MySQL local'
$env:DB_PASSWORD = $cred.GetNetworkCredential().Password

# Solo si se va a crear admin@patitas.com (primer arranque): contraseña con mayúscula, número y símbolo.
$cred2 = Get-Credential -UserName admin -Message 'Contraseña inicial del administrador'
$env:ADMIN_PASSWORD = $cred2.GetNetworkCredential().Password
```
| Variable | Uso |
|---|---|
| `JWT_SECRET` | **Obligatoria.** Firma de los JWT (mínimo 32 bytes). Sin valor por defecto. |
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de MySQL. |
| `ADMIN_PASSWORD` | Solo para crear `admin@patitas.com` si no existe; debe cumplir la política de contraseñas. Si el administrador ya existe no hace falta. |

Alternativa para MySQL: copia `demo/src/main/resources/application-local.properties.example` como `application-local.properties`
y completa tus datos. Ese archivo está en `.gitignore`; **no lo incluyas en el ZIP ni en el repositorio**. Si existe, sus valores
tienen prioridad sobre `DB_USERNAME`/`DB_PASSWORD`.

Si cambias el puerto o la carpeta de fotos, edita `demo/src/main/resources/application.properties`.
Las fotos que se suben desde el panel se guardan en `app.upload-dir` (por defecto `~/patitas-felices/uploads`);
las fotos de ejemplo vienen en `static/Img`.

## Acceso
- Administrador: `admin@patitas.com`. Se crea solo en el primer arranque **si `ADMIN_PASSWORD` está definida** (contraseña válida; se guarda con BCrypt).
  Si no existe y falta `ADMIN_PASSWORD`, la aplicación no arranca. Si tu base ya tenía administrador, conserva su contraseña (no se cambia).
  Cambia la contraseña inicial desde el panel tras el primer ingreso.
- Las contraseñas nuevas deben tener 8+ caracteres, una mayúscula, un número y un símbolo.
- Tras iniciar sesión, el Adoptante aterriza en la página principal (`/`) y el Administrador en `/admin`.
- Registro público (`/registro`): toda cuenta nueva es Adoptante. Los administradores los crea otro administrador desde el panel (Usuarios).

## Módulos CRUD (panel `/admin`, solo rol Administrador)
| Módulo | Registrar | Listar | Editar | Eliminar |
|---|---|---|---|---|
| Categorías | ✔ | ✔ | ✔ | ✔ |
| Razas (catálogo) | ✔ | ✔ | ✔ | ✔ (si no tiene mascotas) |
| Mascotas (con categoría, raza, foto y estado) | ✔ | ✔ | ✔ | ✔ (solo si no tiene solicitudes) |
| Usuarios (con rol) | ✔ | ✔ | ✔ | ✔ (no a uno mismo ni al único administrador) |
| Solicitudes de adopción | ✔ (formulario, requiere sesión) | ✔ | ✔ (estado) | ✔ (solo solicitudes activas) |

Modelo relacional completo en `docs/MODELO_ENTIDAD_RELACION.md`.

## Seguridad (Entrega 4)
- **Spring Security** (`SecurityConfig`): login/logout, restricción de rutas por rol y CSRF. `ADMIN` gestiona `/admin/**`; `USER` (Adoptante) ve el catálogo, envía solicitudes y consulta **sus** solicitudes en `/mis-solicitudes`.
- **API REST con JWT** bajo `/api/**` (login, mascotas, solicitudes). Detalle, flujo y ejemplos en `docs/API_REST_JWT.md`. La API se prueba con **Postman** (o con `pruebas-seguridad.http`); no hay cliente web separado.
- **CRUD administrativo por API** bajo `/api/admin/**` (solo ADMIN, con `@PreAuthorize` y regla de ruta).
- `pruebas-seguridad.http`: peticiones de prueba (401, 403, login, CRUD) sin secretos.
- **DNI manual**: el formulario de adopción pide el DNI escrito a mano (8 dígitos, validado en servidor). No se consulta ningún servicio externo.
- **Autorización también en los servicios** (`@PreAuthorize`): las operaciones de administración (guardar/eliminar mascotas,
  categorías, razas, usuarios, mensajes y gestión de solicitudes) exigen `ADMIN` aunque se invoquen fuera de un controlador.
  Catálogo, registro público y contacto siguen siendo públicos; cada usuario solo puede listar **sus** solicitudes.
- **Registro público seguro**: `registrarAdoptante()` fija siempre el rol Adoptante; `guardarUsuario()` (panel) es solo ADMIN.
- **JWT y sesión web validados contra la BD en cada petición**: un usuario eliminado, con rol desconocido o con rol cambiado pierde
  el acceso (`JwtAuthenticationFilter` en la API y `ValidacionSesionFilter` en la web). Un cambio de contraseña **no** revoca
  los JWT ya emitidos: vencen a los 60 min.
- Los roles de la BD deben ser exactamente «Administrador» y «Adoptante»; una cuenta con otro rol no puede iniciar sesión.
  Auditoría: `SELECT u.email, r.nombre FROM usuarios u LEFT JOIN roles r ON u.rol_id = r.id;`
- Para adoptar hay que iniciar sesión; un visitante que pulsa «Adoptar» va al login y luego vuelve a la mascota. El formulario se autorrellena con el nombre y el teléfono del perfil.
- Panel de administración: `/admin/mensajes` (mensajes del formulario de contacto) y `/admin/usuarios` (administradores y adoptantes en cuadros separados).

## Ciclo de adopción (fase 3)
- **Estado de la mascota**: `DISPONIBLE` o `ADOPTADA`. `EN_REVISION` es un estado de la *solicitud*, no de la mascota.
- **Aprobar una solicitud confirma la adopción**: la mascota pasa a `ADOPTADA` y las demás solicitudes activas de esa mascota se
  rechazan, todo en una transacción con bloqueo de la fila de la mascota (dos aprobaciones simultáneas no pueden coexistir).
  `APROBADA` y `RECHAZADA` son decisiones finales: no se reabren ni se eliminan (solo se puede eliminar una solicitud activa).
- Una mascota `ADOPTADA` sigue visible en el catálogo con su etiqueta, pero no muestra «Adoptar» y el servidor rechaza nuevas
  solicitudes (web: mensaje; API: `409`). La home cuenta solo las mascotas disponibles.
- La solicitud siempre se guarda a nombre del usuario **autenticado**; el `usuarioId` no se toma del formulario.
- **Historial protegido**: una mascota con solicitudes no se puede eliminar (mensaje en el panel, `409` en la API y
  `ON DELETE RESTRICT` en la BD). El estado no se puede forzar desde el formulario ni desde la API de mantenimiento.
- Un administrador no puede eliminarse ni cambiar su propio rol, y el sistema no puede quedarse sin administrador.
- Detalle de la fase y lista de comprobación: `docs/FASE3_PERFECCIONAMIENTO_FUNCIONAL.md`.

### Base existente y script único
- Si ya usas la versión final, conserva la base `db_patitas_felices` y arranca la aplicación normalmente. No hace falta volver a ejecutar SQL.
- El script principal utiliza `CREATE TABLE IF NOT EXISTS` y carga los datos iniciales únicamente cuando ninguna de las siete tablas existe.
  No elimina ni modifica registros existentes, y evita volver a insertar ejemplos, incluso si los borraste desde el panel.
- Antes de ejecutar SQL sobre una base existente, detén Spring Boot y haz una copia (Workbench: *Server > Data Export*, estructura y datos).
- Una base antigua o incompleta debe revisarse antes de usar el script: `CREATE TABLE IF NOT EXISTS` no modifica las tablas existentes.
  Comprueba `SHOW CREATE TABLE mascotas` y `SHOW CREATE TABLE solicitudes`, la columna `mascotas.estado`,
  la restricción `ck_mascotas_estado` y la FK de solicitudes con `ON DELETE RESTRICT`.
  Si falta algo o existen estados inconsistentes, usa la migración histórica de tu copia de respaldo o solicita una actualización específica.
- Si una instalación nueva se interrumpe, revisa el error antes de repetirla: las tablas pueden haber quedado creadas y la carga inicial no se repetirá automáticamente.
- Las consultas de verificación al final del script son de solo lectura y están comentadas para ejecutarlas cuando se necesiten.

## Migración de bases existentes
Al arrancar, `MigracionDatos` convierte automáticamente (sin borrar nada) los datos de una base anterior:
contraseñas en texto plano → BCrypt, estados/sexo/tamaño → valores de enum, edad «4 meses» → valor + unidad y raza de texto → catálogo `razas`.
Los valores que no se puedan interpretar se avisan en el log y quedan vacíos para corregirlos en el panel.
Las columnas antiguas `mascotas.raza` y `mascotas.edad` se conservan; cuando verifiques que todo está bien puedes eliminarlas con
`ALTER TABLE mascotas DROP COLUMN raza, DROP COLUMN edad;`.
Datos de prueba inválidos (por ejemplo correos sin `.com`) se localizan con la consulta comentada al final de `database/script_patitas_felices.sql`.

## Mensajes de contacto
Cada envío del formulario `/contacto` se guarda en la tabla `mensajes_contacto`:
`SELECT * FROM mensajes_contacto ORDER BY fecha_envio DESC;`

## Ajustes de la entrega final
- El botón **Registrar nueva mascota** abre el formulario mediante `/admin/mascotas?nueva=true`, utilizando el controlador existente.
- El CSS principal está en `demo/src/main/resources/static/estilos/styles.css`.
- Se conserva la carpeta `static/Img` y el prefijo `/Img/` porque la base de datos almacena rutas con ese prefijo. Renombrarlos sin migrar datos rompería imágenes. También se conserva `static/Js` para evitar cambios de rutas innecesarios.
- La clase de inicio se llama `PatitasFelicesApplication`.
- `DemoApplicationTests`, `SolicitudServiceTest`, `UsuarioServiceTest`, `MascotaServiceTest` y `RegistroPublicoTest` son pruebas unitarias (validaciones, política de contraseña, BCrypt, JWT, enums, reglas del ciclo de adopción, usuarios, registro público y borrado de mascotas con repositorios simulados) que no requieren MySQL; la integración real debe probarse con MySQL activo.
- Antes de ejecutar, configura credenciales locales de MySQL; no incluyas contraseñas en el ZIP ni en repositorios.

## Comprobación funcional recomendada
1. Iniciar MySQL y la aplicación; abrir `http://localhost:8085`.
2. Ingresar como administrador y entrar en `/admin/mascotas`.
3. Pulsar **Registrar nueva mascota**, comprobar que se abre el modal vacío, completar los campos y guardar.
4. Comprobar que Raza, Tamaño y Edad son selectores/valores controlados. Comprobar que aparece en la lista y persiste tras recargar; probar editar, eliminar y subir foto.
5. Probar categorías, usuarios, solicitudes, catálogo, registro, login y adopción (incluida la aprobación única y la mascota adoptada: ver `docs/FASE3_PERFECCIONAMIENTO_FUNCIONAL.md`).
6. Comprobar estilos, imágenes y vistas en 390, 768 y 1440 px (DevTools → Device Toolbar).
7. Pulsar **Adoptar →** y **Ver detalles** en el catálogo (ya no devuelven HTTP 500), enviar un mensaje de contacto y verlo en `mensajes_contacto`, y comprobar en `usuarios` que las contraseñas son hashes `$2a$...`.

## Pruebas y evidencias (fase 5)
- Pruebas automáticas (no necesitan MySQL): desde `demo/`, `.\mvnw.cmd clean test` y luego `.\mvnw.cmd clean package`.
- Pruebas de la API con JWT: Postman o `pruebas-seguridad.http` (20 peticiones: 401, 403, login, CRUD y ciclo de adopción).
- Matriz final con resultado esperado y casillas para anotar el resultado: `docs/PRUEBAS_FINALES.md`.
- Resumen de lo cambiado en las fases 4 y 5: `docs/FASE4_FASE5_CAMBIOS.md`.
- Nota: el buscador dinámico (`/buscar`) se retiró de la versión final; JWT se demuestra únicamente en `/api/**`.
