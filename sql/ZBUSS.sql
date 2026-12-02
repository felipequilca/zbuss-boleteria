/* =====================================================================
   ZBUSS SAC - Tablas para una base YA CREADA (ej. ZZBUSZZ)
   Para herramientas web / cuentas SIN permiso de CREATE DATABASE o CREATE LOGIN.
   No usa GO, ni USE, ni CREATE DATABASE, ni CREATE LOGIN.
   Pega TODO el script y ejecutalo una sola vez, sobre tu base.

   OJO: si las tablas ya existen se BORRAN y se vuelven a crear (los datos se pierden).
   ===================================================================== */

/* ---------- Borrar tablas anteriores (primero las que dependen de otras) ---------- */
IF OBJECT_ID('dbo.BOLETO',  'U') IS NOT NULL DROP TABLE dbo.BOLETO;
IF OBJECT_ID('dbo.RUTA',    'U') IS NOT NULL DROP TABLE dbo.RUTA;
IF OBJECT_ID('dbo.BUS',     'U') IS NOT NULL DROP TABLE dbo.BUS;
IF OBJECT_ID('dbo.CLIENTE', 'U') IS NOT NULL DROP TABLE dbo.CLIENTE;
IF OBJECT_ID('dbo.USUARIO', 'U') IS NOT NULL DROP TABLE dbo.USUARIO;

/* ---------- Tablas ---------- */
CREATE TABLE USUARIO (
    id             INT IDENTITY(1,1) CONSTRAINT PK_USUARIO PRIMARY KEY,
    nombre_usuario VARCHAR(30) NOT NULL CONSTRAINT UQ_USUARIO_NOMBRE UNIQUE,
    clave_hash     VARCHAR(64) NOT NULL,   -- SHA-256 de la clave (nunca la clave en texto)
    rol            VARCHAR(15) NOT NULL
        CONSTRAINT CK_USUARIO_ROL CHECK (rol IN ('ADMINISTRADOR', 'VENDEDOR'))
);

CREATE TABLE CLIENTE (
    id        INT IDENTITY(1,1) CONSTRAINT PK_CLIENTE PRIMARY KEY,
    nombres   VARCHAR(60) NOT NULL,
    apellidos VARCHAR(60) NOT NULL,
    dni       CHAR(8)     NOT NULL CONSTRAINT UQ_CLIENTE_DNI UNIQUE
        CONSTRAINT CK_CLIENTE_DNI CHECK (dni NOT LIKE '%[^0-9]%'),
    telefono  VARCHAR(9)  NULL
        CONSTRAINT CK_CLIENTE_TEL CHECK (telefono IS NULL OR (LEN(telefono) = 9 AND telefono NOT LIKE '%[^0-9]%'))
);

CREATE TABLE BUS (
    id        INT IDENTITY(1,1) CONSTRAINT PK_BUS PRIMARY KEY,
    placa     VARCHAR(10) NOT NULL CONSTRAINT UQ_BUS_PLACA UNIQUE,
    capacidad INT         NOT NULL CONSTRAINT CK_BUS_CAPACIDAD CHECK (capacidad BETWEEN 1 AND 60)
);

CREATE TABLE RUTA (
    id      INT IDENTITY(1,1) CONSTRAINT PK_RUTA PRIMARY KEY,
    origen  VARCHAR(40)   NOT NULL,
    destino VARCHAR(40)   NOT NULL,
    precio  DECIMAL(8,2)  NOT NULL CONSTRAINT CK_RUTA_PRECIO CHECK (precio > 0),
    id_bus  INT           NOT NULL CONSTRAINT FK_RUTA_BUS REFERENCES BUS(id),
    CONSTRAINT CK_RUTA_ORIGEN_DESTINO CHECK (origen <> destino)
);

CREATE TABLE BOLETO (
    id            INT IDENTITY(1,1) CONSTRAINT PK_BOLETO PRIMARY KEY,
    id_cliente    INT          NOT NULL CONSTRAINT FK_BOLETO_CLIENTE REFERENCES CLIENTE(id),
    id_ruta       INT          NOT NULL CONSTRAINT FK_BOLETO_RUTA    REFERENCES RUTA(id),
    id_usuario    INT          NOT NULL CONSTRAINT FK_BOLETO_USUARIO REFERENCES USUARIO(id), -- vendedor
    asiento       INT          NOT NULL CONSTRAINT CK_BOLETO_ASIENTO CHECK (asiento BETWEEN 1 AND 60),
    fecha_viaje   DATE         NOT NULL,
    hora_viaje    VARCHAR(8)   NOT NULL,
    metodo_pago   VARCHAR(15)  NOT NULL,
    precio_pagado DECIMAL(8,2) NOT NULL CONSTRAINT CK_BOLETO_PRECIO CHECK (precio_pagado >= 0),
    fecha_emision DATETIME2(0) NOT NULL,
    estado        VARCHAR(10)  NOT NULL
        CONSTRAINT CK_BOLETO_ESTADO CHECK (estado IN ('EMITIDO', 'CANCELADO'))
);

/* Un asiento no se puede vender dos veces para el mismo viaje
   (ruta + fecha + hora) mientras su boleto este EMITIDO.
   Un boleto CANCELADO libera el asiento. */
CREATE UNIQUE INDEX UX_BOLETO_ASIENTO_VIAJE
    ON BOLETO (id_ruta, fecha_viaje, hora_viaje, asiento)
    WHERE estado = 'EMITIDO';

/* ---------- Datos iniciales ---------- */
-- Claves: admin / 1234 y vendedor / 1234 (guardadas como hash SHA-256)
INSERT INTO USUARIO (nombre_usuario, clave_hash, rol) VALUES
 ('admin',    '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'ADMINISTRADOR'),
 ('vendedor', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'VENDEDOR');

INSERT INTO BUS (placa, capacidad) VALUES
 ('ZBS-101', 40),
 ('ZBS-102', 40),
 ('ZBS-103', 40);

INSERT INTO RUTA (origen, destino, precio, id_bus) VALUES
 ('HUACHO',   'LIMA',     10, 1),
 ('LIMA',     'HUACHO',   10, 2),
 ('LIMA',     'ICA',      25, 3),
 ('LIMA',     'TRUJILLO', 50, 1),
 ('BARRANCA', 'LIMA',     15, 2),
 ('LIMA',     'BARRANCA', 15, 3),
 ('HUARAL',   'LIMA',     12, 1),
 ('LIMA',     'HUARAL',   12, 2),
 ('LIMA',     'AREQUIPA', 80, 3),
 ('AREQUIPA', 'LIMA',     80, 1),
 ('LIMA',     'CUSCO',   100, 2),
 ('CUSCO',    'LIMA',    100, 3);
