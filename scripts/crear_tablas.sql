-- =====================================================================
-- Sistema para Taller Mecánico - Script de creación de tablas (MySQL 8)
-- Basado en: Diagrama Físico (modelo relacional)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS taller_mecanico
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE taller_mecanico;

-- Orden de eliminación inverso a las dependencias (útil para re-ejecutar)
DROP TABLE IF EXISTS cotizacion;
DROP TABLE IF EXISTS pago;
DROP TABLE IF EXISTS detalle_repuesto;
DROP TABLE IF EXISTS detalle_servicio;
DROP TABLE IF EXISTS historial_estado;
DROP TABLE IF EXISTS orden_servicio;
DROP TABLE IF EXISTS vehiculo;
DROP TABLE IF EXISTS cliente;
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS repuesto;
DROP TABLE IF EXISTS servicio;
DROP TABLE IF EXISTS rol;

-- ---------------------------------------------------------------------
-- rol
-- ---------------------------------------------------------------------
CREATE TABLE rol (
    id      INT AUTO_INCREMENT NOT NULL,
    nombre  VARCHAR(30) NOT NULL,
    CONSTRAINT pk_rol PRIMARY KEY (id),
    CONSTRAINT uk_rol_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- usuario                      (rol 1 ── tiene ──< N usuario)
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id             BIGINT AUTO_INCREMENT NOT NULL,
    rol_id         INT NOT NULL,
    nombre         VARCHAR(100) NOT NULL,
    correo         VARCHAR(120) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    activo         BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT uk_usuario_correo UNIQUE (correo),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES rol (id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- cliente
-- ---------------------------------------------------------------------
CREATE TABLE cliente (
    id               BIGINT AUTO_INCREMENT NOT NULL,
    tipo_documento   VARCHAR(10) NOT NULL,
    numero_documento VARCHAR(15) NOT NULL,
    nombres          VARCHAR(120) NOT NULL,
    telefono         VARCHAR(15) NOT NULL,
    correo           VARCHAR(120) NULL,
    direccion        VARCHAR(200) NULL,
    creado_en        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_cliente PRIMARY KEY (id),
    CONSTRAINT uk_cliente_numero_documento UNIQUE (numero_documento)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- vehiculo                     (cliente 1 ── posee ──< N vehiculo)
-- ---------------------------------------------------------------------
CREATE TABLE vehiculo (
    id           BIGINT AUTO_INCREMENT NOT NULL,
    cliente_id   BIGINT NOT NULL,
    placa        VARCHAR(10) NOT NULL,
    marca        VARCHAR(40) NOT NULL,
    modelo       VARCHAR(40) NOT NULL,
    anio         SMALLINT NULL,
    color        VARCHAR(30) NULL,
    combustible  VARCHAR(20) NULL,
    CONSTRAINT pk_vehiculo PRIMARY KEY (id),
    CONSTRAINT uk_vehiculo_placa UNIQUE (placa),
    CONSTRAINT fk_vehiculo_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- servicio
-- ---------------------------------------------------------------------
CREATE TABLE servicio (
    id           INT AUTO_INCREMENT NOT NULL,
    nombre       VARCHAR(100) NOT NULL,
    descripcion  VARCHAR(200) NULL,
    precio_base  NUMERIC(10,2) NOT NULL,
    activo       BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_servicio PRIMARY KEY (id),
    CONSTRAINT uk_servicio_nombre UNIQUE (nombre),
    CONSTRAINT ck_servicio_precio_base CHECK (precio_base >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- repuesto
-- ---------------------------------------------------------------------
CREATE TABLE repuesto (
    id            BIGINT AUTO_INCREMENT NOT NULL,
    codigo        VARCHAR(20) NOT NULL,
    nombre        VARCHAR(120) NOT NULL,
    categoria     VARCHAR(50) NULL,
    stock         INT NOT NULL DEFAULT 0,
    stock_minimo  INT NOT NULL DEFAULT 0,
    precio_venta  NUMERIC(10,2) NOT NULL,
    activo        BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_repuesto PRIMARY KEY (id),
    CONSTRAINT uk_repuesto_codigo UNIQUE (codigo),
    CONSTRAINT ck_repuesto_stock CHECK (stock >= 0),
    CONSTRAINT ck_repuesto_stock_minimo CHECK (stock_minimo >= 0),
    CONSTRAINT ck_repuesto_precio_venta CHECK (precio_venta >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- orden_servicio               (vehiculo 1 ── recibe ──< N orden_servicio)
--                              (usuario/mecánico 1 ── repara ──< N orden_servicio)
-- ---------------------------------------------------------------------
CREATE TABLE orden_servicio (
    id                   BIGINT AUTO_INCREMENT NOT NULL,
    codigo               VARCHAR(15) NOT NULL,
    vehiculo_id          BIGINT NOT NULL,
    mecanico_id          BIGINT NOT NULL,
    fecha_ingreso        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    kilometraje          INT NOT NULL,
    falla_reportada      VARCHAR(500) NOT NULL,
    diagnostico          VARCHAR(500) NULL,
    trabajos_realizados  VARCHAR(500) NULL,
    prioridad            VARCHAR(10) NOT NULL,
    estado               VARCHAR(15) NOT NULL,
    fecha_entrega_est    DATE NULL,
    fecha_entrega        TIMESTAMP NULL,
    total                NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT pk_orden_servicio PRIMARY KEY (id),
    CONSTRAINT uk_orden_servicio_codigo UNIQUE (codigo),
    CONSTRAINT fk_orden_vehiculo FOREIGN KEY (vehiculo_id) REFERENCES vehiculo (id),
    CONSTRAINT fk_orden_mecanico FOREIGN KEY (mecanico_id) REFERENCES usuario (id),
    CONSTRAINT ck_orden_kilometraje CHECK (kilometraje >= 0),
    CONSTRAINT ck_orden_total CHECK (total >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- historial_estado             (orden_servicio 1 ── registra ──< N)
--                              (usuario 1 ── realiza ──< N)
-- ---------------------------------------------------------------------
CREATE TABLE historial_estado (
    id          BIGINT AUTO_INCREMENT NOT NULL,
    orden_id    BIGINT NOT NULL,
    usuario_id  BIGINT NOT NULL,
    estado      VARCHAR(15) NOT NULL,
    fecha       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    comentario  VARCHAR(200) NULL,
    CONSTRAINT pk_historial_estado PRIMARY KEY (id),
    CONSTRAINT fk_historial_orden FOREIGN KEY (orden_id) REFERENCES orden_servicio (id),
    CONSTRAINT fk_historial_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- detalle_servicio             (orden_servicio 1 ── incluye ──< N)
--                              (servicio 1 ── se aplica ──< N)
-- ---------------------------------------------------------------------
CREATE TABLE detalle_servicio (
    id           BIGINT AUTO_INCREMENT NOT NULL,
    orden_id     BIGINT NOT NULL,
    servicio_id  INT NOT NULL,
    cantidad     SMALLINT NOT NULL DEFAULT 1,
    precio       NUMERIC(10,2) NOT NULL,
    CONSTRAINT pk_detalle_servicio PRIMARY KEY (id),
    CONSTRAINT fk_detserv_orden FOREIGN KEY (orden_id) REFERENCES orden_servicio (id),
    CONSTRAINT fk_detserv_servicio FOREIGN KEY (servicio_id) REFERENCES servicio (id),
    CONSTRAINT ck_detserv_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_detserv_precio CHECK (precio >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- detalle_repuesto             (orden_servicio 1 ── usa ──< N)
--                              (repuesto 1 ── se usa ──< N)
-- ---------------------------------------------------------------------
CREATE TABLE detalle_repuesto (
    id               BIGINT AUTO_INCREMENT NOT NULL,
    orden_id         BIGINT NOT NULL,
    repuesto_id      BIGINT NOT NULL,
    cantidad         INT NOT NULL DEFAULT 1,
    precio_unitario  NUMERIC(10,2) NOT NULL,
    CONSTRAINT pk_detalle_repuesto PRIMARY KEY (id),
    CONSTRAINT fk_detrep_orden FOREIGN KEY (orden_id) REFERENCES orden_servicio (id),
    CONSTRAINT fk_detrep_repuesto FOREIGN KEY (repuesto_id) REFERENCES repuesto (id),
    CONSTRAINT ck_detrep_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_detrep_precio_unitario CHECK (precio_unitario >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- pago                         (orden_servicio 1 ── cobra ──< N pago)
-- ---------------------------------------------------------------------
CREATE TABLE pago (
    id          BIGINT AUTO_INCREMENT NOT NULL,
    orden_id    BIGINT NOT NULL,
    usuario_id  BIGINT NOT NULL,          -- usuario que registró el pago
    monto       NUMERIC(10,2) NOT NULL,
    medio_pago  VARCHAR(20) NOT NULL,
    fecha       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    referencia  VARCHAR(50) NULL,
    CONSTRAINT pk_pago PRIMARY KEY (id),
    CONSTRAINT fk_pago_orden FOREIGN KEY (orden_id) REFERENCES orden_servicio (id),
    CONSTRAINT fk_pago_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_pago_monto CHECK (monto > 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- cotizacion                   (orden_servicio 1 ── tiene ──< N cotizacion)
-- ---------------------------------------------------------------------
CREATE TABLE cotizacion (
    id              BIGINT AUTO_INCREMENT NOT NULL,
    orden_id        BIGINT NOT NULL,
    monto           NUMERIC(10,2) NOT NULL,
    estado          VARCHAR(15) NOT NULL,
    fecha_emision   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_respuesta TIMESTAMP NULL,       -- fecha y hora de la aprobación o rechazo
    usuario_id      BIGINT NULL,          -- usuario que registró la respuesta del cliente
    medio_respuesta VARCHAR(20) NULL,     -- medio de la aprobación: PRESENCIAL, TELEFONO, WHATSAPP, CORREO...
    CONSTRAINT pk_cotizacion PRIMARY KEY (id),
    CONSTRAINT fk_cotizacion_orden FOREIGN KEY (orden_id) REFERENCES orden_servicio (id),
    CONSTRAINT fk_cotizacion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_cotizacion_monto CHECK (monto >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Índices adicionales para las claves foráneas más consultadas
-- (InnoDB ya crea índices automáticos para cada FK; estos cubren
--  búsquedas por estado/fecha frecuentes en un taller)
-- ---------------------------------------------------------------------
CREATE INDEX idx_orden_estado        ON orden_servicio (estado);
CREATE INDEX idx_orden_fecha_ingreso ON orden_servicio (fecha_ingreso);
