-- Strimex: base de datos del recomendador de películas y series
-- Se ejecuta en MySQL 8 (Workbench). Strimex también la crea solo la primera vez que se abre.

DROP DATABASE IF EXISTS strimex;
CREATE DATABASE strimex CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci;
USE strimex;

-- Cuentas: solo usuario y contraseña
CREATE TABLE tb_cliente (
  id                 INT AUTO_INCREMENT PRIMARY KEY,
  usuario            VARCHAR(20)  NOT NULL,
  contrasena_cifrada VARCHAR(200) NOT NULL,
  fallos_login       TINYINT UNSIGNED NOT NULL DEFAULT 0,
  bloqueos           TINYINT UNSIGNED NOT NULL DEFAULT 0,
  bloqueo_fin        DATETIME     NULL,
  fecha_alta         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_cliente_usuario UNIQUE (usuario),
  CONSTRAINT ck_cliente_usuario CHECK (REGEXP_LIKE(usuario, '^[A-Za-z0-9]{4,20}$', 'c'))
);

-- Perfiles de cada cuenta; foto y fondo guardan la ruta de la imagen subida
CREATE TABLE tb_cuenta_perfil (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  id_cliente  INT          NOT NULL,
  nombre      VARCHAR(15)  NOT NULL,
  avatar      VARCHAR(10)  NOT NULL,
  color       VARCHAR(10)  NOT NULL,
  foto        VARCHAR(120) NULL,
  fondo       VARCHAR(120) NULL,
  infantil    BOOLEAN      NOT NULL DEFAULT FALSE,
  idioma      VARCHAR(15)  NOT NULL DEFAULT 'Español',
  fecha_alta  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_perfil_en_cuenta UNIQUE (id_cliente, nombre),
  CONSTRAINT fk_perfil_cliente FOREIGN KEY (id_cliente) REFERENCES tb_cliente(id) ON DELETE CASCADE
);

CREATE TABLE tb_genero (
  id     INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE tb_perfil_genero (
  id_perfil INT NOT NULL,
  id_genero INT NOT NULL,
  PRIMARY KEY (id_perfil, id_genero),
  CONSTRAINT fk_pg_perfil FOREIGN KEY (id_perfil) REFERENCES tb_cuenta_perfil(id) ON DELETE CASCADE,
  CONSTRAINT fk_pg_genero FOREIGN KEY (id_genero) REFERENCES tb_genero(id)
);

-- Catálogo de películas y series
CREATE TABLE tb_titulo (
  id               INT PRIMARY KEY,
  titulo           VARCHAR(80)  NOT NULL UNIQUE,
  anio             SMALLINT     NOT NULL,
  tipo             ENUM('Película','Serie') NOT NULL,
  minutos_duracion SMALLINT     NOT NULL,
  clasificacion    VARCHAR(4)   NOT NULL,
  descripcion      VARCHAR(400) NOT NULL,
  portada          VARCHAR(60),
  trailer          VARCHAR(20),
  idioma_trailer   CHAR(2),
  CONSTRAINT ck_titulo_anio CHECK (anio BETWEEN 2025 AND 2026)
);

CREATE TABLE tb_titulo_genero (
  id_titulo INT NOT NULL,
  id_genero INT NOT NULL,
  orden     TINYINT NOT NULL,
  PRIMARY KEY (id_titulo, id_genero),
  CONSTRAINT fk_tg_titulo FOREIGN KEY (id_titulo) REFERENCES tb_titulo(id) ON DELETE CASCADE,
  CONSTRAINT fk_tg_genero FOREIGN KEY (id_genero) REFERENCES tb_genero(id)
);

CREATE TABLE tb_plataforma (
  id     INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(30)  NOT NULL UNIQUE,
  enlace VARCHAR(120) NOT NULL,
  color  VARCHAR(10)  NOT NULL
);

CREATE TABLE tb_titulo_plataforma (
  id_titulo     INT NOT NULL,
  id_plataforma INT NOT NULL,
  PRIMARY KEY (id_titulo, id_plataforma),
  CONSTRAINT fk_tp_titulo FOREIGN KEY (id_titulo) REFERENCES tb_titulo(id) ON DELETE CASCADE,
  CONSTRAINT fk_tp_plataforma FOREIGN KEY (id_plataforma) REFERENCES tb_plataforma(id)
);

-- Lo que hace cada perfil
CREATE TABLE tb_reproduccion (
  id_perfil   INT NOT NULL,
  id_titulo   INT NOT NULL,
  minutos     SMALLINT NOT NULL DEFAULT 0,
  fecha_visto DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_perfil, id_titulo),
  CONSTRAINT fk_rep_perfil FOREIGN KEY (id_perfil) REFERENCES tb_cuenta_perfil(id) ON DELETE CASCADE,
  CONSTRAINT fk_rep_titulo FOREIGN KEY (id_titulo) REFERENCES tb_titulo(id) ON DELETE CASCADE
);

CREATE TABLE tb_puntaje (
  id_perfil INT NOT NULL,
  id_titulo INT NOT NULL,
  estrellas TINYINT NOT NULL,
  fecha     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_perfil, id_titulo),
  CONSTRAINT ck_puntaje_estrellas CHECK (estrellas BETWEEN 1 AND 5),
  CONSTRAINT fk_pun_perfil FOREIGN KEY (id_perfil) REFERENCES tb_cuenta_perfil(id) ON DELETE CASCADE,
  CONSTRAINT fk_pun_titulo FOREIGN KEY (id_titulo) REFERENCES tb_titulo(id) ON DELETE CASCADE
);

CREATE TABLE tb_opinion (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  id_perfil INT NOT NULL,
  id_titulo INT NOT NULL,
  texto     VARCHAR(300) NOT NULL,
  fecha     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_opinion_largo CHECK (CHAR_LENGTH(texto) BETWEEN 10 AND 300),
  CONSTRAINT fk_op_perfil FOREIGN KEY (id_perfil) REFERENCES tb_cuenta_perfil(id) ON DELETE CASCADE,
  CONSTRAINT fk_op_titulo FOREIGN KEY (id_titulo) REFERENCES tb_titulo(id) ON DELETE CASCADE
);

CREATE TABLE tb_favoritos (
  id_perfil      INT NOT NULL,
  id_titulo      INT NOT NULL,
  fecha_agregado DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_perfil, id_titulo),
  CONSTRAINT fk_fav_perfil FOREIGN KEY (id_perfil) REFERENCES tb_cuenta_perfil(id) ON DELETE CASCADE,
  CONSTRAINT fk_fav_titulo FOREIGN KEY (id_titulo) REFERENCES tb_titulo(id) ON DELETE CASCADE
);

CREATE TABLE tb_encuesta (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  id_perfil    INT NOT NULL,
  satisfaccion TINYINT NOT NULL,
  acierto      TINYINT NOT NULL,
  facilidad    TINYINT NOT NULL,
  recomendaria BOOLEAN NOT NULL,
  comentario   VARCHAR(200),
  fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_encuesta_notas CHECK (satisfaccion BETWEEN 1 AND 5 AND acierto BETWEEN 1 AND 5 AND facilidad BETWEEN 1 AND 5),
  CONSTRAINT fk_enc_perfil FOREIGN KEY (id_perfil) REFERENCES tb_cuenta_perfil(id) ON DELETE CASCADE
);

-- Último resultado de la prueba «lo último que vio» (en JSON) y la firma de los datos usados
CREATE TABLE tb_resultado_prueba (
  id    INT PRIMARY KEY,
  firma VARCHAR(60) NOT NULL,
  datos MEDIUMTEXT NOT NULL
);

CREATE INDEX ix_puntaje_titulo ON tb_puntaje (id_titulo);
CREATE INDEX ix_opinion_titulo ON tb_opinion (id_titulo, fecha);
