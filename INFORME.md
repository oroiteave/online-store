# Informe de revisión: Online Store ("Qiu Store")

Revisión del 27-12-2026. Los cambios están en la rama `revision-main` (con commits locales, sin `push`).
`main` y `serverMain` no se modificaron. Las secciones 3 y 4 describen las dos primeras rondas; la tercera está en la sección 8.

## 1. Cómo funciona

Tienda online de tecnología (laptops, teléfonos, TV). El cliente se registra, navega, busca, compra un producto
(botón PayPal sandbox), guarda su dirección y ve sus compras. El administrador gestiona productos, stock y
estados de compra. Hay códigos de referido (`?partner_code=XXXX` se guarda en una cookie y se usa al registrarse).

```
Navegador (HTML + JS con fetch)
   -> Spring Security (login, roles, CSRF) y filtro de referido
   -> Controllers        online-store.web
   -> Facades/Services   online-store.core
   -> DAOs (JdbcTemplate) online-store.persistence
   -> MySQL (online_store_db)
```

Las ramas `main` y `serverMain` solo se diferenciaban en las rutas; `revision-main` sirve para ambos casos.

## 2. Cómo correrlo

**Con Docker:** copiar `.env.example` a `.env`, completarlo y ejecutar `docker compose up --build`.

**Sin Docker** (JDK 17 o superior y MySQL 8):

1. Crear la base `online_store_db`. Las tablas las crea y actualiza Flyway al arrancar.
2. Copiar `application.properties.example` a `online-store.web/src/main/resources/application.properties` y completarlo.
3. `mvn clean package` y `java -jar online-store.web/target/online-store.web-1.0.jar`
4. Abrir http://localhost:8080

Para tener un administrador en una base nueva: registrarse y ejecutar `UPDATE user SET fk_user_role = 2 WHERE email = '...';`

`mvn clean package` corre los tests; los de integración necesitan Docker abierto y se omiten si no lo está.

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

### Sobre JUnit y el deploy

No pude reproducir el conflicto: en `main` el build y los tests pasaban. Los POM de ambas ramas tenían el mismo contenido.

## 5. Tecnologías usadas

**Importante:** el proyecto usa **MySQL** (no PostgreSQL) y **JDBC** (no Hibernate ni JPA).

En tu versión original: Java 17, Maven multimódulo, Spring Boot 3.3.3, Spring MVC, Spring Core, Spring Transactions,
Tomcat embebido, Servlet API (filtros, listener, servlet de errores), MySQL 8, JDBC con `PreparedStatement`, HikariCP,
Jackson, BCrypt, HTML/CSS/JavaScript (Fetch), Bootstrap, jQuery, Popper, Font Awesome, PayPal JavaScript SDK, JUnit 4,
Git/GitHub, Eclipse e IntelliJ. El historial muestra que antes de Spring hiciste tu propia inyección de dependencias.

Añadido en esta revisión: **Spring Security** (login y autorización), **Spring JdbcTemplate**, **Flyway**,
**Bean Validation**, **SLF4J**, API **PayPal Orders v2**, **JUnit 5**, **MockMvc**, **Testcontainers**,
**Docker** y **Docker Compose**.

## 6. Patrones de diseño y arquitectura

| Patrón | Dónde |
|---|---|
| Arquitectura en capas | módulos `web` / `core` / `persistence` |
| MVC / API REST | controllers + páginas estáticas |
| DAO | `UserDao` y `MySqlJdbcUserDao`, etc. |
| DTO | `UserDto`, `ProductDto`, ... y los formularios de `controllers/forms` |
| Converter / Mapper | `*DtoTo*Converter`, `RowMapper` |
| Facade | `ProductFacade`, `UserFacade`, ... |
| Service Layer | `DefaultPurchaseService`, `DefaultAffiliateMarketingService` |
| Programar contra interfaces | `Product` / `DefaultProduct`, `PaymentGateway`, etc. |
| Inyección de dependencias | Spring |
| Template Method | `JdbcTemplate` |
| Singleton | `DefaultMailSender.getInstance()` (vacío y sin uso) y los beans de Spring |
| Proxy | `@Transactional` |
| Chain of Responsibility | cadena de filtros de Spring Security |
| Borrado lógico | un producto ya vendido se oculta (`active = false`) |

## 7. Patrones y medidas de seguridad

- Contraseñas con **BCrypt** y regla mínima de fortaleza
- Login, roles y autorización con **Spring Security**; bloqueo de 15 minutos tras 5 intentos fallidos
- Mismo mensaje si falla el email o la contraseña
- Token **CSRF**
- **Consultas parametrizadas** contra inyección SQL
- Escape de salida contra XSS; el hash y datos internos no salen en el JSON
- Verificación del pago en el servidor; una orden de PayPal no puede pagar dos compras
- Validación de formularios e imágenes (extensión y contenido)
- Claves foráneas y control de stock atómico
- Secretos fuera del repositorio y de la imagen Docker

## 8. Tercera ronda: las mejoras pendientes, hechas

- El id de la orden de PayPal se guarda en `purchase.payment_order_id` (único).
- Flyway (`db/migration`), claves foráneas y columna `purchase_timestamp` (antes `pruchase_timestamp`).
- En tu base había 45 filas de `purchase_product` sin compra o sin producto: están en `purchase_product_huerfano`.
  La copia previa a la migración está en `../backups/online_store_db_antes_migracion.sql`.
- Spring Security sustituye al filtro manual; validación y errores con códigos HTTP correctos.
- `JdbcTemplate` y consultas con `JOIN` en lugar de una consulta por cada fila.
- Precios con `BigDecimal`; paquete `enteties` renombrado a `entities`.
- Corregido: editar el perfil borraba el referido del usuario.
- El client-id de PayPal se lee de la configuración (ya no hay que editar `checkout.html`).
- El repositorio ya no versiona `target/`, `bin/` ni archivos del IDE.
- Tests: acceso, login, compra, pago fallido, borrado de productos, migración, imágenes y PayPal (con un servidor falso).

### Límites y cosas que quedan

- El bloqueo de login vive en memoria: se reinicia con la app.
- La llamada a PayPal ocurre dentro de la transacción. Si la base fallara justo después del cobro, habría un cobro sin compra.
- `Cart` y `MailSender` siguen sin usarse; los dejé porque son parte de tu diseño.
- `online-store.web/src/main/resources.static/` (ruta mal escrita) tiene 7 imágenes que no están en `product-images`; no las toqué.
- La contraseña de la base y la cuenta sandbox siguen en el historial de git. Si las usas en otro sitio, cámbialas.
