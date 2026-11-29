# Patitas Felices — Proyecto final

Sistema web de adopción y administración de mascotas. La aplicación principal es un backend Spring Boot que ofrece una web MVC con Thymeleaf y, además, una API REST protegida con JWT. Ambos módulos usan la misma base de datos MySQL.

## Tecnologías

- Java 17, Spring Boot 3.2.5 y Maven Wrapper.
- Spring MVC + Thymeleaf, HTML, CSS, JavaScript y Bootstrap.
- Spring Security: autenticación web mediante sesión y autenticación de API mediante JWT.
- Spring Data JPA / Hibernate y MySQL.
- Bean Validation y validaciones propias.
- BCrypt para almacenar contraseñas cifradas (hash).
- API REST JSON (`/api/**`).

> **Alcance de la entrega:** la aplicación principal utiliza Spring MVC + Thymeleaf y mantiene endpoints REST protegidos mediante JWT, como recomienda la rúbrica. Los endpoints REST/JWT se pueden demostrar con Postman o el archivo `pruebas-seguridad.http`.

## Requisitos previos

- JDK 17 o superior.
- MySQL 8 (servicio local activo).

## Instalación y ejecución (Windows)

1. Abre MySQL Workbench y ejecuta `database/script_patitas_felices.sql` para una base nueva. El script crea `db_patitas_felices`, tablas y datos de muestra. No lo ejecutes sobre una base con datos que quieras conservar sin hacer respaldo y revisar el script.
2. Copia `demo/src/main/resources/application-local.properties.example` a `demo/src/main/resources/application-local.properties` y edita los valores locales (usuario/contraseña MySQL, secreto JWT y contraseña inicial de administrador). El archivo local real está ignorado por Git y **no debe compartirse ni agregarse al ZIP**.
3. Desde la carpeta `demo`, ejecuta:
   ```powershell
   .\mvnw.cmd clean test
   .\mvnw.cmd clean package
   .\mvnw.cmd spring-boot:run
   ```
   Alternativamente, ejecuta `PatitasFelicesApplication` desde tu IDE con la misma configuración privada.
4. Abre: <http://localhost:8085>

### Configuración local

Archivo de ejemplo `demo/src/main/resources/application-local.properties.example`:

```properties
spring.datasource.username=root
spring.datasource.password=CAMBIAR
app.jwt.secret=REEMPLAZAR_POR_SECRETO_ALEATORIO_DE_32_BYTES_O_MAS
app.admin.password=CAMBIAR_POR_PASSWORD_FUERTE
```

`JWT_SECRET` debe ser una cadena de al menos 32 bytes. La contraseña de administrador debe cumplir la política indicada en la aplicación (mínimo 8 caracteres, mayúscula, número y símbolo). El administrador inicial usa el correo `admin@patitas.com` y solo se crea si no existe; si ya existe, el arranque no reemplaza su contraseña.

Variables de entorno equivalentes:
- `DB_USERNAME`, `DB_PASSWORD`: conexión MySQL.
- `JWT_SECRET`: secreto para firmar JWT; obligatorio.
- `ADMIN_PASSWORD`: contraseña usada únicamente al crear el administrador inicial, si aún no existe.

Puerto predeterminado: `8085`. Las imágenes subidas por el panel se guardan en `~/patitas-felices/uploads`; las imágenes de muestra se encuentran en `demo/src/main/resources/static/Img`.

## Funcionalidades

### Visitantes
- Ver página de inicio, catálogo y detalle de mascotas.
- Consultar información de adopción y enviar mensajes desde Contacto.

### Adoptantes (rol USER)
- Registro público (las nuevas cuentas se crean con rol Adoptante).
- Inicio y cierre de sesión.
- Enviar solicitudes de adopción e ir a «Mis solicitudes» para consultar sus solicitudes.
- El formulario de adopción solicita DNI manualmente (8 dígitos). La rúbrica de Entrega 4 no exige integrar una API externa.

### Administradores (rol ADMIN)
- Panel `/admin`.
- CRUD de categorías, razas, mascotas y usuarios.
- Gestión de solicitudes de adopción y mensajes de contacto.
- Restricciones de seguridad para evitar eliminar el único administrador, eliminarse a sí mismo o borrar mascotas con historial de solicitudes.

### API REST

- Endpoints JSON bajo `/api/**`.
- Login API y emisión de token JWT.
- Endpoints de catálogo y solicitudes; rutas de administración bajo `/api/admin/**`.
- Control de permisos por rol y validación del token Bearer.
- Documentación de endpoints y ejemplos: `docs/API_REST_JWT.md`.
- Peticiones de demostración: `pruebas-seguridad.http` (requiere VS Code REST Client u otro cliente HTTP) o Postman.

## Seguridad (resumen)

- Contraseñas almacenadas con BCrypt, no en texto plano.
- Seguridad web con sesión, login/logout y CSRF en formularios web.
- API con JWT, sin sesión (stateless); token con firma HS256 y expiración configurada (60 minutos por defecto).
- Roles: Administrador y Adoptante. Registro público asigna siempre Adoptante.
- Acceso administrativo restringido en rutas y métodos de servicio.
- La API no requiere JWT para el endpoint de login; las demás rutas protegidas requieren token y permisos adecuados.

## Modelo y documentación adicional

- Modelo de datos: `docs/MODELO_ENTIDAD_RELACION.md`.
- API REST/JWT: `docs/API_REST_JWT.md`.
- Pruebas sugeridas y evidencia: `docs/PRUEBAS_FINALES.md`.
- Cambios de fases: revisa los documentos disponibles en `docs/` (el ZIP puede no incluir todos los documentos referenciados en versiones previas del README).

## Pruebas antes de la presentación

No afirmes que una prueba fue aprobada hasta ejecutarla en tu equipo con MySQL y anotar/capturar el resultado.

1. `.\mvnw.cmd clean test` y `.\mvnw.cmd clean package`.
2. Arranque con MySQL y visita de la web en `http://localhost:8085`.
3. Registro de Adoptante, login, logout y envío de solicitud.
4. CRUD de mascotas y categorías; prueba edición y eliminación con datos de prueba.
5. Prueba permisos: Adoptante no debe entrar al panel de administración.
6. API: login, petición sin token (401), token de Adoptante a ruta admin (403), token admin con acceso permitido.
7. Comprobar la aprobación de adopción, mascota adoptada y bloqueo de nuevas solicitudes.
8. Verificar responsive en celular, tablet y escritorio; revisar consola y recursos.
9. No mostrar ni compartir contraseñas, tokens o secretos en capturas.

## Estructura

- `database/`: script SQL para instalación inicial.
- `demo/`: proyecto Spring Boot.
- `demo/src/main/java/.../controller/`: controladores MVC.
- `demo/src/main/java/.../service/`: lógica de negocio.
- `demo/src/main/java/.../repository/`: acceso a datos.
- `demo/src/main/java/.../model/`: entidades y enums.
- `demo/src/main/java/.../api/`: controladores y DTO de la API.
- `demo/src/main/java/.../security/` y `config/`: configuración y componentes de seguridad.
- `demo/src/main/resources/templates/`: vistas Thymeleaf.
- `demo/src/main/resources/static/`: CSS, JavaScript e imágenes.

## Alcance y limitaciones conocidas

- La interfaz web principal es Spring MVC + Thymeleaf; la rúbrica no exige React ni frontend independiente.
- La inspección de ZIP no sustituye pruebas de ejecución local ni verificación de MySQL, navegador o Maven.
