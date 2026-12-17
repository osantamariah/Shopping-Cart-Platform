# Product Service

Product Service es propietario del catálogo y de los datos Oracle del esquema
`PRODUCT_SERVICE`. Este documento define el alcance v1 y la secuencia propuesta
de implementación, alineados con el diseño actual de base de datos.

## Alcance v1

- Crear, consultar, actualizar y desactivar productos.
- Consultar un catálogo paginado de productos activos.
- Administrar información de productos, categorías y metadatos de imágenes.
- Mantener un precio vigente y una moneda por producto.
- Validar las solicitudes y devolver errores HTTP consistentes.
- Persistir mediante Spring Data JPA y Oracle.
- Evitar actualizaciones perdidas cuando varias solicitudes modifican el mismo
  producto concurrentemente.

### Fuera del alcance v1

- Historial de precios, listas de precios, promociones o varios precios por
  producto.
- Subida o descarga de imágenes/archivos. Se almacenarán metadatos y URLs; la
  entrega de archivos grandes requiere una decisión posterior de almacenamiento.
- Importación/exportación masiva de productos. Antes de implementarla se deben
  definir el formato, los límites del archivo, la atomicidad y el reporte de
  errores por registro.
- Caché Redis, eventos Kafka, procesamiento asíncrono o llamadas a otros
  servicios. En esta fase Product Service no tendrá dependencias salientes.
- Implementación de autenticación. Los endpoints de administración serán solo
  para uso local mientras Auth Service no esté disponible; deberán protegerse
  antes de exponerlos fuera del entorno local.

## Modelo de datos

Las migraciones Liquibase de `migrations/oracle` definen estas entidades. La
columna `VERSION` de `PRODUCTS` está definida en el changeset de creación de la
tabla y los seeds la inicializan en `0`:

| Entidad | Responsabilidad y campos relevantes |
| --- | --- |
| `Product` | `id`, `sku` único, nombre, descripción, categoría, precio, moneda, estado, versión y timestamps |
| `Category` | `id`, `slug` único, nombre, descripción, indicador activo y timestamps |
| `ProductImage` | `id`, producto, URL de imagen, texto alternativo, orden y flag de imagen principal |

Usar IDs numéricos identity de Oracle y claves foráneas solo dentro del esquema.
Los demás servicios referenciarán los productos por ID; no consultarán ni harán
joins directos contra estas tablas.

Mantener el precio vigente en `Product` como decimal (`BigDecimal` en Java).
No crear una entidad `Price` mientras no existan requisitos de historial,
varias monedas/precios o precios programados. Validar precios no negativos,
monedas de tres caracteres y estados conocidos (`DRAFT`, `ACTIVE`, `INACTIVE`).
Verificar que la categoría exista y esté activa al crear, reclasificar o activar
un producto. El catálogo público solo mostrará productos activos.

### Política de eliminación

`DELETE /api/v1/products/{id}` desactivará el producto (`INACTIVE`) en vez de
borrar físicamente la fila. Así se conservan el historial de auditoría y la
identidad referenciada por futuros carritos y órdenes. La consulta de
administración podrá seguir obteniendo productos inactivos; estos no aparecerán
en el catálogo público.

## Propuesta de API

Usar JSON y endpoints versionados. Nunca exponer entidades JPA directamente.

| Operación | Endpoint | Resultado |
| --- | --- | --- |
| Crear producto | `POST /api/v1/products` | `201 Created`, respuesta y encabezado `Location` |
| Consultar/administrar producto | `GET /api/v1/products/{id}` | Detalle del producto |
| Listar/administrar productos | `GET /api/v1/products` | Resúmenes filtrables y paginados; incluye estados solicitados |
| Actualizar producto | `PUT /api/v1/products/{id}` | Representación actualizada |
| Desactivar producto | `DELETE /api/v1/products/{id}?expectedVersion={version}` | Soft delete y `204 No Content` |
| Consultar catálogo | `GET /api/v1/catalog/products` | Resúmenes activos con paginación |
| Consultar categorías | `GET /api/v1/categories` y `GET /api/v1/categories/{id}` | Categorías activas paginadas o detalle |
| Administrar metadatos de imágenes | `/api/v1/products/{productId}/images` | Listar, agregar, actualizar o eliminar imágenes por URL |

Los listados aceptan filtros como `name`, `sku`, `categoryId`, `status`,
`minPrice` y `maxPrice`, además de `page`, `size` y `sort`. El tamaño
predeterminado es 20 para productos y el máximo es 100. Los campos de orden
permitidos son propiedades escalares ordenables de producto y `category.name`;
no se permite ordenar por la descripción CLOB ni por la colección de imágenes.
El catálogo público siempre filtra por `ACTIVE`, aunque las consultas de
administración pueden solicitar productos en borrador o inactivos.

Las operaciones que modifican imágenes reciben `expectedProductVersion` como
parámetro de consulta y fuerzan el incremento de la versión del producto para
detectar actualizaciones concurrentes del agregado. Los endpoints de imágenes
solo administran metadatos y URLs; no transfieren archivos.

DTOs iniciales sugeridos: `CreateProductRequest`, `UpdateProductRequest`,
`ProductResponse`, `ProductSummaryResponse` y DTOs de categoría/imagen cuando
sean necesarios. Aplicar Jakarta Bean Validation en el límite HTTP, validar
reglas de negocio también en el servicio y conservar las restricciones Oracle
como última garantía de integridad.

## Comunicación entre servicios

En esta fase el frontend/API Gateway será el consumidor de la API de catálogo;
Product Service no llamará a Inventory, Cart, Order ni a otros servicios. Más
adelante, Cart u Order podrán consultar el catálogo mediante HTTP, nunca leyendo
el esquema Oracle directamente. Order deberá conservar una instantánea del
nombre/SKU/precio aplicado a la compra: una modificación futura del catálogo no
debe reescribir una orden histórica. Las llamadas/eventos entre servicios y su
resiliencia se diseñarán cuando se implementen esos flujos.

## Concurrencia y transacciones

Las actualizaciones requieren control optimista en la base de datos: varias
solicitudes o instancias del servicio no pueden coordinarse mediante locks en
memoria.

1. Definir `PRODUCTS.VERSION` como `NUMBER(10)`, no nulo y con valor por
   defecto `0` en el changeset de creación; inicializarla explícitamente en
   `0` en los seeds. Para aplicar este cambio en una base local desechable,
   ejecutar `dropall` y luego `update`; no modificar changesets ya aplicados en
   entornos persistentes.
2. Mapear la columna con `@Version` en la entidad JPA `Product`.
3. Incluir la versión en `ProductResponse` y exigir la versión esperada al
   actualizar. Una versión obsoleta debe producir `409 Conflict`.
4. Traducir también los fallos de optimistic locking de JPA/base de datos a
   `409 Conflict`: dos solicitudes pueden leer la misma versión antes de que
   cualquiera complete su actualización.
5. Mantener los cambios del producto y sus imágenes en una transacción de
   servicio. Los cambios en metadatos de imágenes también deberán validar o
   incrementar la versión del producto para que no se sobrescriban
   silenciosamente cambios concurrentes del agregado.

Los servicios Spring singleton deben ser stateless. No usar `synchronized`,
`ReentrantLock` ni `ConcurrentHashMap` para proteger datos persistidos: esos
mecanismos no coordinan instancias múltiples. Los locks pesimistas no se
justifican para la administración normal del catálogo; reevaluarlos solo ante
contención demostrada o una invariante que el control optimista no pueda
proteger.

El CRUD no requiere `CompletableFuture` ni un executor propio. La capacidad del
pool HTTP y del pool de conexiones Hikari se evaluará por separado cuando haya
carga medible; dimensionar conexiones considerando el límite Oracle y todas
las instancias, no solo una réplica. Aplicar timeouts/reintentos/circuit breaker
cuando exista una dependencia remota concreta, no para operaciones locales de
base de datos.

Usar `@Transactional` en las operaciones de servicio que modifican datos.
Mantener cortas las transacciones, no invocar otros servicios dentro de ellas y
no depender de self-invocation para activar los proxies transaccionales de
Spring. La unicidad de SKU y de imagen principal seguirá respaldada por las
restricciones de Oracle.

## Responsabilidades por capa

Mantener la primera implementación sencilla:

- `controller`: endpoints REST y DTOs HTTP.
- `service`: casos de uso, reglas de negocio y límites transaccionales.
- `repository`: repositorios Spring Data y consultas paginadas del catálogo.
- `entity`: modelo de persistencia JPA.
- `exception`: errores de dominio y traducción centralizada a HTTP.

Empezar con `Product`, `Category` y `ProductImage` y sus repositorios. Añadir
consultas específicas para SKU, categoría/estado y catálogo paginado; no cargar
listas completas.

Devolver errores de validación como `400 Bad Request`, recursos inexistentes
como `404 Not Found` y SKU duplicado o versión obsoleta como `409 Conflict`.
Usar `@RestControllerAdvice` y respuestas `ProblemDetail`; no revelar SQL,
stack traces ni mensajes internos al cliente.

## Secuencia de implementación

1. **Preparar persistencia:** verificar `VERSION` en el changeset de creación y
   en los seeds, configurar la conexión como propietario del esquema
   `PRODUCT_SERVICE` y verificar el cambio contra Oracle local. Mantener
   credenciales fuera del repositorio.
2. **Implementar persistencia:** crear entidades y repositorios, mapeando las
   restricciones existentes y el comportamiento de `@Version`.
3. **Implementar casos de uso:** crear, consultar, actualizar, listar catálogo
   y desactivar, con validaciones, transacciones cortas, comprobación de
   categoría y control de versión esperada.
4. **Exponer la API:** agregar controladores, DTOs, filtros/paginación y manejo
   centralizado de errores.
5. **Verificar:** añadir pruebas unitarias, web y de integración Oracle; luego
   ejecutar el servicio y probar los endpoints localmente.

## Pruebas iniciales

- **Unitarias de servicio:** creación correcta; producto/categoría inexistente;
  SKU duplicado; precio/estado inválido; exclusión de productos inactivos del
  catálogo; desactivación sin borrar físicamente.
- **Pruebas web con MockMvc:** validación de solicitudes, estado/`Location`,
  límites de paginación y formas de error `400`/`404`/`409`.
- **Integración con Oracle:** mapeos y restricciones, filtros/paginación,
  rollback transaccional y optimistic locking de JPA.
- **Prueba de concurrencia:** dos transacciones independientes leen la misma
  versión e intentan actualizar. Una debe confirmar y la obsoleta debe recibir
  conflicto. No coordinar la prueba mediante `Thread.sleep`.

Las pruebas unitarias con mocks no demuestran el comportamiento de locking en
Oracle. Mantener la prueba de optimistic locking como prueba de integración
contra Oracle; agregar Testcontainers solo si se necesita un entorno de
integración reproducible en CI.

## Criterios de finalización

- Contrato API y validaciones implementados sin exponer entidades.
- Productos y categorías persistidos en el esquema Oracle `PRODUCT_SERVICE`.
- Catálogo paginado que solo devuelve productos activos.
- Actualizaciones que detectan versiones obsoletas entre solicitudes
  concurrentes.
- Desactivación que conserva la fila y el historial de auditoría.
- Pruebas unitarias, web e integración Oracle para los escenarios anteriores.
- Ningún servicio accede directamente a las tablas de Product Service.
- Rutas de administración no expuestas fuera del entorno local hasta integrarse
  con el flujo de autenticación/autorización de la plataforma.

La propiedad de datos, convenciones de migración y el esquema aprobado están en
[el diseño de bases de datos](../../../../../../docs/Planificación%20y%20diseño%20de%20bases%20de%20datos.txt)
y [el plan de implementación de bases de datos](../../../../../../docs/plan-implementacion-base-de-datos.md).

## Code Coverage (Jacoco)

JaCoCo generates bytecode coverage reports for this service.

Run tests and generate the report for this service only:

```bash
mvn -pl api-parent/services/product-service verify
```

Or generate only the report after tests have run:

```bash
mvn -pl api-parent/services/product-service jacoco:report
```

To generate reports for all modules in the project, run from the repository root:

```bash
mvn verify
```

Reports:

- HTML (this service): `api-parent/services/product-service/target/site/jacoco/index.html`
- XML / CI (this service): `api-parent/services/product-service/target/site/jacoco/jacoco.xml`
- HTML per module: `<module>/target/site/jacoco/index.html`

Coverage is report-only; no thresholds are enforced. The goal is 100% coverage where possible.
