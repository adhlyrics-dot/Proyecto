# TF_Equipo09 — Sistema de Trazabilidad Rico (Java POO + MySQL + HTML)

Un solo servidor Java sirve la página (`index.html`) y la API. La página guarda todo en MySQL.

## Cómo ejecutarlo en tu PC
1. **MySQL Workbench**: abre `sql/schema.sql` y ejecútalo completo (crea la BD `trazabilidad_rico` con datos de prueba).
2. **Credenciales**: por defecto usa `root` sin contraseña en `localhost:3306`. Si el tuyo es distinto, define variables de entorno:
   `DB_URL`, `DB_USER`, `DB_PASS` (o edita los valores por defecto en `util/Conexion.java`).
3. Compila y ejecuta (JDK 17+ y Maven):
   ```
   mvn package
   java -jar target/app.jar
   ```
   (En NetBeans / IntelliJ / Eclipse basta con ejecutar `com.rico.api.Servidor`.)
4. Abre **http://localhost:8080** — usuarios: `admin`, `operador`, `obrero` (clave `123456`).

## Hacerlo público
- Sube esta carpeta a GitHub (el `.gitignore` ya excluye `target/`).
- **Render / Railway / Fly**: crea un servicio desde el repo (usa el `Dockerfile`), define `DB_URL`, `DB_USER`, `DB_PASS`
  apuntando a un MySQL en la nube (Railway, Aiven, TiDB Cloud…). La URL debe ser formato JDBC:
  `jdbc:mysql://HOST:PUERTO/BASE?useSSL=true`. Ejecuta `sql/schema.sql` en esa base.
- Solo el HTML en GitHub Pages: antes del bloque del puente agrega
  `<script>window.API_BASE = 'https://tu-servidor.onrender.com'</script>`.

## Dónde está cada cosa de la rúbrica
| Concepto | Dónde |
|---|---|
| Paquetes / arquitectura | `modelo`, `dao`, `servicio`, `api`, `util`, `excepcion` |
| Abstracción y herencia | `Lote` (abstracta) → `LoteGranel`, `LoteRebanado` |
| Polimorfismo | `estaVencido()` distinto en cada tipo de lote |
| Encapsulación | atributos privados con getters/setters; `Usuario` oculta la clave |
| Interfaces | `ITrazable`, `IAuditable`, `Dao<T, ID>` (genérica) |
| Colecciones | `List`, `Map`, `Set` en servicio, DAOs y servidor |
| Lambdas y Stream API | `TrazabilidadService.peps()`, `tomar()`, tabla de rutas en `Servidor` |
| Excepciones | `NegocioException` + validaciones de entradas |
| Persistencia | MySQL con JDBC y transacciones (`Conexion.transaccion`) |
