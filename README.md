# Cotizador y control de stock para ferreterías

Aplicación web para que una ferretería pequeña administre su catálogo, controle el stock y envíe cotizaciones profesionales por PDF o WhatsApp, todo desde el celular o la computadora.

[![CI](https://github.com/PoolRamoss/ferreteria-cotizador/actions/workflows/ci.yml/badge.svg)](https://github.com/PoolRamoss/ferreteria-cotizador/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.5-6db33f)
![React 19](https://img.shields.io/badge/React-19-61dafb)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-336791)

## Probar en 2 minutos

Solo necesitas [Docker](https://docs.docker.com/get-docker/) con Compose.

1. **Clonar**
   ```bash
   git clone https://github.com/PoolRamoss/ferreteria-cotizador.git && cd ferreteria-cotizador
   ```
2. **Copiar la configuración** (ya trae valores de desarrollo, no hay que editar nada)
   ```bash
   cp .env.example .env
   ```
3. **Levantar todo** (base de datos, API y web)
   ```bash
   docker compose up
   ```

Cuando los tres servicios estén listos, abre **<http://localhost:3000>** e ingresa con el usuario demo:

| Usuario | Contraseña |
|---|---|
| `admin@demo.com` | `demo1234` |

> La primera vez Docker descarga imágenes y compila el proyecto, así que puede tardar unos minutos; los siguientes arranques toman segundos. La base de datos se llena sola con 44 productos, clientes y 8 cotizaciones de ejemplo.

Documentación interactiva de la API (Swagger): <http://localhost:8080/swagger-ui.html>

Para detener todo: `Ctrl+C`. Para empezar de cero (borra los datos): `docker compose down -v`.

## Capturas

| Panel | Cotización |
|---|---|
| ![Panel con ventas del mes, stock bajo y cotizaciones pendientes](docs/capturas/panel.png) | ![Detalle de una cotización con totales, WhatsApp y PDF](docs/capturas/cotizacion.png) |

| Productos | Stock |
|---|---|
| ![Catálogo de productos con alertas de stock](docs/capturas/productos.png) | ![Registro de entradas y salidas de stock](docs/capturas/stock.png) |

| En el celular |
|---|
| <img src="docs/capturas/movil.png" alt="Panel en el celular con navegación inferior" width="300"> |

## Funciones

- **Productos**: alta, edición y baja con código (**se genera solo** según la categoría, ej. `CEM-004`, aunque puedes escribir el tuyo), nombre, categoría, unidad de medida (unidad, kg, bolsa, metro, litro, galón, balde, caja, rollo, par, m², plancha), costo, precio de venta, stock actual y stock mínimo. Búsqueda por nombre o código y filtros por categoría y por stock bajo.
- **Control de stock**: entradas y salidas con motivo, nota y fecha. El stock **se calcula a partir de los movimientos** (no se edita a mano), con historial filtrable y **alerta visible de stock bajo**.
- **Cotizaciones**: cliente (nombre y teléfono), productos con cantidad, **descuento por línea**, **IGV 18 %** y total en soles (S/). Estados: borrador, enviada, aceptada y rechazada.
- **Aceptar descuenta el stock automáticamente**, en una sola operación: si falta stock en cualquier producto, no se descuenta nada y se indica cuál falta.
- **PDF** con aspecto limpio: logo ficticio, número correlativo (`COT-0001`) y validez de 7 días.
- **Enviar por WhatsApp**: abre `wa.me` con el resumen de la cotización ya escrito.
- **Panel**: ventas del mes, productos con stock bajo, cotizaciones pendientes y los 5 productos más cotizados.
- **Acceso** con JWT. Interfaz en español y responsive (barra inferior en celular, menú lateral en escritorio).

## Reglas de negocio

| Tema | Regla |
|---|---|
| Totales | `línea = cantidad × precio × (1 − descuento %)` · `subtotal = Σ líneas` · `IGV = 18 % del subtotal` · `total = subtotal + IGV`. Todo con `BigDecimal` y redondeo a 2 decimales (mitad hacia arriba). Los precios de producto no incluyen IGV. |
| Estados | `Borrador → Enviada → Aceptada / Rechazada`. Solo se edita o elimina un borrador; aceptada y rechazada son finales. |
| Presentaciones | Cada presentación es su propio producto con su stock y precio (ej. «Pintura látex galón» y «Pintura látex balde 4 gal»). Es lo habitual en ferreterías pequeñas; las conversiones entre presentaciones quedan fuera de esta versión. |
| Cantidades | Solo kg, metro, litro y m² admiten decimales; el resto (unidad, bolsa, caja, par, rollo, galón, balde, plancha) va en enteros, en cotizaciones y movimientos. |
| Ventas del mes | Suma las cotizaciones **aceptadas** del mes (con IGV). Las salidas por venta directa descuentan stock pero no tienen precio, así que no entran en este total. |
| Stock | Stock actual = entradas − salidas. Nunca queda en negativo, ni siquiera con operaciones simultáneas (se bloquea la fila del producto durante la salida). |
| Aceptar | Valida el stock de **todas** las líneas y descuenta todo o nada, dentro de una transacción. Aceptar dos veces la misma cotización no descuenta dos veces. |
| Historial | Cada línea guarda el nombre y precio del momento: cambiar el catálogo no altera cotizaciones anteriores. |

El mismo cálculo de totales existe en el frontend (para mostrar el total mientras se edita) y en el backend (quien manda); ambos se prueban con los mismos casos.

## Stack

- **Backend**: Java 21, Spring Boot 3.5 (Web, Data JPA, Security, Validation), PostgreSQL 16, Flyway, JWT (jjwt), OpenPDF, springdoc-openapi.
- **Frontend**: React 19, Vite, TypeScript, React Router, TanStack Query, React Hook Form + Zod, CSS propio mobile-first.
- **Infraestructura**: Docker Compose (PostgreSQL + API + nginx que sirve la web y hace proxy de `/api`).
- **Calidad**: pruebas unitarias y de integración con PostgreSQL real (Testcontainers), Vitest + Testing Library, GitHub Actions.

## Estructura del proyecto

```
.
├── docker-compose.yml        # db + backend + frontend
├── .env.example              # variables de desarrollo (copiar a .env)
├── backend/                  # API REST (Spring Boot)
│   ├── Dockerfile
│   └── src/main/java/com/ferrecotiza/
│       ├── auth/             # login, JWT, filtro de seguridad
│       ├── product/          # catálogo, categorías y búsqueda
│       ├── stock/            # movimientos y reglas de stock
│       ├── customer/         # clientes
│       ├── quotation/        # cotizaciones, estados y calculador de totales
│       ├── pdf/              # generación del PDF
│       ├── dashboard/        # métricas del panel
│       ├── seed/             # datos de ejemplo del primer arranque
│       ├── config/           # seguridad, OpenAPI, reloj
│       └── common/           # errores de API en español
│   └── src/main/resources/db/migration/   # migraciones Flyway (V1..V4)
├── frontend/                 # SPA (React + Vite + TypeScript)
│   ├── Dockerfile, nginx.conf
│   └── src/{api,auth,components,pages,lib,styles}
└── docs/capturas/            # imágenes del README
```

## API

Todos los endpoints (salvo el login) requieren `Authorization: Bearer <token>`. El detalle completo está en Swagger.

| Recurso | Endpoints principales |
|---|---|
| Autenticación | `POST /api/auth/login` · `GET /api/auth/me` |
| Productos | `GET/POST /api/products` · `GET/PUT/DELETE /api/products/{id}` · `GET /api/categories` |
| Stock | `POST/GET /api/stock/movements` · `GET /api/stock/low` |
| Clientes | `GET/POST /api/customers` |
| Cotizaciones | `GET/POST /api/quotations` · `GET/PUT/DELETE /api/quotations/{id}` · `POST /{id}/send` · `/accept` · `/reject` · `GET /{id}/pdf` |
| Panel | `GET /api/dashboard` |

Los errores siguen el formato RFC 7807 con mensajes en español y, en validaciones, el detalle por campo (`errors`).

## Desarrollo

```bash
# 1) Base de datos con el puerto publicado en 127.0.0.1:5432 (solo para desarrollo)
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d db

# 2) Backend (Java 21 y Maven) en http://localhost:8080
cd backend
DB_PASSWORD=ferreteria_dev_2026 JWT_SECRET=$(openssl rand -hex 32) APP_SEED_DEMO=true mvn spring-boot:run

# 3) Frontend con recarga en caliente (proxy de /api al backend) en http://localhost:5173
cd frontend
npm install
npm run dev
```

Pruebas:

```bash
cd backend  && mvn verify                       # necesita Docker (Testcontainers levanta PostgreSQL)
cd frontend && npm run typecheck && npm test
```

## Variables de entorno (`.env`)

| Variable | Para qué sirve | Valor de ejemplo |
|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Credenciales de la base de datos | de desarrollo, ficticias |
| `JWT_SECRET` | Firma de los tokens (mínimo 32 caracteres) | **cámbiala si despliegas fuera de tu máquina** |
| `APP_SEED_DEMO` | Carga los datos de ejemplo si la base está vacía | `true` |
| `WEB_PORT` / `API_PORT` | Puertos publicados en tu máquina | `3000` / `8080` |

## Problemas frecuentes

- **El puerto 3000 u 8080 está ocupado**: cambia `WEB_PORT` o `API_PORT` en `.env` y vuelve a ejecutar `docker compose up`.
- **Quiero los datos de ejemplo otra vez**: `docker compose down -v && docker compose up` (borra la base y la recrea).
- **Cambié algo del código**: `docker compose up --build`.

## Datos de ejemplo

Todo lo que aparece en la aplicación es ficticio: negocio, clientes, teléfonos, RUC y precios. El logo del PDF es un dibujo vectorial genérico.

## Licencia

[MIT](LICENSE)

---

## ¿Necesitas algo así para tu negocio?

Desarrollo aplicaciones web a medida: cotizadores, control de inventario, paneles y sistemas internos para pequeños negocios. Si quieres algo como esto adaptado a tu ferretería o a tu rubro, escríbeme por WhatsApp:

**[💬 Escribir por WhatsApp](https://wa.me/51988194594)**
