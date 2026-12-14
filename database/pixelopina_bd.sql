/* =====================================================================
   PixelOpina - Base de datos RESENAS_JUEGOS (Microsoft SQL Server 2019+)
   Ingeniería de Software (CIB02) - UNI FIEE
   Ejecutar completo en SSMS (F5). Es re-ejecutable: borra y recrea los objetos.
   Claves de prueba:  admin = Admin12345   |   demás usuarios = Prueba12345
   Contraseñas: PBKDF2-HMAC-SHA256, 120 000 iteraciones, sal de 16 bytes.
   ===================================================================== */
IF DB_ID('RESENAS_JUEGOS') IS NULL CREATE DATABASE RESENAS_JUEGOS;
GO
USE RESENAS_JUEGOS;
GO

/* ---------- Limpieza (orden inverso a las dependencias) ---------- */
DROP VIEW IF EXISTS V_JUEGO_RESUMEN;
DROP VIEW IF EXISTS V_ESTADISTICAS_GENERO;
DROP PROCEDURE IF EXISTS sp_ranking_juegos;
DROP PROCEDURE IF EXISTS sp_registrar_resena;
DROP TABLE IF EXISTS AUDITORIA;
DROP TABLE IF EXISTS COMENTARIO;
DROP TABLE IF EXISTS RESENA;
DROP TABLE IF EXISTS JUEGO_GENERO;
DROP TABLE IF EXISTS JUEGO;
DROP TABLE IF EXISTS GENERO;
DROP TABLE IF EXISTS CLASIFICACION_EDAD;
DROP TABLE IF EXISTS USUARIO;
GO

/* ---------- Tablas ---------- */
CREATE TABLE USUARIO (
    id_usuario     INT IDENTITY(1,1) PRIMARY KEY,
    nombre_usuario NVARCHAR(30)  NOT NULL UNIQUE,
    correo         NVARCHAR(100) NOT NULL UNIQUE,
    hash           CHAR(44)      NOT NULL,
    salt           CHAR(24)      NOT NULL,
    rol            VARCHAR(10)   NOT NULL DEFAULT 'USUARIO' CHECK (rol IN ('USUARIO','ADMIN')),
    rango_edad     VARCHAR(12)   NULL CHECK (rango_edad IN ('MENOR_13','13_17','18_24','25_34','35_MAS')),
    activo         BIT           NOT NULL DEFAULT 1,
    fecha_registro DATETIME2     NOT NULL DEFAULT SYSDATETIME()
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
    sentimiento  VARCHAR(10) NULL CHECK (sentimiento IN ('POSITIVO','NEUTRO','NEGATIVO')),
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
/* Bitácora de cambios: la llenan los triggers (trazabilidad para moderación) */
CREATE TABLE AUDITORIA (
    id_auditoria INT IDENTITY(1,1) PRIMARY KEY,
    tabla        VARCHAR(30)    NOT NULL,
    accion       VARCHAR(10)    NOT NULL,
    id_registro  INT            NOT NULL,
    detalle      NVARCHAR(400)  NULL,
    usuario_bd   NVARCHAR(128)  NOT NULL DEFAULT SUSER_SNAME(),
    fecha        DATETIME2      NOT NULL DEFAULT SYSDATETIME()
);
CREATE INDEX IX_RESENA_JUEGO ON RESENA(id_juego);
CREATE INDEX IX_RESENA_USUARIO ON RESENA(id_usuario);
CREATE INDEX IX_COMENTARIO_RESENA ON COMENTARIO(id_resena);
CREATE INDEX IX_JUEGO_TITULO ON JUEGO(titulo);
GO

/* ---------- Triggers de auditoría ---------- */
CREATE TRIGGER TR_RESENA_AUDITORIA ON RESENA AFTER UPDATE, DELETE AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO AUDITORIA (tabla, accion, id_registro, detalle)
    SELECT 'RESENA', CASE WHEN EXISTS (SELECT 1 FROM inserted) THEN 'UPDATE' ELSE 'DELETE' END,
           d.id_resena,
           CONCAT(N'usuario=', d.id_usuario, N' juego=', d.id_juego, N' nota=', d.calificacion, N' titulo=', d.titulo)
    FROM deleted d;
END;
GO
CREATE TRIGGER TR_JUEGO_AUDITORIA ON JUEGO AFTER DELETE AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO AUDITORIA (tabla, accion, id_registro, detalle)
    SELECT 'JUEGO', 'DELETE', d.id_juego, d.titulo FROM deleted d;
END;
GO

/* ---------- Vistas ---------- */
CREATE VIEW V_JUEGO_RESUMEN AS
SELECT j.id_juego, j.titulo,
       CAST(ISNULL(AVG(CAST(r.calificacion AS DECIMAL(4,2))), 0) AS DECIMAL(3,2)) AS promedio,
       COUNT(r.id_resena) AS total_resenas
FROM JUEGO j LEFT JOIN RESENA r ON r.id_juego = j.id_juego
GROUP BY j.id_juego, j.titulo;
GO
CREATE VIEW V_ESTADISTICAS_GENERO AS
SELECT g.nombre AS genero, COUNT(r.id_resena) AS total_resenas,
       CAST(AVG(CAST(r.calificacion AS DECIMAL(4,2))) AS DECIMAL(3,2)) AS promedio
FROM GENERO g
JOIN JUEGO_GENERO jg ON jg.id_genero = g.id_genero
LEFT JOIN RESENA r ON r.id_juego = jg.id_juego
GROUP BY g.nombre;
GO

/* ---------- Procedimientos almacenados ---------- */
/* Ranking con puntaje bayesiano (IMDb): WR = v/(v+m)*R + m/(v+m)*C */
CREATE PROCEDURE sp_ranking_juegos @minimo_confiable INT = 3, @top INT = 10 AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @C DECIMAL(5,3) = (SELECT ISNULL(AVG(CAST(calificacion AS DECIMAL(5,3))), 3) FROM RESENA);
    SELECT TOP (@top) v.id_juego, v.titulo, v.promedio, v.total_resenas,
           CAST(CASE WHEN v.total_resenas = 0 THEN 0 ELSE
                (v.total_resenas * 1.0 / (v.total_resenas + @minimo_confiable)) * v.promedio
              + (@minimo_confiable * 1.0 / (v.total_resenas + @minimo_confiable)) * @C END AS DECIMAL(4,3)) AS puntaje
    FROM V_JUEGO_RESUMEN v
    ORDER BY puntaje DESC;
END;
GO
/* Inserta o actualiza la reseña de un usuario sobre un juego (transacción) */
CREATE PROCEDURE sp_registrar_resena
    @id_usuario INT, @id_juego INT, @calificacion INT, @titulo NVARCHAR(100), @texto NVARCHAR(2000),
    @sentimiento VARCHAR(10) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    BEGIN TRY
        BEGIN TRANSACTION;
        IF EXISTS (SELECT 1 FROM RESENA WHERE id_usuario = @id_usuario AND id_juego = @id_juego)
            UPDATE RESENA SET calificacion = @calificacion, titulo = @titulo, texto = @texto,
                              sentimiento = @sentimiento, fecha = SYSDATETIME()
            WHERE id_usuario = @id_usuario AND id_juego = @id_juego;
        ELSE
            INSERT INTO RESENA (id_usuario, id_juego, calificacion, titulo, texto, sentimiento)
            VALUES (@id_usuario, @id_juego, @calificacion, @titulo, @texto, @sentimiento);
        COMMIT;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK;
        THROW;
    END CATCH
END;
GO

/* ---------- Datos de prueba ---------- */
INSERT INTO USUARIO (nombre_usuario, correo, hash, salt, rol, rango_edad) VALUES
(N'admin', N'admin@pixelopina.test', '5JkLV5weCqsuM1TF83ULez4/KHQMStdW3JJ7BL+bHvo=', '2VORi9s/0cUMGrDNWzWTNA==', 'ADMIN', NULL),
(N'ana_gamer', N'ana@pixelopina.test', '+XT2egjVyymHvpNXLWBIB2Jvwp09IjInePrW/RElQyY=', 't/pEiepc1RAoWbO8ArCpmQ==', 'USUARIO', '18_24'),
(N'luis_pro', N'luis@pixelopina.test', 'kssBZL0mNYSTU+kE0VTWBrA5Do4NRGQ3lMtx+JFN0PQ=', 'V3cNAcPFhbb27zCfeGASLw==', 'USUARIO', '25_34'),
(N'maria_rpg', N'maria@pixelopina.test', 'xZLj8ILWCDMsqTayewX6hC8sxRH1cZLRk0ryko7wLlg=', '++rIyBAljhcuuE068InqIw==', 'USUARIO', '18_24'),
(N'kevin13', N'kevin@pixelopina.test', 'NeGJlUpSy+bLBtEGw4miNLunX4UgdUCk+TH8SVAfZiQ=', 'eFuVLtx53Xra4TseCfPqKw==', 'USUARIO', '13_17'),
(N'sofia_play', N'sofia@pixelopina.test', 'YsmYwP1Itjx2QKROYqQ4SUB8z2eLyzisgRSIgUD8do8=', 'xW2/0dPi9A10e//mvU2R0Q==', 'USUARIO', '35_MAS');

INSERT INTO CLASIFICACION_EDAD (edad_minima) VALUES (3),(7),(12),(16),(18);

INSERT INTO GENERO (nombre) VALUES (N'Aventura'), (N'RPG'), (N'Carreras'), (N'Terror'), (N'Simulación'), (N'Acción'), (N'Estrategia'), (N'Deportes'), (N'Puzzle');

INSERT INTO JUEGO (id_clasificacion, titulo, descripcion, desarrollador, fecha_lanzamiento) VALUES
(3, N'Reino Perdido', N'Explora un reino olvidado lleno de ruinas, magia antigua y secretos.', N'Lumen Studio', '2023-03-14'),
(1, N'Turbo Circuito', N'Carreras arcade a toda velocidad en circuitos urbanos y neón.', N'Nitro Games', '2022-07-01'),
(4, N'Noche Hueca', N'Sobrevive hasta el amanecer en una casa que cambia cada noche.', N'Umbra Interactive', '2024-10-31'),
(1, N'Granja Feliz', N'Cuida tu propia granja, cultiva, cría animales y decora tu hogar.', N'Valle Verde', '2021-05-20'),
(3, N'Galaxia Rota', N'Comanda una flota estelar y reconstruye una federación dividida.', N'Orión Labs', '2024-02-09'),
(1, N'Gol de Oro', N'Fútbol arcade 5 contra 5 con torneos en línea.', N'Pampa Sports', '2023-09-15'),
(3, N'Crónicas de Ámbar', N'RPG por turnos con decisiones que cambian el final de la historia.', N'Lumen Studio', '2022-11-25'),
(2, N'Laberinto Cuántico', N'Rompecabezas de física donde cada sala tiene dos realidades.', N'Qubit Play', '2023-06-06'),
(5, N'Asedio Final', N'Acción táctica en tercera persona para defender la última ciudad.', N'Hierro Games', '2024-08-22'),
(1, N'Ciudad Sim 2', N'Diseña, gestiona y haz crecer una metrópolis sostenible.', N'Valle Verde', '2020-04-17'),
(5, N'Ecos del Abismo', N'Terror psicológico submarino con sonido binaural.', N'Umbra Interactive', '2025-01-30'),
(2, N'Rally Andino', N'Rally realista por los caminos de los Andes con clima dinámico.', N'Nitro Games', '2025-04-12');

INSERT INTO JUEGO_GENERO (id_juego, id_genero) VALUES (1,1), (1,2), (2,3), (3,4), (3,1), (4,5), (5,7), (5,6), (6,8), (7,2), (7,1), (8,9), (9,6), (9,7), (10,5), (10,7), (11,4), (12,3), (12,8);

INSERT INTO RESENA (id_usuario, id_juego, calificacion, titulo, texto, sentimiento, fecha) VALUES
(2, 1, 5, N'Gran historia', N'El mundo invita a explorar, la historia es increíble y la música es hermosa.', 'POSITIVO', DATEADD(DAY, -58, SYSDATETIME())),
(3, 1, 4, N'Muy recomendable', N'Buen juego, divertido y con un mapa enorme. Algunos jefes son algo repetitivos.', 'POSITIVO', DATEADD(DAY, -56, SYSDATETIME())),
(4, 1, 5, N'Obra maestra', N'Excelente diseño de niveles, me encantó cada rincón del reino.', 'POSITIVO', DATEADD(DAY, -54, SYSDATETIME())),
(2, 2, 3, N'Correcto', N'Es entretenido un rato pero se vuelve repetitivo después de unas horas.', 'NEUTRO', DATEADD(DAY, -52, SYSDATETIME())),
(5, 2, 5, N'Súper rápido', N'Me encanta la velocidad, es muy divertido jugar con amigos.', 'POSITIVO', DATEADD(DAY, -50, SYSDATETIME())),
(3, 3, 5, N'Terror del bueno', N'Excelente ambientación, da miedo de verdad y la historia atrapa.', 'POSITIVO', DATEADD(DAY, -48, SYSDATETIME())),
(6, 3, 2, N'No es para mí', N'Demasiado oscuro y confuso, me aburrió y los controles son malos.', 'NEGATIVO', DATEADD(DAY, -46, SYSDATETIME())),
(6, 4, 5, N'Relajante', N'Perfecto para descansar, es tranquilo, bonito y muy entretenido.', 'POSITIVO', DATEADD(DAY, -44, SYSDATETIME())),
(5, 4, 4, N'Bonito', N'Me gusta cuidar a los animales, es divertido aunque a veces lento.', 'POSITIVO', DATEADD(DAY, -42, SYSDATETIME())),
(3, 5, 4, N'Estrategia sólida', N'Batallas interesantes y buena profundidad, aunque el tutorial es pobre.', 'POSITIVO', DATEADD(DAY, -40, SYSDATETIME())),
(4, 5, 3, N'Le falta algo', N'La idea es buena pero el ritmo es lento y la interfaz es confusa.', 'NEGATIVO', DATEADD(DAY, -38, SYSDATETIME())),
(2, 6, 2, N'Decepcionante', N'Muchos errores en línea, lag constante y servidores terribles.', 'NEGATIVO', DATEADD(DAY, -36, SYSDATETIME())),
(5, 6, 4, N'Divertido', N'Partidas rápidas y divertidas, ideal para jugar en grupo.', 'POSITIVO', DATEADD(DAY, -34, SYSDATETIME())),
(4, 7, 5, N'El mejor RPG del año', N'Historia increíble, personajes memorables y decisiones que importan.', 'POSITIVO', DATEADD(DAY, -32, SYSDATETIME())),
(2, 7, 5, N'Imprescindible', N'Excelente, emocionante y muy bien escrito. Lo recomiendo totalmente.', 'POSITIVO', DATEADD(DAY, -30, SYSDATETIME())),
(3, 8, 4, N'Ingenioso', N'Puzzles creativos e inteligentes, algunos son muy difíciles.', 'POSITIVO', DATEADD(DAY, -28, SYSDATETIME())),
(3, 9, 1, N'Pésimo', N'Horrible optimización, se cierra todo el tiempo y es aburrido.', 'NEGATIVO', DATEADD(DAY, -26, SYSDATETIME())),
(6, 10, 5, N'Adictivo', N'Muy completo y adictivo, la mejor simulación de ciudades que he jugado.', 'POSITIVO', DATEADD(DAY, -24, SYSDATETIME())),
(4, 11, 4, N'Inquietante', N'Ambientación genial y un sonido impresionante, aunque es corto.', 'POSITIVO', DATEADD(DAY, -22, SYSDATETIME())),
(5, 12, 5, N'Paisajes hermosos', N'Los paisajes son hermosos y la conducción es excelente.', 'POSITIVO', DATEADD(DAY, -20, SYSDATETIME())),
(2, 12, 5, N'Me aburrió', N'Es aburrido y lento, no lo recomiendo.', 'NEGATIVO', DATEADD(DAY, -18, SYSDATETIME()));

INSERT INTO COMENTARIO (id_resena, id_usuario, texto) VALUES
(1, 3, N'Totalmente de acuerdo, la banda sonora es genial.'),
(1, 4, N'¿Cuántas horas te tomó terminarlo?'),
(6, 2, N'Lo jugué con audífonos y casi me da un infarto.'),
(12, 5, N'A mí me funcionó bien, quizá era tu conexión.'),
(14, 3, N'La mejor decisión del juego es la del capítulo final.'),
(21, 4, N'Tu nota no coincide con lo que escribiste');
GO

/* ---------- Verificación ---------- */
SELECT * FROM V_JUEGO_RESUMEN ORDER BY promedio DESC;
EXEC sp_ranking_juegos @top = 5;
