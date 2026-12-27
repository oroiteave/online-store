# Informe de revisión: Online Store ("Qiu Store")

Revisión del 27-12-2026. Cambios hechos en la rama `revision-main` (creada desde `main`), **sin commit**.
Tu carpeta original `online-store` no se modificó.

## 1. Cómo funciona

Tienda online de tecnología (laptops, teléfonos, TV). El cliente se registra, navega, busca, compra un producto
(botón PayPal sandbox), guarda su dirección y ve sus compras. El administrador gestiona productos, stock y
estados de compra. Hay códigos de referido (`?partner_code=XXXX` se guarda en una cookie y se usa al registrarse).

```
Navegador (HTML + JS con fetch)
   -> Filtros (acceso, código de referido)
   -> Controllers        online-store.web
   -> Facades/Services   online-store.core
   -> DAOs (JDBC)        online-store.persistence
   -> MySQL (online_store_db)
```

### Las dos ramas
| | `main` (local) | `serverMain` (servidor) |
|---|---|---|
| Rutas | `/...` | `/online-store/...` |
| Imágenes | `C:/Users/oroi/.../product-images` | `/opt/proyectos/product-images` |

Las diferencias de código son solo esas (5 archivos Java más el HTML/JS). Git además muestra cambios de permisos de archivo.

## 2. Cómo correrlo

Requisitos: JDK 17 o superior (probado con 25), Maven, MySQL 8.

1. Base de datos: la tuya (`online_store_db`) ya existe. En una máquina nueva:
   `CREATE DATABASE online_store_db;` y luego ejecutar `db/schema.sql` (tablas, roles y categorías; sin usuarios ni productos).
2. Crear `online-store.web/src/main/resources/application.properties` (está en `.gitignore`; en esta copia ya lo puse).
3. Desde la raíz del proyecto:
   ```
   mvn clean package
   java -jar online-store.web/target/online-store.web-1.0.jar
   ```
4. Abrir http://localhost:8080

La carpeta de imágenes es por defecto `../product-images` (relativa a donde ejecutas). Se cambia con la propiedad `app.images.dir`.

## 3. Resultado de la primera prueba (antes de tocar nada)

`main` compiló, los tests pasaron y la app levantó al primer intento. Los problemas aparecieron al usarla.

## 4. Fallos encontrados y solución

Los fallos 1 a 8 se reprodujeron antes de arreglarlos y se probaron después. Del 9 en adelante, algunos se detectaron leyendo el código.

| # | Fallo | Solución | Estado |
|---|---|---|---|
| 1 | **Sin sesión** se podían ver todas las compras, consultar cualquier usuario, borrar productos y abrir "agregar producto" y subir productos | Un solo `AccessControlFilter` (público / usuario / admin) en lugar de los dos filtros que solo protegían algunas páginas `.html` | Arreglado |
| 2 | La API devolvía el **hash de la contraseña** | Jackson lo omite (`WebConfig`) | Arreglado |
| 3 | **XSS almacenado**: un nombre con HTML ejecutaba JavaScript en el navegador | `js/escape.js` escapa los datos antes de usar `innerHTML` | Arreglado (probado con el nombre de usuario) |
| 4 | Si fallaba una compra, **el stock se descontaba igual**: `@Transactional` no tenía efecto porque los DAO pedían conexiones directas | `DBUtils` usa `TransactionAwareDataSourceProxy` | Arreglado |
| 5 | Sin stock redirigía a `out-of-stock.html`, que no existía | Se creó la página | Arreglado |
| 6 | Cambiar el email a uno ya usado respondía "éxito" y dejaba la sesión con datos falsos | Se valida antes de cambiar | Arreglado |
| 7 | Guardar dirección sin tener una previa daba `NullPointerException` | Si no existe, se crea | Arreglado |
| 8 | Borrar una compra dejaba filas huérfanas en `purchase_product` | Se borran juntas en una transacción | Arreglado (ver nota) |
| 9 | Borrar un producto inexistente respondía "eliminado con éxito" | Se revisan las filas afectadas | Arreglado (sin volver a probar) |
| 10 | El panel no guardaba el cambio de categoría | El JS envía el nombre y el `UPDATE` actualiza `category_id` | Arreglado |
| 11 | "Producto agregado con éxito" aunque fallara | Se revisa `response.ok` | Arreglado (sin probar el caso de error) |
| 12 | Ruta de imágenes fija a tu PC | Propiedad `app.images.dir` | Arreglado |
| 13 | El ID de sesión no cambiaba al iniciar sesión (fijación de sesión) | `request.changeSessionId()` | Arreglado (sin prueba específica) |
| 14 | Usuario y clave de PayPal sandbox escritos en un comentario de `checkout.js`, visible para cualquiera | Comentario eliminado | Arreglado en el archivo; **sigue en el historial** |
| 15 | No existía el script de la base de datos | `db/schema.sql`, cargado en una base vacía sin errores | Arreglado |

Nota sobre #8: tu base ya tiene unas 45 filas huérfanas de borrados anteriores. No las toqué. Para limpiarlas:
`DELETE pp FROM purchase_product pp LEFT JOIN purchase p ON p.id = pp.purchase_id WHERE p.id IS NULL;`

### Segunda ronda: pendientes resueltos

| # | Problema | Solución | Comprobación |
|---|---|---|---|
| 16 | Se podía comprar sin pagar | El servidor verifica la orden (estado, monto, moneda) y cobra al final de la transacción; si falla, se revierten stock y compra | Tests y prueba completa contra un **PayPal falso**. **No probado contra PayPal real** |
| 17 | CSRF desactivado | Activado, con `js/csrf.js` | Sin token responde 403 y la web funciona con él |
| 18 | Hacían falta dos ramas | Rutas relativas, `<base>` y redirecciones relativas | Probado en la raíz, con proxy que quita `/online-store` y con `context-path` |
| 19 | La paginación no tenía `ORDER BY` y podía emparejar mal usuario y compra | Ordenada por id | Revisión de código y panel de compras |
| 20 | Se podía subir cualquier tipo de archivo como imagen | Lista de extensiones permitidas | Sin prueba específica |
| 21 | Los errores 403 y 500 acababan en la página 404 | `CustomErrorController` conserva el código | 403 comprobado |
| 22 | No había tests reales | 17 tests en `online-store.web` (acceso, PayPal, rutas); no necesitan base de datos | Todos pasan |

### Lo que tienes que hacer tú

1. **Poner `paypal.client-id` y `paypal.client-secret`** en `application.properties` (ver `application.properties.example`). Sin ellos **todas las compras fallan**, a propósito.
   El `client-id` debe ser el mismo de `checkout.html`. Saca el secreto en developer.paypal.com y haz una compra de prueba en sandbox.
2. **Cambiar las claves que están en el historial de git** (base de datos y cuenta sandbox de PayPal). No reescribí el historial porque exige `push --force`.
3. **Para el servidor:** desplegar esta misma rama, con `app.images.dir=/opt/proyectos/product-images`. Supuse que tu proxy quita el prefijo `/online-store`; si no lo quita, usa `server.servlet.context-path=/online-store`. No conozco tu configuración real.
4. Revisar los cambios y hacer commit; cuando el servidor funcione, puedes retirar `serverMain`.

### Sobre JUnit y el deploy

No pude reproducir el conflicto: en `main` el build y los tests pasan. Los POM de ambas ramas tienen el mismo contenido.
Los tests actuales son solo `assertTrue(true)`, así que no prueban nada de la tienda. Si el error reaparece en el servidor, guarda la salida de Maven.

## 5. Tecnologías usadas

**Importante:** el proyecto usa **MySQL** (no PostgreSQL) y **JDBC puro** (no Hibernate ni JPA).

- **Lenguaje y build:** Java 17, Maven multimódulo
- **Backend:** Spring Boot 3.3.3, Spring MVC (REST), Spring Core (inyección de dependencias), Spring Transactions, Spring Security (CSRF y cabeceras; el login y los roles son propios), Tomcat embebido
- **Servlet API (Jakarta):** filtros, un listener de sesión, un servlet de errores
- **Datos:** MySQL 8, JDBC, `PreparedStatement`, HikariCP, MySQL Connector/J, spring-boot-starter-jdbc
- **Serialización:** Jackson
- **Frontend:** HTML, CSS, JavaScript (Fetch API), Bootstrap 4.5.2 y 5.3.0, jQuery 3.5.1, Popper, Font Awesome
- **Integraciones:** PayPal JavaScript SDK y API Orders v2 (sandbox)
- **Pruebas:** JUnit 4 (originales), JUnit 5 y spring-test (añadidos)
- **Herramientas:** Git/GitHub (ramas y pull requests), Eclipse e IntelliJ

Declaradas en los POM pero sin uso en el código: Gson, Commons Lang, SLF4J (se usa `System.out` y `printStackTrace`).
Hay archivos de textos `labels_en_US` / `labels_es_CL` que el código Java actual no carga.

El historial muestra una evolución: antes hubo un `ApplicationContext` propio con anotaciones (inyección de dependencias hecha a mano) antes de pasar a Spring, y ramas para Maven, JDK 17, pool de conexiones e i18n.

## 6. Patrones de diseño y arquitectura

| Patrón | Dónde |
|---|---|
| Arquitectura en capas | módulos `web` / `core` / `persistence` |
| MVC / API REST | controllers + páginas estáticas |
| DAO | `UserDao` y `MySqlJdbcUserDao`, etc. |
| DTO | `UserDto`, `ProductDto`, ... |
| Converter / Mapper | `*DtoTo*Converter` |
| Facade | `ProductFacade`, `UserFacade`, ... |
| Service Layer | `DefaultPurchaseService`, `DefaultAffiliateMarketingService` |
| Programar contra interfaces | `Product` / `DefaultProduct`, etc. |
| Inyección de dependencias | Spring (`@Autowired` y constructores) |
| Singleton | `DefaultMailSender.getInstance()` (vacío y sin uso) y los beans de Spring |
| Proxy | `@Transactional` y `TransactionAwareDataSourceProxy` (este último añadido ahora) |
| Chain of Responsibility | cadena de filtros |
| Observer | `SessionListener` (no se registra: falta `@ServletComponentScan`) |

## 7. Patrones y medidas de seguridad

- Contraseñas con **BCrypt**
- **Consultas parametrizadas** contra inyección SQL (unas pocas concatenan un `int` propio, sin riesgo real)
- Autenticación por **sesión** y roles (`ROLE_ADMIN`, `ROLE_CUSTOMER`)
- Filtros de autorización
- Validación de contraseña (largo y carácter especial)
- Cookie de referido `HttpOnly`
- Token **CSRF** y verificación del pago en el servidor
- Secretos fuera del repositorio con `.gitignore` (aplicado tarde, ver pendientes)
- Control de stock atómico (`... WHERE stock > 0`)
- Añadido en esta revisión: escape de salida contra XSS, hash oculto en JSON, rotación del ID de sesión

## 8. Mejoras que todavía faltan

1. **Guardar el id de la orden de PayPal en `purchase`** (hoy solo queda en el log), y limitar intentos de login.
2. **Tests de integración** de la compra con base de datos (Testcontainers).
3. **Migraciones con Flyway**, partiendo de `db/schema.sql`; añadir claves foráneas en `purchase_product`, `product.category_id` y `purchase.fk_purchase_user`.
4. **Usar Spring Security de verdad** para login, roles y CSRF, en lugar del filtro manual.
5. **Validación y errores:** `@Valid`, `@ControllerAdvice`, códigos HTTP correctos; no atrapar `SQLException` para devolver `null`.
6. **Menos consultas:** hoy cada producto o compra dispara varias (problema N+1). Usar `JOIN`, o `JdbcTemplate`/JPA.
7. **Subida de imágenes:** validar tipo y extensión, y borrar el archivo al eliminar el producto.
8. **Logging** con SLF4J.
9. **Limpiar el repo:** dejar de versionar `target/`, `bin/` y archivos del IDE; borrar código de ejemplo (`App.java`, `AppTest`) y dependencias sin uso.
10. Detalles: precio como `BigDecimal` en toda la app (hoy pasa por `double`); corregir nombres (`enteties`, `getPurchaces`, `pruchase_timestamp`, "Laptotps"); el `ORDER BY` que falta en la paginación, sobre todo en la consulta aparte de emails del panel de compras, que podría desalinear usuario y compra.
11. Docker Compose (app + MySQL) para levantarlo con un comando.
