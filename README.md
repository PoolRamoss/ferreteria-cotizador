# Cotizador y control de stock para ferreterías

Aplicación web para que una ferretería pequeña administre su catálogo, controle el stock y envíe cotizaciones profesionales por PDF o WhatsApp, todo desde el celular o la computadora.

[![CI](https://github.com/PoolRamoss/ferreteria-cotizador/actions/workflows/ci.yml/badge.svg)](https://github.com/PoolRamoss/ferreteria-cotizador/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.5-6db33f)
![React 19](https://img.shields.io/badge/React-19-61dafb)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-336791)

## Probar en 2 minutos

Solo necesitas [Docker](https://docs.docker.com/get-docker/) con Compose.

```bash
git clone https://github.com/PoolRamoss/ferreteria-cotizador.git
cd ferreteria-cotizador
cp .env.example .env      # ya trae valores de desarrollo, no hay que editar nada
docker compose up         # base de datos + API + web
```

Cuando veas que los tres servicios están listos (la primera vez tarda unos minutos), abre **<http://localhost:3000>** e ingresa con el usuario demo:

| Usuario | Contraseña |
|---|---|
| `admin@demo.com` | `demo1234` |

> La primera vez Docker descarga imágenes y compila el proyecto, así que puede tardar unos minutos; los siguientes arranques toman segundos. La base de datos se llena sola con más de 40 productos, clientes y 8 cotizaciones de ejemplo (todo ficticio).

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

## Cómo se usa (recorrido de 5 minutos)

Pensado para quien atiende una ferretería: no hace falta saber de sistemas. Con los datos de ejemplo ya cargados, prueba este recorrido:

1. **Mira el Panel.** Al ingresar ves las ventas del mes, cuántos productos tienen poco stock, las cotizaciones por cerrar y lo que más se cotiza.
2. **Revisa el stock bajo.** Entra a **Stock**: arriba aparecen los productos que llegaron a su mínimo. Toca uno y registra una **Entrada** con motivo «Compra a proveedor» (por ejemplo, cuando llega mercadería).
3. **Crea un producto.** En **Productos → + Nuevo producto** escribe el nombre, elige categoría y unidad (bolsa, kg, galón, caja…), costo y precio **sin IGV**. El **código se genera solo** (ej. `PIN-011`). Si ya tienes stock, anótalo en «Stock inicial».
4. **Haz una cotización.** En **Cotizaciones → + Nueva cotización**: busca o crea al cliente (nombre y celular), busca cada producto, escribe la cantidad y, si quieres, un **descuento %** por línea. El subtotal, el IGV (18 %) y el total se calculan mientras escribes. Guarda: queda como **Borrador**.
5. **Envíala.** En el detalle usa **Enviar por WhatsApp** (abre el chat con el resumen ya escrito y la marca como *Enviada*) o **Descargar PDF**.
6. **Registra la respuesta del cliente.**
   - **Cliente aceptó**: el sistema descuenta el stock de todos los productos de una vez. Si algo no alcanza, no descuenta nada y te dice qué falta.
   - **Cliente rechazó**: la cotización se cierra y el stock no cambia.
7. **Comprueba el resultado.** En **Stock → Historial** verás las salidas con el motivo «Cotización aceptada», y el Panel suma la venta del mes.

```
Producto con stock ──▶ Cotización (Borrador) ──▶ Enviada ──▶ Cliente aceptó ──▶ Stock descontado + venta del mes
                                                      └────▶ Cliente rechazó ──▶ Se cierra, stock intacto
```

**Conceptos que conviene saber**

- **El stock no se escribe a mano**: sube con las *entradas* (compras, devoluciones, ajustes) y baja con las *salidas* (cotizaciones aceptadas, ventas directas, mermas). Así siempre se sabe de dónde salió cada número.
- **Cada presentación es un producto**: «Pintura galón» y «Pintura balde 4 gal» se registran por separado, cada una con su stock y su precio.
- **Cantidades**: kg, metro, litro y m² aceptan decimales (2,5 kg); las demás unidades, solo enteros.
- **¿Te equivocaste al aceptar?** Repón el stock con una entrada «Devolución de cliente» en la pestaña Stock.
- **Una cotización vence a los 7 días**, pero aun vencida se puede aceptar.

> **Sobre la demo:** los clientes de ejemplo tienen teléfonos ficticios. Si pruebas «Enviar por WhatsApp», crea primero un cliente con **tu propio número** para que el mensaje llegue a ti y no a un desconocido. Hay un único usuario administrador; no hay roles ni facturación electrónica (ver «Fuera de alcance»).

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
│   └── src/main/resources/db/migration/   # migraciones Flyway (V1..V6)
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

## Fuera de alcance (esta versión)

Varios usuarios con roles, facturación electrónica (SUNAT), pagos, conversión automática entre presentaciones (caja ↔ unidad) y anular una cotización ya aceptada. Son los siguientes pasos naturales si el negocio lo necesita.

## Antes de publicarlo en internet

Esta demo está pensada para correr en tu computadora. Si la despliegas en un servidor: cambia `JWT_SECRET` y `POSTGRES_PASSWORD` en `.env`, ten presente que la contraseña del usuario `admin@demo.com` es pública (aún no hay pantalla para gestionar usuarios) y sirve la web detrás de HTTPS.

## Problemas frecuentes

- **`docker` no se reconoce o no arranca**: instala [Docker Desktop](https://docs.docker.com/get-docker/) (Windows/Mac) o Docker Engine (Linux) y ábrelo antes de ejecutar los comandos.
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
