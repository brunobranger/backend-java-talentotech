# Backend Java - API de Productos, Carrito, Órdenes, Pagos y Envíos

API REST construida con Spring Boot, JPA/Hibernate, MySQL y Flyway. Incluye autenticación JWT, carrito para invitados y usuarios, órdenes con snapshots de precio, pagos y envíos como agregados separados, OpenAPI/Swagger, Actuator, Docker y CI.

## Stack

- Java 25
- Spring Boot 4.1.2 (Spring Web, Spring Data JPA, Bean Validation)
- Spring Security + OAuth2 Resource Server (JWT HS256)
- Flyway (migraciones versionadas)
- MySQL 8.4
- H2 (solo para tests)
- springdoc-openapi + Swagger UI
- Spring Boot Actuator
- Maven Wrapper (`./mvnw`)
- Docker / Docker Compose
- GitHub Actions

## Requisitos previos

- JDK 25 o superior para ejecutar localmente.
- Docker y Docker Compose para el entorno completo.
- No es necesario instalar Maven: el proyecto incluye el wrapper.

> El proyecto compila con `java.version=25`. Con un JDK 21 falla con `release version 25 not supported`.

## Inicio rápido con Docker

```bash
# Levanta MySQL y la aplicación
docker compose up --build -d

# Ver logs
docker compose logs -f app

# Verificar salud
curl http://localhost:8080/actuator/health
```

La API queda disponible en `http://localhost:8080` y Swagger UI en `http://localhost:8080/swagger-ui.html`.

Para detener y borrar los datos:

```bash
docker compose down -v
```

## Inicio rápido local

```bash
# 1. Levantar solo MySQL
docker compose up -d mysql

# 2. Esperar a que esté healthy
docker compose ps

# 3. Ejecutar la aplicación
./mvnw spring-boot:run
```

En Windows usar `mvnw.cmd` en lugar de `./mvnw`.

La base `backend_java` se crea automáticamente. Al arrancar, **Flyway** aplica las migraciones de `src/main/resources/db/migration`.

## Configuración

`src/main/resources/application.properties`:

```properties
spring.application.name=backend_java

spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/backend_java}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:root}

spring.jpa.hibernate.ddl-auto=none
spring.jpa.open-in-view=false
spring.jpa.show-sql=${JPA_SHOW_SQL:true}

spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=0

app.security.jwt.secret=${JWT_SECRET:dev-secret-change-me-0123456789abcdef0123456789abcdef}
app.security.jwt.issuer=${JWT_ISSUER:backend-java}
app.security.jwt.expiration=${JWT_EXPIRATION:PT24H}

app.mail.enabled=${APP_MAIL_ENABLED:false}
app.mail.api-key=${RESEND_API_KEY:}
app.mail.from=${APP_MAIL_FROM:onboarding@resend.dev}
app.mail.from-name=${APP_MAIL_FROM_NAME:Etiqueta}
app.mail.reply-to=${APP_MAIL_REPLY_TO:}
app.mail.store-url=${APP_STORE_URL:http://localhost:5173}

management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=when_authorized

springdoc.api-docs.path=/v3/api-docs
springdoc.swagger-ui.path=/swagger-ui.html
```

Variables de entorno:

| Variable | Default | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/backend_java` | URL JDBC |
| `DB_USERNAME` | `root` | Usuario de base de datos |
| `DB_PASSWORD` | `root` | Password de base de datos |
| `JPA_SHOW_SQL` | `true` | Log de SQL |
| `JWT_SECRET` | secreto de desarrollo | Secreto HS256, mínimo 32 bytes |
| `JWT_ISSUER` | `backend-java` | Emisor del token |
| `JWT_EXPIRATION` | `PT24H` | Duración ISO-8601 del token |
| `APP_ADMIN_EMAIL` | vacío | Email del primer `ADMIN` a crear al arrancar |
| `APP_ADMIN_PASSWORD` | vacío | Password del primer `ADMIN` (mínimo 8 caracteres) |
| `APP_MAIL_ENABLED` | `false` | Activa el envío de emails con Resend |
| `RESEND_API_KEY` | vacío | API key de Resend |
| `APP_MAIL_FROM` | `onboarding@resend.dev` | Remitente verificado en Resend |
| `APP_MAIL_FROM_NAME` | `Etiqueta` | Nombre visible del remitente |
| `APP_MAIL_REPLY_TO` | vacío | Dirección de respuesta opcional |
| `APP_STORE_URL` | `http://localhost:5173` | URL de la tienda para los links del email |

> En producción, definir `JWT_SECRET` con un valor aleatorio de al menos 32 bytes y no usar el default.

Los tests usan H2 en memoria con una URL única por contexto y desactivan Flyway para levantar el esquema con Hibernate. `FlywayMigrationTest` valida las migraciones sobre H2 en modo MySQL.

## Migraciones Flyway

| Versión | Contenido |
|---|---|
| `V1__baseline.sql` | Esquema base: categorías, productos, imágenes, proveedores, tags y tablas de relación. Usa `IF NOT EXISTS`. |
| `V2__carts_orders_and_catalog_hardening.sql` | `price` a `DECIMAL(12,2)`, `version` en productos, constraints únicas y tablas de carrito/orden. |
| `V3__users_payments_shipments.sql` | `users`, `user_id` en `carts`/`orders`, dirección embebida en `orders`, `payments` y `shipments`. |
| `V4__product_audience.sql` | Agrega `audience` (`MUJER`, `HOMBRE`, `UNISEX`) a `products`. |
| `V5__demo_catalog.sql` | Catálogo de demostración: 5 categorías, 16 productos y sus imágenes en `/images/products/`. |

Para bases ya creadas por `ddl-auto=update`, `baseline-on-migrate=true` y `baseline-version=0` permiten aplicar V1 sin recrear tablas y luego V2/V3.

> Si en una base existente hay nombres duplicados en `categories`, `suppliers` o `tags`, V2 falla al crear las constraints únicas. Limpiar los duplicados antes de migrar.

## Catálogo de demostración e imágenes

La migración `V5` carga 5 categorías y 16 productos con su audiencia (`MUJER`, `HOMBRE`, `UNISEX`).

Las fotos no se guardan en MySQL: `images.url` apunta a archivos servidos por Spring Boot.

- `media/originales/`: archivos tal como se descargaron (no se commitean).
- `media/products/`: WebP normalizados que se sirven en `http://localhost:8080/images/products/<slug>.webp`.
- `scripts/normalizar-imagenes.py`: convierte los originales a WebP (calidad 80, lado mayor 1000 px). Requiere `pip install pillow`.

`media/` está en `.gitignore` y `.dockerignore`. En Docker se monta como volumen (`./media:/app/media`) y la app lo ubica con `APP_MEDIA_DIR`; por eso cambiar una foto no requiere rebuildear la imagen.

> Las URLs de `images.url` son relativas (`/images/...`). Si el front corre en otro puerto, debe prefijar la base de la API (`VITE_API_URL`).

Para regenerar las imágenes:

```bash
pip install pillow
python scripts/normalizar-imagenes.py
```

## Emails transaccionales (Resend)

El checkout envía una confirmación de compra al email del cliente. El envío se hace **después del commit** de la orden, mediante un `@TransactionalEventListener`, y cualquier error del proveedor se registra en el log sin romper la operación.

El servicio viene **deshabilitado por defecto**: sin `RESEND_API_KEY` no se envía nada y solo queda un log en nivel `debug`. Para activarlo:

1. Crear una API key en [resend.com](https://resend.com).
2. Verificar el dominio del remitente (en pruebas se puede usar `onboarding@resend.dev`, que solo envía al email de la cuenta).
3. Configurar las variables:

```properties
APP_MAIL_ENABLED=true
RESEND_API_KEY=re_...
APP_MAIL_FROM=no-reply@tudominio.com
APP_MAIL_FROM_NAME=Etiqueta
APP_MAIL_REPLY_TO=soporte@tudominio.com
APP_STORE_URL=https://tutienda.com
```

El contenido del email se arma en HTML y texto plano desde `ResendEmailService`, con ítems, totales, dirección de envío y notas del pedido. La lógica de envío está detrás de `EmailService`, así que se pueden agregar más notificaciones (bienvenida, envío, etc.) sin tocar el checkout.

> En tests y en el arranque local sin configuración, `MailConfig` registra un `EmailSender` no-op. Los tests de `ResendEmailServiceTest` cubren los casos deshabilitado, sin API key, envío correcto y falla del proveedor.

## Modelo de datos

| Tabla | Campos principales |
|---|---|
| `users` | `id`, `email` (unique), `password_hash`, `role`, `created_at`, `updated_at`, `version` |
| `categories` | `id`, `name` (unique) |
| `products` | `id`, `name`, `description`, `price` (`DECIMAL(12,2)`), `stock`, `category_id`, `audience`, `version` |
| `images` | `id`, `url`, `product_id` (unique) |
| `suppliers` | `id`, `name` (unique) |
| `tags` | `id`, `name` (unique) |
| `products_suppliers` | `product_id`, `supplier_id` |
| `products_tags` | `product_id`, `tag_id` |
| `carts` | `id`, `token` (unique), `user_id`, `status`, `created_at`, `updated_at`, `checked_out_at`, `version` |
| `cart_items` | `id`, `cart_id`, `product_id`, `quantity`, `added_at` (unique `cart_id + product_id`) |
| `orders` | `id`, `public_id` (unique), `cart_token`, `customer_email`, `user_id`, dirección (`recipient_name`, `street`, `city`, `state`, `postal_code`, `country`, `phone`), `status`, totales, `currency`, `notes`, timestamps, `version` |
| `order_items` | `id`, `order_id`, `product_id`, `quantity`, `unit_price`, `product_name`, `subtotal` (unique `order_id + product_id`) |
| `payments` | `id`, `public_id` (unique), `order_id`, `provider`, `status`, `amount`, `currency`, `transaction_id`, timestamps, `version` |
| `shipments` | `id`, `public_id` (unique), `order_id` (unique), `carrier`, `tracking_number`, `status`, dirección embebida, `shipped_at`, `delivered_at`, timestamps, `version` |

Relaciones y decisiones principales:

- `Product` pertenece a una `Category`, tiene muchos `Supplier`/`Tag` y una `Image`.
- `Cart` y `Order` son agregados separados. Al hacer checkout, el carrito pasa a `CHECKED_OUT` y la orden copia ítems con snapshot de precio y nombre.
- `Cart` puede pertenecer a un `User` o ser de invitado (sin usuario).
- `Order` puede pertenecer a un `User` o ser de invitado (sin usuario).
- `Address` es un `@Embeddable` reutilizado por `Order` y `Shipment`.
- `Payment` y `Shipment` son agregados separados con estados propios.
- Una orden puede tener varios pagos, pero solo uno puede quedar `CAPTURED`.
- Una orden tiene como máximo un envío (`uk_shipments_order`).

## Autenticación y roles

Roles disponibles: `CUSTOMER` (por defecto al registrarse) y `ADMIN`.

El registro y el login devuelven un JWT:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"cliente@example.com","password":"password-123"}'
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": {
    "id": 1,
    "email": "cliente@example.com",
    "role": "CUSTOMER",
    "createdAt": "2026-12-04T19:00:00"
  }
}
```

Enviar el token en las rutas protegidas:

```bash
curl http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer <token>"
```

### Bootstrap del primer ADMIN

El registro público siempre crea `CUSTOMER`. Para crear el primer `ADMIN`, definí las variables:

```bash
APP_ADMIN_EMAIL=admin@example.com
APP_ADMIN_PASSWORD=una-password-segura
```

Al arrancar, `AdminBootstrap` crea el usuario con rol `ADMIN` si no existe. Es idempotente: si el email ya existe, no modifica su rol ni su password. Si falta una de las dos variables, no hace nada y deja un warning en el log. La password debe tener al menos 8 caracteres.

Con Docker Compose, copiá el template y completá el archivo `.env` (está ignorado por Git):

```bash
cp .env.example .env
```

```properties
APP_ADMIN_EMAIL=admin@example.com
APP_ADMIN_PASSWORD=una-password-segura
```

```bash
docker compose up -d
```

> Para cambiar la password de un admin existente o promover otro usuario, por ahora hay que hacerlo por SQL. Este bootstrap solo resuelve la creación inicial.

### Merge del carrito invitado

Si al hacer login o register se envía el header `X-Cart-Token`, el carrito invitado se fusiona con el carrito activo del usuario. Las cantidades se ajustan al stock disponible y el carrito invitado queda en estado `MERGED`.

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -H "X-Cart-Token: 6f1c2b7e-3f8a-4d1e-9a2b-5c6d7e8f9a0b" \
  -d '{"email":"cliente@example.com","password":"password-123"}'
```

### Reglas de acceso

| Recurso | Acceso |
|---|---|
| `GET /api/products/**` | Público |
| `GET /api/categories` | Público |
| `POST/PUT/DELETE /api/products/**` | `ADMIN` |
| `/api/auth/**` | Público |
| `/api/carts/**` | Invitado (con `X-Cart-Token`) o autenticado |
| `POST /api/orders`, `GET /api/orders/{publicId}`, `PATCH .../confirm`, `PATCH .../cancel` | Público con `publicId` (capability token); si la orden tiene dueño, exige dueño o `ADMIN` para confirmar/cancelar |
| `GET /api/orders` | Autenticado; `ADMIN` puede filtrar por `email` |
| `/api/orders/*/payments`, `/api/payments/**`, `/api/orders/*/shipments`, `/api/shipments/**` | Autenticado (dueño o `ADMIN`) |
| Swagger, `/actuator/health`, `/actuator/info` | Público |

Los errores de autenticación/autorización también usan `ProblemDetail` (`401` y `403`).

## API REST

Base URL: `http://localhost:8080`.

### Resumen de endpoints

| Método | Ruta | Descripción | Códigos |
|---|---|---|---|
| GET | `/api/products` | Listar y filtrar productos (paginado) | 200, 400 |
| GET | `/api/products/{id}` | Obtener un producto | 200, 404 |
| GET | `/api/products/search?name=` | Buscar por nombre (paginado) | 200, 400 |
| GET | `/api/categories` | Listar categorías (público) | 200 |
| POST | `/api/products` | Crear producto (`ADMIN`) | 201, 400, 401, 403 |
| PUT | `/api/products/{id}?price=&stock=` | Actualizar precio y stock (`ADMIN`) | 200, 400, 401, 403, 404 |
| DELETE | `/api/products/{id}` | Eliminar producto (`ADMIN`) | 204, 401, 403, 404, 409 |
| POST | `/api/auth/register` | Registrar usuario | 201, 400, 409 |
| POST | `/api/auth/login` | Iniciar sesión | 200, 400, 401 |
| GET | `/api/auth/me` | Usuario autenticado | 200, 401 |
| POST | `/api/carts` | Crear carrito o devolver el activo del usuario | 201 |
| GET | `/api/carts/current` | Obtener carrito actual | 200, 400, 404 |
| POST | `/api/carts/current/items` | Agregar producto | 200, 400, 404, 409 |
| PATCH | `/api/carts/current/items/{itemId}` | Cambiar cantidad | 200, 400, 404, 409 |
| DELETE | `/api/carts/current/items/{itemId}` | Quitar ítem | 200, 404 |
| DELETE | `/api/carts/current/items` | Vaciar carrito | 200, 404 |
| POST | `/api/orders` | Checkout | 201, 400, 404, 409 |
| GET | `/api/orders/{publicId}` | Obtener orden | 200, 404 |
| GET | `/api/orders?email=&page=&size=` | Listar órdenes (autenticado) | 200, 400, 401 |
| PATCH | `/api/orders/{publicId}/confirm` | Confirmar orden | 200, 404, 409, 403 |
| PATCH | `/api/orders/{publicId}/cancel` | Cancelar orden y reponer stock | 200, 404, 409, 403 |
| POST | `/api/orders/{orderPublicId}/payments` | Crear pago | 201, 400, 404, 409, 403 |
| GET | `/api/orders/{orderPublicId}/payments` | Listar pagos de la orden | 200, 404, 403 |
| PATCH | `/api/payments/{publicId}/capture` | Capturar pago | 200, 404, 409, 403 |
| PATCH | `/api/payments/{publicId}/refund` | Reembolsar pago | 200, 404, 409, 403 |
| PATCH | `/api/payments/{publicId}/fail` | Marcar pago fallido | 200, 404, 409, 403 |
| POST | `/api/orders/{orderPublicId}/shipments` | Crear envío | 201, 400, 404, 409, 403 |
| GET | `/api/orders/{orderPublicId}/shipments` | Obtener envío de la orden | 200, 404, 403 |
| PATCH | `/api/shipments/{publicId}/ship?trackingNumber=` | Marcar envío despachado | 200, 404, 409, 403 |
| PATCH | `/api/shipments/{publicId}/deliver` | Marcar envío entregado | 200, 404, 409, 403 |
| PATCH | `/api/shipments/{publicId}/cancel` | Cancelar envío pendiente | 200, 404, 409, 403 |

### Productos

`GET /api/products` acepta `minPrice`, `maxPrice`, `categoryId`, `audience` (`MUJER`/`HOMBRE`/`UNISEX`), `sort` (`price_asc`/`price_desc`), `page` (desde 0) y `size` (1–100). Todos los filtros son opcionales y se pueden combinar.

```bash
curl "http://localhost:8080/api/products?minPrice=15000&maxPrice=30000&categoryId=1&audience=MUJER&sort=price_asc&page=0&size=20"
```

`audience` no distingue mayúsculas/minúsculas. Un valor inválido devuelve `400`. Si `categoryId` no existe, devuelve una página vacía. Sin `sort`, el orden no está garantizado.

`GET /api/products/search` acepta `name` (obligatorio), `categoryId`, `audience`, `page` y `size`:

```bash
curl "http://localhost:8080/api/products/search?name=remera&categoryId=1&audience=MUJER"
```

`GET /api/categories` devuelve las categorías ordenadas por nombre. Es público y no está paginado:

```bash
curl "http://localhost:8080/api/categories"
```

```json
[
  { "id": 5, "name": "Buzos y Sweaters" },
  { "id": 4, "name": "Calzado" },
  { "id": 2, "name": "Camperas" },
  { "id": 3, "name": "Jeans" },
  { "id": 1, "name": "Remeras" }
]
```

`POST /api/products` requiere rol `ADMIN`:

```bash
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <admin-token>" \
  -d '{
    "name": "Camiseta verde",
    "description": "Algodón",
    "price": 12000.00,
    "stock": 3,
    "categoryId": 1,
    "audience": "MUJER"
  }'
```

Respuesta `201 Created` con `Location: /api/products/{id}`.

### Carrito

Invitado: crear carrito y usar `X-Cart-Token`.

```bash
curl -X POST http://localhost:8080/api/carts

curl -X POST http://localhost:8080/api/carts/current/items \
  -H "Content-Type: application/json" \
  -H "X-Cart-Token: <token>" \
  -d '{"productId": 1, "quantity": 2}'
```

Autenticado: no hace falta `X-Cart-Token`; se usa el carrito activo del usuario.

```bash
curl http://localhost:8080/api/carts/current \
  -H "Authorization: Bearer <token>"
```

Estados del carrito: `ACTIVE`, `CHECKED_OUT`, `MERGED`.

### Órdenes

Checkout de invitado:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -H "X-Cart-Token: <token>" \
  -d '{
    "email": "cliente@example.com",
    "notes": "Entregar por la tarde",
    "shippingAddress": {
      "recipientName": "Ana",
      "street": "Calle 1",
      "city": "CABA",
      "state": "BA",
      "postalCode": "1000",
      "country": "AR",
      "phone": "1122334455"
    }
  }'
```

Checkout autenticado:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"email": "cliente@example.com"}'
```

Estados de la orden: `PENDING` → `CONFIRMED` → `SHIPPED` → `DELIVERED`, y `CANCELLED` desde `PENDING`/`CONFIRMED`.

Listado autenticado:

```bash
curl "http://localhost:8080/api/orders?page=0&size=20" \
  -H "Authorization: Bearer <token>"
```

Un `ADMIN` puede filtrar por email:

```bash
curl "http://localhost:8080/api/orders?email=cliente@example.com" \
  -H "Authorization: Bearer <admin-token>"
```

### Pagos

Crear pago (requiere JWT; el monto debe coincidir con el total de la orden y, si se omite, se usa el total):

```bash
curl -X POST http://localhost:8080/api/orders/<orderPublicId>/payments \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"provider": "CARD", "amount": 200.00}'
```

Capturar (si se omite `transactionId`, se genera uno simulado `SIM-...`):

```bash
curl -X PATCH http://localhost:8080/api/payments/<paymentPublicId>/capture \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"transactionId": "TX-123"}'
```

Estados de pago: `PENDING`, `AUTHORIZED`, `CAPTURED`, `FAILED`, `REFUNDED`.

Reglas:

- No se puede pagar una orden `CANCELLED`.
- No se puede crear otro pago si la orden ya tiene uno `CAPTURED`.
- Solo un pago `CAPTURED` puede reembolsarse.
- Un pago `CAPTURED` o `REFUNDED` no puede marcarse como fallido.

### Envíos

Crear envío para una orden `CONFIRMED` (si no se envía dirección, se usa la de la orden):

```bash
curl -X POST http://localhost:8080/api/orders/<orderPublicId>/shipments \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"carrier": "Andreani", "trackingNumber": "TRK-1"}'
```

Despachar y entregar:

```bash
curl -X PATCH "http://localhost:8080/api/shipments/<shipmentPublicId>/ship?trackingNumber=TRK-123" \
  -H "Authorization: Bearer <token>"

curl -X PATCH http://localhost:8080/api/shipments/<shipmentPublicId>/deliver \
  -H "Authorization: Bearer <token>"
```

Estados de envío: `PENDING` → `SHIPPED` → `DELIVERED`, y `CANCELLED` desde `PENDING`.

Al despachar/entregar el envío, la orden pasa a `SHIPPED`/`DELIVERED`.

## OpenAPI y Actuator

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`
- Info: `http://localhost:8080/actuator/info`

En Swagger UI, usar el botón **Authorize** con el esquema `bearerAuth` para probar endpoints protegidos.

## Contrato para el front

### Formas de respuesta

`GET /api/products` y `/api/products/search` devuelven una página con `content`, `page`, `size`, `totalElements` y `totalPages`:

```json
{
  "content": [
    {
      "id": 1,
      "name": "Remera térmica manga larga dama",
      "description": "Remera térmica de manga larga, calce ajustado y tela suave para los días fríos.",
      "price": 28900.00,
      "stock": 12,
      "category": { "id": 1, "name": "Remeras" },
      "imageUrl": "/images/products/remera-termica-manga-larga-dama.webp",
      "audience": "MUJER"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

`GET /api/carts/current` devuelve:

```json
{
  "id": 1,
  "token": "6f1c2b7e-3f8a-4d1e-9a2b-5c6d7e8f9a0b",
  "status": "ACTIVE",
  "items": [
    {
      "id": 10,
      "productId": 1,
      "productName": "Remera térmica manga larga dama",
      "unitPrice": 28900.00,
      "quantity": 1,
      "subtotal": 28900.00
    }
  ],
  "subtotal": 28900.00,
  "createdAt": "2026-12-05T21:00:00",
  "updatedAt": "2026-12-05T21:00:00",
  "checkedOutAt": null
}
```

`POST /api/orders` devuelve:

```json
{
  "publicId": "0f8fad5b-d9cb-469f-a165-70867728950e",
  "status": "PENDING",
  "customerEmail": "cliente@example.com",
  "shippingAddress": {
    "recipientName": "Ana",
    "street": "Calle 1",
    "city": "CABA",
    "state": "BA",
    "postalCode": "1000",
    "country": "AR",
    "phone": "1122334455"
  },
  "items": [
    {
      "id": 1,
      "productId": 1,
      "productName": "Remera térmica manga larga dama",
      "unitPrice": 28900.00,
      "quantity": 1,
      "subtotal": 28900.00
    }
  ],
  "subtotal": 28900.00,
  "shippingCost": 0.00,
  "discount": 0.00,
  "total": 28900.00,
  "currency": "ARS",
  "notes": null,
  "createdAt": "2026-12-05T21:00:00"
}
```

`PATCH /api/payments/{publicId}/capture` devuelve:

```json
{
  "publicId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "orderPublicId": "0f8fad5b-d9cb-469f-a165-70867728950e",
  "provider": "CARD",
  "status": "CAPTURED",
  "amount": 28900.00,
  "currency": "ARS",
  "transactionId": "SIM-4f1c2b7e-3f8a-4d1e-9a2b-5c6d7e8f9a0b",
  "createdAt": "2026-12-05T21:00:00",
  "updatedAt": "2026-12-05T21:00:00"
}
```

Las fechas son `LocalDateTime` ISO sin zona. Los montos son números JSON. `category`, `imageUrl`, `shippingAddress`, `notes` y `audience` pueden ser `null`.

### Flujo recomendado para el front

1. Invitado: `POST /api/carts` y guardar el `token` de la respuesta.
2. Armar el carrito con `X-Cart-Token`.
3. Al pagar: `POST /api/auth/login` o `/register` enviando el mismo `X-Cart-Token` para fusionar el carrito.
4. Checkout: `POST /api/orders` con `Authorization: Bearer` (la orden queda asociada al usuario).
5. Pago: `POST /api/orders/{publicId}/payments` con `{"provider":"CARD"}`. El monto se toma del total de la orden.
6. Captura: `PATCH /api/payments/{paymentPublicId}/capture` con `{}` o sin body; el back genera `SIM-...`.
7. Confirmación: `GET /api/orders/{publicId}` es público.

Después del checkout el carrito queda `CHECKED_OUT`. Para volver a comprar, el invitado debe crear otro carrito; el usuario autenticado obtiene uno nuevo automáticamente.

El pago requiere JWT. Una orden de invitado se puede pagar con cualquier usuario autenticado que conozca el `publicId`; por eso se recomienda loguearse antes del checkout. Si se necesita una regla más estricta, se puede exigir login en `POST /api/orders` o vincular la orden invitada al usuario.

### CORS

El back ya tiene CORS habilitado para todos los orígenes en desarrollo, con todos los métodos y headers, y expone `Location`. Usa `allowCredentials=false`, así que el JWT va en `Authorization: Bearer` (no cookies). El proxy de Vite es opcional; también se puede llamar directo a `http://localhost:8080`.

### Moneda y marca

La moneda de las órdenes y pagos es **ARS**; el front puede formatear con `Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS' })`. La marca visible es **Etiqueta** (configurable en el remitente del mail con `APP_MAIL_FROM_NAME`).

### Variantes

Hoy no hay talles ni colores: cada producto tiene un solo `stock`. El catálogo demo usa stock mayor a 1, así que el front puede mostrar selector de cantidad. Si un producto es pieza única, se carga con `stock = 1` y el front debe limitar la cantidad a 1.

## Errores

Los errores controlados usan `ProblemDetail` (RFC 9457):

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/products",
  "errors": {
    "name": "Name cannot be null nor empty or just spaces",
    "price": "Price must be positive"
  }
}
```

| Código | Cuándo |
|---|---|
| `200 OK` | Consultas, actualizaciones y transiciones exitosas |
| `201 Created` | Creación de producto, carrito, orden, pago o envío |
| `204 No Content` | Eliminación exitosa |
| `400 Bad Request` | Validación, JSON mal formado, parámetros faltantes, carrito vacío |
| `401 Unauthorized` | Falta token o credenciales inválidas |
| `403 Forbidden` | Token válido sin permisos sobre el recurso |
| `404 Not Found` | Producto, carrito, orden, pago o envío inexistente |
| `405 Method Not Allowed` | Método HTTP no soportado |
| `409 Conflict` | Stock insuficiente, estado inválido, email duplicado, conflicto de datos u optimistic locking |
| `500 Internal Server Error` | Error inesperado |

## Concurrencia y stock

- `Product`, `Cart`, `Order`, `Payment`, `Shipment` y `User` usan `@Version` para bloqueo optimista.
- El checkout bloquea el carrito con `PESSIMISTIC_WRITE` para evitar dos checkouts simultáneos.
- El descuento de stock usa un `UPDATE` atómico:

```sql
UPDATE products
   SET stock = stock - :quantity
 WHERE id = :productId
   AND stock >= :quantity;
```

Si el update afecta 0 filas, se lanza `InsufficientStockException` y la transacción hace rollback.

- Al cancelar una orden, se repone el stock con otro `UPDATE` atómico.

## Testing

Los tests usan H2 en memoria y no requieren Docker ni MySQL.

```bash
./mvnw clean test
```

Cobertura actual: **124 tests**.

| Clase | Tests | Cobertura |
|---|---|---|
| `ProductServiceImplTest` | 19 | Filtros por precio, categoría y audiencia, orden, paginación, búsqueda, CRUD |
| `CartServiceImplTest` | 18 | Creación, ítems, cantidades, stock, merge invitado, vaciado, estados |
| `CategoryServiceImplTest` | 1 | Listado de categorías ordenado por nombre |
| `OrderServiceImplTest` | 10 | Checkout, totales, snapshots, stock, confirmación, cancelación |
| `PaymentServiceImplTest` | 11 | Creación, monto, captura, reembolso, fallo, estados |
| `ShipmentServiceImplTest` | 9 | Creación, despacho, entrega, cancelación, dirección |
| `InventoryServiceImplTest` | 8 | Validación y ajuste de stock |
| `AuthServiceImplTest` | 5 | Registro, login, merge de carrito, credenciales |
| `UserServiceImplTest` | 3 | Registro, email duplicado, búsqueda |
| `AdminBootstrapTest` | 6 | Creación idempotente del primer `ADMIN`, configuración incompleta y password corta |
| `ApiIntegrationTest` | 19 | HTTP real, seguridad, OpenAPI/Actuator, validación, filtros, categorías, flujo invitado |
| `AuthenticatedFlowIntegrationTest` | 3 | Merge, orden, pago, envío y aislamiento entre usuarios |
| `CartOrderFlowIntegrationTest` | 3 | Flujo carrito → checkout → cancelación y rollback |
| `ResendEmailServiceTest` | 4 | Email deshabilitado, sin API key, envío correcto y falla del proveedor |
| `FlywayMigrationTest` | 4 | Migraciones V1–V5 sobre H2 en modo MySQL |
| `BackendJavaApplicationTests` | 1 | Carga del contexto |

Para ejecutar una clase puntual:

```bash
./mvnw -Dtest=AuthenticatedFlowIntegrationTest test
```

## Docker

El `Dockerfile` usa build multi-stage (`eclipse-temurin:25-jdk` → `eclipse-temurin:25-jre`) y ejecuta la app con un usuario no root.

`docker-compose.yml` levanta:

- `mysql`: MySQL 8.4 con healthcheck y volumen persistente.
- `app`: la aplicación, esperando a que MySQL esté healthy, con `./media` montado en `/app/media`.

```bash
docker compose up --build -d
docker compose ps
docker compose logs -f app
docker compose down
```

## CI

`.github/workflows/ci.yml` ejecuta en GitHub Actions:

1. Build y tests con JDK 25 (`./mvnw -B clean verify`).
2. Build de la imagen Docker.

## Compilar y ejecutar

```bash
# Compilar y ejecutar tests
./mvnw clean package

# Compilar sin tests
./mvnw -DskipTests package

# Ejecutar el jar generado
java -jar target/backend_java-0.0.1-SNAPSHOT.jar

# Ejecutar en modo desarrollo
./mvnw spring-boot:run
```

En Windows usar `mvnw.cmd`.

## Exportar el proyecto

`exportar-proyecto.sh` genera un único archivo de texto con cada directorio, sus archivos y el contenido:

```bash
bash exportar-proyecto.sh
# genera exportacion-proyecto.txt en la raíz

bash exportar-proyecto.sh /ruta/salida.txt
```

Omite `.git`, `target`, `node_modules`, archivos binarios, `.env` y artefactos generados. Desde Windows con WSL:

```powershell
wsl -e bash ./exportar-proyecto.sh
```
