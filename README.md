# 🎮 PixelOpina

Aplicación de escritorio para la gestión, calificación y reseña de videojuegos.

**Curso:** Ingeniería de Software (`CIB02`) — UNI - FIEE  
**Docente:** Ing. M.I.A. Homar Dávila Padilla  

---

## 👥 Integrantes

| Nombre | Código |
| :--- | :---: |
| Arisky Soto Lulo | `20231206H` |
| Franco Rafael Espinoza Alvarado | `20231183H` |
| Lindher Napoleón Cardenas Sánchez | `20232509D` |
| Margaret Anacristina Porras Cajahuaman | `20232707K` |
| Pablo David Vasquez de la Torre | `20240482D` |

---

## 🛠️ Tecnologías

* **Lenguaje:** Java (JDK 21)
* **Interfaz Gráfica:** JavaFX *(aplicación de escritorio)*
* **Arquitectura:** Patrón MVC (Modelo - Vista - Controlador) + DAO
* **Gestor de Dependencias:** Maven
* **Base de Datos:** Microsoft SQL Server (`mssql-jdbc`, uso de `PreparedStatement`)
* **IDE:** IntelliJ IDEA `[completar versión: Help > About]`

---

## 📌 Estado actual

- [x] Base de datos y datos de prueba
- [x] Conexión y DAO de usuarios, géneros y juegos
- [x] DAO de reseñas y comentarios, servicios
- [x] Interfaz JavaFX (login, registro, catálogo, ficha, administración)
- [x] Pruebas JUnit y empaquetado (`.jar`)

---

## 📂 Estructura del proyecto

```text
PixelOpina/
├── src/          # Código fuente de la aplicación (MVC, DAO, recursos y tests)
├── database/     # Script SQL de creación y población de la base de datos
├── db-backup/    # Respaldo (.bak) de la base de datos
└── docs/         # Documento de sustentación y diagramas de Visual Paradigm
Ejecutar la app: `mvn javafx:run` (o la clase `com.pixelopina.Launcher`).
Pruebas: `mvn test`. Empaquetar: `mvn clean package` y `java -jar target/PixelOpina.jar` (con `db.properties` junto al .jar).
Usuarios de prueba: `admin` / `Admin12345` y `ana_gamer` / `Prueba12345`.
Backup de la base de datos
Ruta: `db-backup/RESENAS_JUEGOS.bak` (pendiente: se genera con la versión final).
Las instrucciones de restauración están en `db-backup/README.md`.
