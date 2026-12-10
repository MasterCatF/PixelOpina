-- PixelOpina: base de datos (SQL Server). Ejecutar una sola vez en SSMS (F5).
IF DB_ID('RESENAS_JUEGOS') IS NULL CREATE DATABASE RESENAS_JUEGOS;
GO
USE RESENAS_JUEGOS;
GO
CREATE TABLE USUARIO (
    id_usuario     INT IDENTITY(1,1) PRIMARY KEY,
    nombre_usuario NVARCHAR(30)  NOT NULL UNIQUE,
    correo         NVARCHAR(100) NOT NULL UNIQUE,
    hash           CHAR(44)      NOT NULL,
    salt           CHAR(24)      NOT NULL,
    rol            VARCHAR(10)   NOT NULL DEFAULT 'USUARIO' CHECK (rol IN ('USUARIO','ADMIN')),
    rango_edad     VARCHAR(12)   NULL CHECK (rango_edad IN ('MENOR_13','13_17','18_24','25_34','35_MAS'))
);
CREATE TABLE CLASIFICACION_EDAD (
    id_clasificacion INT IDENTITY(1,1) PRIMARY KEY,
    edad_minima      INT NOT NULL UNIQUE CHECK (edad_minima IN (3,7,12,16,18))
);
CREATE TABLE GENERO (
    id_genero INT IDENTITY(1,1) PRIMARY KEY,
    nombre    NVARCHAR(40) NOT NULL UNIQUE
);
CREATE TABLE JUEGO (
    id_juego          INT IDENTITY(1,1) PRIMARY KEY,
    id_clasificacion  INT NOT NULL REFERENCES CLASIFICACION_EDAD(id_clasificacion),
    titulo            NVARCHAR(100) NOT NULL,
    descripcion       NVARCHAR(1000) NULL,
    desarrollador     NVARCHAR(100) NULL,
    fecha_lanzamiento DATE NULL,
    portada           NVARCHAR(260) NULL
);
CREATE TABLE JUEGO_GENERO (
    id_juego  INT NOT NULL REFERENCES JUEGO(id_juego) ON DELETE CASCADE,
    id_genero INT NOT NULL REFERENCES GENERO(id_genero),
    PRIMARY KEY (id_juego, id_genero)
);
CREATE TABLE RESENA (
    id_resena    INT IDENTITY(1,1) PRIMARY KEY,
    id_usuario   INT NOT NULL REFERENCES USUARIO(id_usuario),
    id_juego     INT NOT NULL REFERENCES JUEGO(id_juego) ON DELETE CASCADE,
    calificacion INT NOT NULL CHECK (calificacion BETWEEN 1 AND 5),
    titulo       NVARCHAR(100) NOT NULL,
    texto        NVARCHAR(2000) NOT NULL,
    fecha        DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT UQ_RESENA_USUARIO_JUEGO UNIQUE (id_usuario, id_juego)
);
CREATE TABLE COMENTARIO (
    id_comentario INT IDENTITY(1,1) PRIMARY KEY,
    id_resena     INT NOT NULL REFERENCES RESENA(id_resena) ON DELETE CASCADE,
    id_usuario    INT NOT NULL REFERENCES USUARIO(id_usuario),
    texto         NVARCHAR(500) NOT NULL,
    fecha         DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX IX_RESENA_JUEGO ON RESENA(id_juego);
CREATE INDEX IX_COMENTARIO_RESENA ON COMENTARIO(id_resena);
GO
CREATE VIEW V_JUEGO_RESUMEN AS
SELECT j.id_juego, j.titulo,
       CAST(ISNULL(AVG(CAST(r.calificacion AS DECIMAL(4,2))), 0) AS DECIMAL(3,2)) AS promedio,
       COUNT(r.id_resena) AS total_resenas
FROM JUEGO j LEFT JOIN RESENA r ON r.id_juego = j.id_juego
GROUP BY j.id_juego, j.titulo;
GO
-- Datos de prueba (claves: admin = Admin12345, ana_gamer = Prueba12345)
INSERT INTO USUARIO (nombre_usuario, correo, hash, salt, rol, rango_edad) VALUES
('admin','admin@pixelopina.test','3o+aZvEKqZNqXNA+R57LF+TLLPhsWW6C+yx40sd65kI=','ypeBEsobvcr6wjGzmiPcTQ==','ADMIN',NULL),
('ana_gamer','ana@pixelopina.test','JAh421go0UvUFq9R8iNrUj2UagqQh0s7L5VkgPHH4m0=','PiPoFgA5WUoziU9lZOGxNA==','USUARIO','18_24');
INSERT INTO CLASIFICACION_EDAD (edad_minima) VALUES (3),(7),(12),(16),(18);
INSERT INTO GENERO (nombre) VALUES (N'Aventura'),(N'RPG'),(N'Carreras'),(N'Terror'),(N'Simulación');
INSERT INTO JUEGO (id_clasificacion, titulo, descripcion) VALUES
(3,N'Reino Perdido',N'Explora un reino olvidado.'),
(1,N'Turbo Circuito',N'Carreras arcade.'),
(4,N'Noche Hueca',N'Sobrevive hasta el amanecer.'),
(1,N'Granja Feliz',N'Cuida tu propia granja.');
INSERT INTO JUEGO_GENERO VALUES (1,1),(1,2),(2,3),(3,4),(4,5);
INSERT INTO RESENA (id_usuario, id_juego, calificacion, titulo, texto) VALUES
(2,1,5,N'Gran historia',N'El mundo invita a explorar.');
GO
SELECT * FROM V_JUEGO_RESUMEN;
