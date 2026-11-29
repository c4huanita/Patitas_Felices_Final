CREATE DATABASE IF NOT EXISTS db_patitas_felices
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE db_patitas_felices;

SELECT COUNT(*) = 0 INTO @instalacion_nueva
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('roles', 'usuarios', 'categorias', 'razas', 'mascotas',
                     'solicitudes', 'mensajes_contacto');

CREATE TABLE IF NOT EXISTS roles (
    id     BIGINT      NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_roles_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS usuarios (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    nombre   VARCHAR(100) NOT NULL,
    email    VARCHAR(150) NOT NULL,
    telefono VARCHAR(9)   NULL COMMENT 'Opcional: autorrellena las solicitudes',
    password VARCHAR(60)  NOT NULL COMMENT 'Hash BCrypt, nunca texto plano',
    rol_id   BIGINT       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_usuarios_email (email),
    CONSTRAINT fk_usuarios_rol FOREIGN KEY (rol_id) REFERENCES roles (id),
    CONSTRAINT ck_usuarios_email CHECK (email REGEXP '^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$')
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS categorias (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(50)  NOT NULL,
    descripcion VARCHAR(255) NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS razas (
    id     BIGINT      NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_razas_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mascotas (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    nombre       VARCHAR(50)  NOT NULL,
    raza_id      BIGINT       NOT NULL,
    edad_valor   INT          NOT NULL,
    edad_unidad  VARCHAR(10)  NOT NULL,
    sexo         VARCHAR(10)  NOT NULL,
    tamano       VARCHAR(30)  NOT NULL,
    peso         DOUBLE       NOT NULL,
    personalidad VARCHAR(50)  NULL,
    descripcion  TEXT         NULL,
    imagen       VARCHAR(255) NULL,
    categoria_id BIGINT       NOT NULL,
    estado       VARCHAR(20)  NOT NULL DEFAULT 'DISPONIBLE' COMMENT 'DISPONIBLE o ADOPTADA (la cambia la aprobación de una solicitud)',
    PRIMARY KEY (id),
    CONSTRAINT fk_mascotas_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id),
    CONSTRAINT fk_mascotas_raza      FOREIGN KEY (raza_id)      REFERENCES razas (id),
    CONSTRAINT ck_mascotas_edad   CHECK (edad_valor BETWEEN 1 AND 30),
    CONSTRAINT ck_mascotas_unidad CHECK (edad_unidad IN ('MESES','ANIOS')),
    CONSTRAINT ck_mascotas_sexo   CHECK (sexo IN ('MACHO','HEMBRA')),
    CONSTRAINT ck_mascotas_tamano CHECK (tamano IN ('PEQUENO','MEDIANO','GRANDE')),
    CONSTRAINT ck_mascotas_peso   CHECK (peso > 0 AND peso <= 120),
    CONSTRAINT ck_mascotas_estado CHECK (estado IN ('DISPONIBLE','ADOPTADA'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS solicitudes (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    dni             VARCHAR(8)   NULL COMMENT 'DNI del solicitante (8 dígitos)',
    nombre_completo VARCHAR(100) NULL,
    telefono        VARCHAR(20)  NULL,
    motivo          TEXT         NULL,
    estado          VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE',
    fecha_solicitud DATE         NULL,
    mascota_id      BIGINT       NOT NULL,
    usuario_id      BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_solicitudes_mascota FOREIGN KEY (mascota_id) REFERENCES mascotas (id) ON DELETE RESTRICT,
    CONSTRAINT fk_solicitudes_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE SET NULL,
    CONSTRAINT ck_solicitudes_estado CHECK (estado IN ('PENDIENTE','EN_REVISION','APROBADA','RECHAZADA'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mensajes_contacto (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    nombre_completo VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    mensaje         TEXT         NOT NULL,
    fecha_envio     DATETIME     NOT NULL,
    estado_lectura  VARCHAR(20)  NOT NULL DEFAULT 'NO_LEIDO',
    PRIMARY KEY (id),
    CONSTRAINT ck_mensajes_estado CHECK (estado_lectura IN ('NO_LEIDO','LEIDO'))
) ENGINE=InnoDB;


START TRANSACTION;
INSERT INTO roles (nombre)
    SELECT 'Administrador' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Adoptante' WHERE @instalacion_nueva = 1;

INSERT INTO categorias (nombre, descripcion)
    SELECT 'Cachorros', 'Mascotas menores a 6 meses' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Adolescente', 'Mascotas entre los 6 meses a 2 años' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Adulto', 'Mascotas entre los 2 a 7 años' WHERE @instalacion_nueva = 1;

INSERT INTO razas (nombre)
    SELECT 'Mestizo' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Labrador' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Golden Retriever' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Pastor Alemán' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Beagle' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Poodle' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Bulldog' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Chihuahua' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Schnauzer' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Siamés' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Persa' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Angora' WHERE @instalacion_nueva = 1;

INSERT INTO mascotas (nombre, raza_id, edad_valor, edad_unidad, sexo, tamano, peso, personalidad, descripcion, imagen, categoria_id)
    SELECT 'Max', (SELECT id FROM razas WHERE nombre='Labrador'), 4, 'MESES', 'MACHO', 'MEDIANO', 8.5, 'Juguetón', 'Cachorro muy cariñoso que busca una familia activa.', '/Img/perrito1.jpg', (SELECT id FROM categorias WHERE nombre = 'Cachorros') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Luna', (SELECT id FROM razas WHERE nombre='Siamés'), 1, 'ANIOS', 'HEMBRA', 'PEQUENO', 3.2, 'Tranquila', 'Gata dulce y tranquila, ideal para departamento.', '/Img/gato1.jpg', (SELECT id FROM categorias WHERE nombre = 'Adolescente') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Rocky', (SELECT id FROM razas WHERE nombre='Mestizo'), 4, 'ANIOS', 'MACHO', 'GRANDE', 25.0, 'Leal', 'Perro adulto, educado y excelente con niños.', '/Img/perro3.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Mia', (SELECT id FROM razas WHERE nombre='Persa'), 3, 'ANIOS', 'HEMBRA', 'MEDIANO', 4.5, 'Cariñosa', 'Gata adulta, muy cariñosa y juguetona.', '/Img/gato2.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Toby', (SELECT id FROM razas WHERE nombre='Beagle'), 6, 'MESES', 'MACHO', 'MEDIANO', 9.0, 'Activo', 'Cachorro enérgico y curioso, ideal para familias con tiempo.', '/Img/perrito9.jpg', (SELECT id FROM categorias WHERE nombre = 'Cachorros') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Nala', (SELECT id FROM razas WHERE nombre='Mestizo'), 2, 'ANIOS', 'HEMBRA', 'GRANDE', 20.0, 'Amigable', 'Perra adulta, sociable y juguetona.', '/Img/perro4.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Simba', (SELECT id FROM razas WHERE nombre='Mestizo'), 5, 'ANIOS', 'MACHO', 'GRANDE', 30.0, 'Protector', 'Perro adulto, protector y leal.', '/Img/perro5.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Coco', (SELECT id FROM razas WHERE nombre='Mestizo'), 1, 'ANIOS', 'MACHO', 'MEDIANO', 10.0, 'Juguetón', 'Perro joven, juguetón y activo.', '/Img/perrito3.jpg', (SELECT id FROM categorias WHERE nombre = 'Adolescente') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Lola', (SELECT id FROM razas WHERE nombre='Mestizo'), 3, 'ANIOS', 'HEMBRA', 'MEDIANO', 12.0, 'Cariñosa', 'Perra adulta, cariñosa y tranquila.', '/Img/perrito10.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Chloe', (SELECT id FROM razas WHERE nombre='Mestizo'), 2, 'ANIOS', 'HEMBRA', 'PEQUENO', 4.0, 'Tranquila', 'Gata adulta, tranquila y sociable.', '/Img/gato3.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Buddy', (SELECT id FROM razas WHERE nombre='Mestizo'), 7, 'MESES', 'MACHO', 'MEDIANO', 11.0, 'Activo', 'Cachorro enérgico y juguetón.', '/Img/perrito4.jpg', (SELECT id FROM categorias WHERE nombre = 'Cachorros') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Daisy', (SELECT id FROM razas WHERE nombre='Mestizo'), 4, 'ANIOS', 'HEMBRA', 'GRANDE', 22.0, 'Amigable', 'Perra adulta, amigable y sociable.', '/Img/perro7.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Leo', (SELECT id FROM razas WHERE nombre='Mestizo'), 3, 'ANIOS', 'MACHO', 'GRANDE', 28.0, 'Protector', 'Perro adulto, protector y leal.', '/Img/perro8.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Bella', (SELECT id FROM razas WHERE nombre='Mestizo'), 1, 'ANIOS', 'HEMBRA', 'MEDIANO', 9.5, 'Cariñosa', 'Perra joven, cariñosa y juguetona.', '/Img/perrito5.jpg', (SELECT id FROM categorias WHERE nombre = 'Adolescente') WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Milo', (SELECT id FROM razas WHERE nombre='Mestizo'), 5, 'ANIOS', 'MACHO', 'GRANDE', 26.0, 'Leal', 'Perro adulto, leal y protector.', '/Img/perro9.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto') WHERE @instalacion_nueva = 1;

-- Solicitudes de ejemplo enviadas por visitantes (sin sesión): usuario_id = NULL
INSERT INTO solicitudes (dni, nombre_completo, telefono, motivo, estado, fecha_solicitud, mascota_id, usuario_id)
    SELECT '45678912', 'María Gómez', '987654321', 'Tengo casa con jardín y mucho tiempo para dedicarle.', 'PENDIENTE', CURDATE(), (SELECT id FROM mascotas WHERE nombre = 'Luna'), NULL WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT '71234567', 'Juan Pérez', '912345678', 'Siempre quise un perro y mi familia está de acuerdo.', 'EN_REVISION', CURDATE(), (SELECT id FROM mascotas WHERE nombre = 'Max'), NULL WHERE @instalacion_nueva = 1;

INSERT INTO mascotas (nombre,raza_id,edad_valor,edad_unidad,sexo,tamano,peso,personalidad,descripcion,imagen,categoria_id,estado)
    SELECT 'Greco', (SELECT id FROM razas WHERE nombre = 'Golden Retriever'), 5, 'ANIOS', 'MACHO', 'GRANDE', 41.0, 'Leal, cariñoso y juguetón', 'Greco es un perro cariñoso que busca un hogar donde lo cuiden y le den mucho amor.', '/Img/greco.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto'), 'DISPONIBLE' WHERE @instalacion_nueva = 1
    UNION ALL
    SELECT 'Thafy', (SELECT id FROM razas WHERE nombre = 'Mestizo'), 2, 'ANIOS', 'MACHO', 'MEDIANO', 8.0, 'Amigable y tranquilo', 'Thafy es un gato amigable que busca una familia responsable que lo cuide.', '/Img/thafy.jpg', (SELECT id FROM categorias WHERE nombre = 'Adulto'), 'DISPONIBLE' WHERE @instalacion_nueva = 1; 

COMMIT;

SELECT CASE WHEN @instalacion_nueva = 1
    THEN 'Instalación nueva: datos iniciales cargados.'
    ELSE 'Base existente: no se insertaron datos de ejemplo.'
END AS resultado;
