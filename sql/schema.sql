-- =====================================================================
--  Trazabilidad Rico — Base de datos MySQL (ejecutar completo en Workbench)
-- =====================================================================
CREATE DATABASE IF NOT EXISTS trazabilidad_rico CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE trazabilidad_rico;

DROP TABLE IF EXISTS despacho_detalle;
DROP TABLE IF EXISTS despacho;
DROP TABLE IF EXISTS lote_origen;
DROP TABLE IF EXISTS lote;
DROP TABLE IF EXISTS movimiento;
DROP TABLE IF EXISTS secuencia;
DROP TABLE IF EXISTS configuracion;
DROP TABLE IF EXISTS producto;
DROP TABLE IF EXISTS usuario;

CREATE TABLE usuario (
  usuario       VARCHAR(30) PRIMARY KEY,
  password_hash CHAR(64)    NOT NULL,                 -- SHA-256 en hexadecimal
  nombre        VARCHAR(60) NOT NULL,
  perfil        ENUM('Obrero','Operador','Super Usuario') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE producto (
  codigo    VARCHAR(10) PRIMARY KEY,
  nombre    VARCHAR(80) NOT NULL UNIQUE,
  categoria VARCHAR(30) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE configuracion (
  clave VARCHAR(30) PRIMARY KEY,                      -- dias_Graneles, dias_Rebanados, margen
  valor INT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE secuencia (
  nombre CHAR(1) PRIMARY KEY,                         -- G, R, D
  valor  INT NOT NULL                                 -- siguiente número a usar
) ENGINE=InnoDB;

CREATE TABLE lote (
  id         VARCHAR(10) PRIMARY KEY,                 -- G-0001 / R-0001
  camara     ENUM('Graneles','Rebanados') NOT NULL,
  producto   VARCHAR(80) NOT NULL,
  categoria  VARCHAR(30) NOT NULL,
  bandejas   INT NOT NULL CHECK (bandejas > 0),
  saldo      INT NOT NULL CHECK (saldo >= 0),
  ms         BIGINT NOT NULL,                         -- fecha de entrada (epoch ms)
  fecha_prod DATE NOT NULL,
  inspeccion ENUM('Conforme','Observado') NOT NULL DEFAULT 'Conforme',
  baja       TINYINT(1) NOT NULL DEFAULT 0,
  motivo     VARCHAR(200) NULL,
  INDEX idx_lote_camara_producto (camara, producto)
) ENGINE=InnoDB;

CREATE TABLE lote_origen (                            -- de qué lotes de Graneles salió un Rebanado
  id_rebanado VARCHAR(10) NOT NULL,
  id_granel   VARCHAR(10) NOT NULL,
  cantidad    INT NOT NULL,
  PRIMARY KEY (id_rebanado, id_granel),
  FOREIGN KEY (id_rebanado) REFERENCES lote(id),
  FOREIGN KEY (id_granel)   REFERENCES lote(id)
) ENGINE=InnoDB;

CREATE TABLE despacho (
  id       VARCHAR(10) PRIMARY KEY,                   -- D-0001
  ms       BIGINT NOT NULL,
  camara   ENUM('Graneles','Rebanados') NOT NULL,
  producto VARCHAR(80) NOT NULL,
  usuario  VARCHAR(60) NOT NULL,
  perfil   VARCHAR(20) NOT NULL,
  cantidad INT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE despacho_detalle (
  id_despacho VARCHAR(10) NOT NULL,
  id_lote     VARCHAR(10) NOT NULL,
  cantidad    INT NOT NULL,
  PRIMARY KEY (id_despacho, id_lote),
  FOREIGN KEY (id_despacho) REFERENCES despacho(id),
  FOREIGN KEY (id_lote)     REFERENCES lote(id)
) ENGINE=InnoDB;

CREATE TABLE movimiento (                             -- auditoría
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  ms      BIGINT NOT NULL,
  usuario VARCHAR(60) NOT NULL,
  perfil  VARCHAR(20) NOT NULL,
  accion  VARCHAR(40) NOT NULL,
  detalle VARCHAR(400) NOT NULL
) ENGINE=InnoDB;

-- ===================== DATOS INICIALES =====================
-- Contraseña de los 3 usuarios: 123456  (SHA-256)
INSERT INTO usuario VALUES
 ('admin',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'Administrador', 'Super Usuario'),
 ('operador', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'Juan Operador', 'Operador'),
 ('obrero',   '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'Pedro Obrero',  'Obrero');

INSERT INTO producto VALUES
 ('JAM-01','Jamonada Especial','Jamonadas'), ('JAM-02','Jamonada de Pavo','Jamonadas'),
 ('QUE-01','Queso Edam','Queso'),            ('QUE-02','Queso Mozzarella','Queso'),
 ('JMN-01','Jamon Inglés','Jamon'),          ('JMN-02','Jamon Ahumado','Jamon'),
 ('ESP-01','Pastrami','Especiales'),         ('TOC-01','Tocino Ahumado','Tocino');

INSERT INTO configuracion VALUES ('dias_Graneles',7), ('dias_Rebanados',1), ('margen',12);
INSERT INTO secuencia VALUES ('G',5), ('R',3), ('D',1);

SET @ahora = UNIX_TIMESTAMP() * 1000;
INSERT INTO lote (id,camara,producto,categoria,bandejas,saldo,ms,fecha_prod,inspeccion) VALUES
 ('G-0001','Graneles', 'Jamonada Especial','Jamonadas',200,200,@ahora-96*3600000,CURDATE()-INTERVAL 4 DAY,'Conforme'),
 ('G-0002','Graneles', 'Jamonada Especial','Jamonadas',150,150,@ahora-24*3600000,CURDATE()-INTERVAL 1 DAY,'Conforme'),
 ('G-0003','Graneles', 'Queso Edam',       'Queso',     120,120,@ahora-48*3600000,CURDATE()-INTERVAL 2 DAY,'Conforme'),
 ('G-0004','Graneles', 'Jamon Inglés',     'Jamon',     100,100,@ahora-10*3600000,CURDATE()-INTERVAL 1 DAY,'Observado'),
 ('R-0001','Rebanados','Jamonada Especial','Jamonadas', 50, 50,@ahora-5*3600000, CURDATE()-INTERVAL 1 DAY,'Conforme'),
 ('R-0002','Rebanados','Queso Edam',       'Queso',      40, 40,@ahora-14*3600000,CURDATE()-INTERVAL 1 DAY,'Conforme');
