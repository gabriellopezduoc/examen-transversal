# Base de datos local

## Preparar el esquema

`schema.sql` es el esquema canónico de AnalogLab. Crea la base `analoglab` y las siete tablas del modelo aprobado. `seed.sql` agrega los servicios iniciales y puede ejecutarse más de una vez.

En MySQL Workbench, abre y ejecuta primero `database/schema.sql`; luego ejecuta `database/seed.sql`. Verifica que `pedido` incluya `id_cliente` e `id_material` y que `material_fotografico` no dependa de `id_pedido`.

## Configuración de la aplicación

La aplicación lee primero variables de entorno y, si no existen, un `.env` local en la carpeta raíz. Usa `.env.example` como referencia y configura:

- `ANALOGLAB_DB_URL=jdbc:mysql://localhost:3306/analoglab`
- `ANALOGLAB_DB_USER`
- `ANALOGLAB_DB_PASSWORD`

`.env` está excluido de Git; no agregues credenciales reales al repositorio.

## Precaución con bases anteriores

El esquema antiguo relacionaba `material_fotografico.id_pedido` con `pedido`. El modelo aprobado y los DAO actuales usan la relación inversa: `pedido.id_material`, único para asegurar que un rollo pertenezca a un solo pedido.

`CREATE TABLE IF NOT EXISTS` **no migra** una tabla existente. No ejecutes el nuevo esquema sobre una base antigua esperando que corrija sus columnas, y no elimines ni recrees una base que contenga datos importantes. Haz respaldo y confirma la estructura antes de migrar; si necesitas conservar registros antiguos, prepara y revisa una migración de datos antes de cambiar la URL de conexión.

La base local `analoglab` se creó desde estos scripts y las consultas de los DAO se probaron con ese esquema. Una base antigua que todavía relacione `material_fotografico.id_pedido` no es compatible con los DAO actuales; conserva un respaldo y migra sus datos antes de volver a conectarla.

## Ejecutar

Desde la raíz del proyecto:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd javafx:run
```

Si la prueba de integración aparece omitida, revisa su motivo en la salida de Maven. Se omite cuando no hay configuración local o cuando la base conectada todavía no tiene el esquema canónico.
