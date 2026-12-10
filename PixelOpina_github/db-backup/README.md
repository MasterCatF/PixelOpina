# Backup de la base de datos
Archivo: `RESENAS_JUEGOS.bak` (pendiente de la versión final).

## Restaurar
En SSMS: clic derecho en Bases de datos > Restaurar base de datos > Dispositivo > elegir el .bak.

Si el equipo ya tiene el login `pixelopina_app` (ver README principal), vincularlo con la base restaurada:
```sql
USE RESENAS_JUEGOS;
ALTER USER pixelopina_app WITH LOGIN = pixelopina_app;
```
