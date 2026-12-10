# PixelOpina

Aplicación de escritorio de reseñas y calificación de videojuegos.
Ingeniería de Software (CIB02), UNI - FIEE. Docente: Ing. M.I.A. Homar Dávila Padilla.

## Integrantes
| Nombre | Código |
|---|---|
| Arisky Soto Lulo | 20231206H |
| Franco Rafael Espinoza Alvarado | 20231183H |
| Lindher Napoleón Cardenas Sánchez | 20232509D |
| Margaret Anacristina Porras Cajahuaman | 20232707K |
| Pablo David Vasquez de la Torre | 20240482D |

## Tecnologías
Java (JDK 21), JavaFX, patrón MVC, Maven, Microsoft SQL Server (mssql-jdbc, PreparedStatement).
IDE: IntelliJ IDEA [completar versión: Help > About].

## Estado actual
- [x] Base de datos y datos de prueba
- [x] Conexión y DAO de usuarios, géneros y juegos
- [ ] DAO de reseñas y comentarios, servicios
- [ ] Interfaz JavaFX
- [ ] Pruebas y empaquetado

## Estructura
- `src/`: código fuente
- `database/`: script SQL
- `db-backup/`: backup de la base de datos
- `docs/`: documento de sustentación y diagramas de Visual Paradigm

## Cómo ejecutar
1. Instalar JDK 21, SQL Server, SSMS e IntelliJ IDEA.
2. En SSMS, ejecutar `database/pixelopina_bd.sql`.
3. En SQL Server Configuration Manager, habilitar TCP/IP (puerto 1433) y reiniciar el servicio.
4. Activar la autenticación mixta y crear un login propio (cambiar la clave):
```sql
CREATE LOGIN pixelopina_app WITH PASSWORD = 'PON_TU_CLAVE';
GO
USE RESENAS_JUEGOS;
CREATE USER pixelopina_app FOR LOGIN pixelopina_app;
ALTER ROLE db_datareader ADD MEMBER pixelopina_app;
ALTER ROLE db_datawriter ADD MEMBER pixelopina_app;
```
5. Copiar `src/main/resources/db.properties.ejemplo` como `db.properties` y completar usuario y clave.
6. Abrir el proyecto en IntelliJ y ejecutar `PruebaConexion`.

## Backup de la base de datos
Ruta: `db-backup/RESENAS_JUEGOS.bak` (pendiente: se genera con la versión final).
Las instrucciones de restauración están en `db-backup/README.md`.
