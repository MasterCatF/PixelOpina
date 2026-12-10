PixelOpina
Aplicación de escritorio de reseñas y calificación de videojuegos.
Ingeniería de Software (CIB02), UNI - FIEE. Docente: Ing. M.I.A. Homar Dávila Padilla.
Integrantes
Nombre	Código
Arisky Soto Lulo	20231206H
Franco Rafael Espinoza Alvarado	20231183H
Lindher Napoleón Cardenas Sánchez	20232509D
Margaret Anacristina Porras Cajahuaman	20232707K
Pablo David Vasquez de la Torre	20240482D
Tecnologías
Java (JDK 21), JavaFX, patrón MVC, Maven, Microsoft SQL Server (mssql-jdbc, PreparedStatement).
IDE: IntelliJ IDEA [completar versión: Help > About].
Estado actual
[x] Base de datos y datos de prueba
[x] Conexión y DAO de usuarios, géneros y juegos
[x] DAO de reseñas y comentarios, servicios
[x] Interfaz JavaFX (login, registro, catálogo, ficha, administración)
[x] Pruebas JUnit y empaquetado (.jar)
Estructura
`src/`: código fuente
`database/`: script SQL
`db-backup/`: backup de la base de datos
`docs/`: documento de sustentación y diagramas de Visual Paradigm
Cómo ejecutar
Instalar JDK 21, SQL Server, SSMS e IntelliJ IDEA.
En SSMS, ejecutar `database/pixelopina_bd.sql`.
En SQL Server Configuration Manager, habilitar TCP/IP (puerto 1433) y reiniciar el servicio.
Activar la autenticación mixta y crear un login propio (cambiar la clave):
```sql
CREATE LOGIN pixelopina_app WITH PASSWORD = 'PON_TU_CLAVE';
GO
USE RESENAS_JUEGOS;
CREATE USER pixelopina_app FOR LOGIN pixelopina_app;
ALTER ROLE db_datareader ADD MEMBER pixelopina_app;
ALTER ROLE db_datawriter ADD MEMBER pixelopina_app;
```
Copiar `src/main/resources/db.properties.ejemplo` como `db.properties` y completar usuario y clave.
Abrir el proyecto en IntelliJ y ejecutar `com.pixelopina.util.PruebaConexion`.
Ejecutar la app: `mvn javafx:run` (o la clase `com.pixelopina.Launcher`).
Pruebas: `mvn test`. Empaquetar: `mvn clean package` y `java -jar target/PixelOpina.jar` (con `db.properties` junto al .jar).
Usuarios de prueba: `admin` / `Admin12345` y `ana_gamer` / `Prueba12345`.
Backup de la base de datos
Ruta: `db-backup/RESENAS_JUEGOS.bak` (pendiente: se genera con la versión final).
Las instrucciones de restauración están en `db-backup/README.md`.
