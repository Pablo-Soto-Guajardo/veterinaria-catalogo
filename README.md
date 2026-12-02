# Veterinaria San Marcos – Catálogo API (microservicio)

Microservicio dueño del **catálogo y del inventario**: categorías, productos y stock.
Es uno de los tres microservicios del backend:

| Microservicio | Puerto | Base de datos | Responsabilidad |
|---------------|--------|---------------|-----------------|
| veterinaria-auth | 8081 | `veterinaria_auth` | Usuarios, roles, login y JWT |
| **veterinaria-catalogo** | **8082** | **`veterinaria_catalogo`** | **Categorías, productos y stock** |
| veterinaria-ventas | 8083 | `veterinaria_ventas` | Compras, boletas y estados de órdenes |

Cada microservicio tiene su propia base de datos y se despliega por separado. Si Ventas se
cae, la tienda sigue mostrando productos y el administrador puede seguir gestionando el
catálogo; si Catálogo se cae, Auth y Ventas siguen funcionando (login, Mis compras, Órdenes).

| Dato | Valor |
|------|-------|
| Swagger | http://localhost:8082/swagger-ui/index.html |
| Tecnologías | Java 17, Spring Boot 4.1.2, Spring Security, Spring Data JPA, JJWT 0.12.6, springdoc 3.2.0 |

## Modelo de datos

```
CATEGORIA 1 ── N PRODUCTO
```

- `categoria` (id, nombre, descripcion, imagen)
- `producto` (codigo, nombre, categoria_id, presentacion, descripcion, precio, precio_oferta,
  stock, stock_critico, imagen, con_ventas)

`con_ventas` se marca cuando Ventas descuenta stock por primera vez. Así Catálogo aplica la
regla "no se elimina un producto vendido" sin consultar la base de otro microservicio.

## Comunicación con Ventas (inventario)

Ventas nunca toca esta base de datos: pide los cambios de stock por REST.

| Método | Ruta | Uso |
|--------|------|-----|
| POST | `/api/v1/inventario/reservas` | Revisa y descuenta stock en una transacción; devuelve el precio vigente y los datos de cada producto. Si no alcanza, responde `aprobada: false` con el motivo y no descuenta nada. |
| POST | `/api/v1/inventario/devoluciones` | Devuelve unidades (pago rechazado o venta anulada). |

- Se autentican con el header **`X-Api-Key`** = `SERVICIO_API_KEY` (clave compartida solo entre
  Catálogo y Ventas). Un usuario con JWT, incluso ADMIN, recibe 403.
- El descuento es un `UPDATE ... WHERE stock >= cantidad` atómico: dos compras simultáneas no
  pueden vender las mismas unidades. Funciona igual en MySQL, MariaDB y H2.

## Endpoints y permisos

| Método | Ruta | ADMIN | VENDEDOR | CLIENTE | Sin token |
|--------|------|:-----:|:--------:|:-------:|:---------:|
| GET | `/api/v1/categorias`, `/api/v1/categorias/{id}` | ✔ | ✔ | ✔ | ✔ |
| POST/PUT/DELETE | `/api/v1/categorias/**` | ✔ | 403 | 403 | 401 |
| GET | `/api/v1/productos` (`?categoria=`, `?oferta=true`, `?criticos=true`), `/api/v1/productos/{codigo}` | ✔ | ✔ | ✔ | ✔ |
| POST/PUT/DELETE | `/api/v1/productos/**` | ✔ | 403 | 403 | 401 |
| POST | `/api/v1/inventario/**` | 403 | 403 | 403 | 401 (solo con `X-Api-Key`) |

Reglas: la oferta debe ser menor que el precio; no se elimina una categoría con productos ni un
producto con ventas (`409`).

## Ejecutar en Windows (PowerShell)

Primero inicia **veterinaria-auth**. En otra terminal:

```powershell
$env:JWT_SECRET = Get-Content "$HOME\jwt_secret.txt"   # el mismo de Auth
$env:CATALOGO_DB_USER = "catalogo_app"
$env:CATALOGO_DB_PASSWORD = "TU_CLAVE"
.\mvnw.cmd spring-boot:run
```

En local, `SERVICIO_API_KEY` tiene un valor de desarrollo por defecto (el mismo en Ventas), así
que no hace falta definirlo. En producción es obligatorio.

Al iniciar por primera vez se cargan 6 categorías y 16 productos.

## Pruebas

```powershell
.\mvnw.cmd test
```

`CatalogoApiIntegrationTest` levanta el microservicio con H2: catálogo público, 401/403/201/409 por
rol, token de otro emisor, inventario sin clave (401), inventario con JWT de ADMIN (403), reserva y
devolución de stock, reserva sin stock suficiente y producto inexistente (404).
