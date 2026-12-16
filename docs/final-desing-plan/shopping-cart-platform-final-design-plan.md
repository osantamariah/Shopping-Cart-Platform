# Plan de diseño final — Shopping Cart Platform

> Estado: plan canónico de diseño. Reúne las decisiones de arquitectura y
> dominio provenientes del feedback técnico y del diseño de datos aprobado.

## 1. Propósito y fuentes

La plataforma es un proyecto incremental para practicar el diseño, desarrollo,
pruebas y operación de un flujo de compra distribuido. Debe ser funcional, pero
también permitir explicar las decisiones técnicas identificadas en el feedback.

Este plan consolida:

- `../feedback/technical-interview-feedback.txt`: competencias y escenarios
  técnicos a practicar.
- `../database-design-and-planning/Planificación y diseño de bases de datos.txt`
  y `../database-design-and-planning/plan-implementacion-base-de-datos.md`:
  propiedad de datos, esquemas, modelos, restricciones y migraciones aprobadas.

Este es el plan canónico para arquitectura, alcance y decisiones entre servicios.
Los documentos de datos se conservan como especificación de detalle de tablas,
campos, constraints y migraciones aprobadas; no son planes alternativos. Este
documento no cambia ese esquema por conveniencia de una interfaz.

## 2. Objetivos y límites

### Objetivos

- Implementar progresivamente una tienda con autenticación, catálogo,
  inventario, carrito, checkout, pagos simulados y notificaciones.
- Mantener límites claros de dominio y propiedad de datos por servicio.
- Practicar validación, concurrencia, idempotencia, resiliencia, pruebas,
  rendimiento y descarga segura de archivos grandes.
- Construir primero incrementos ejecutables y verificables; agregar
  infraestructura y abstracciones cuando exista un caso de uso.

### Límites

- No procesar tarjetas ni transacciones financieras reales. Payment Service usa
  un proveedor simulado; un proveedor externo en Sandbox se evaluará aparte.
- No crear transacciones ACID entre servicios ni acceder directamente a tablas
  de otro esquema.
- Redis es caché, nunca fuente de verdad.
- No guardar blobs de imágenes en Product Service; las imágenes son metadatos y
  URLs hasta definir almacenamiento de archivos.
- No incluir un servicio de almacenamiento compartido o despliegue Kubernetes
  en el primer incremento.

## 3. Arquitectura objetivo

```mermaid
flowchart LR
    UI[Angular / React] --> GW[API Gateway]
    GW --> AUTH[Auth Service]
    GW --> PROD[Product Service]
    GW --> INV[Inventory Service]
    GW --> CART[Cart Service]
    GW --> ORD[Order Service]
    GW --> PAY[Payment Service]
    ORD -->|REST: reservar / confirmar / liberar| INV
    ORD -->|REST: solicitar / consultar pago| PAY
    ORD -->|REST: leer carrito| CART
    PROD -. caché opcional .-> REDIS[(Redis)]
    AUTH --> ADB[(Oracle AUTH_SERVICE)]
    PROD --> PDB[(Oracle PRODUCT_SERVICE)]
    INV --> IDB[(Oracle INVENTORY_SERVICE)]
    CART --> MDB[(MongoDB shopping_cart)]
    ORD --> ODB[(Oracle ORDER_SERVICE)]
    PAY --> PAYDB[(Oracle PAYMENT_SERVICE)]
    INV --> KAFKA[(Kafka)]
    ORD --> KAFKA
    PAY --> KAFKA
    KAFKA --> NOTIFY[Notification Service]
```

La comunicación REST se reserva para respuestas necesarias durante el caso de
uso. Kafka desacopla eventos de negocio y notificaciones. Order Service
coordina checkout; Payment Service decide el resultado del pago; Inventory
Service es dueño de existencias y reservas.

## 4. Responsabilidades y propiedad de datos

| Componente | Responsabilidad | Persistencia |
|---|---|---|
| API Gateway | Entrada, rutas, validación inicial del JWT y límites de borde | Ninguna |
| Auth Service | Usuarios, credenciales, roles, permisos y tokens | Oracle `AUTH_SERVICE` |
| Product Service | Categorías, productos, precios vigentes e imágenes por URL | Oracle `PRODUCT_SERVICE` |
| Inventory Service | Stock, reservas e idempotencia; movimientos requieren diseño explícito | Oracle `INVENTORY_SERVICE` |
| Cart Service | Carritos y sus ítems | MongoDB `shopping_cart` |
| Order Service | Órdenes, snapshots comerciales y coordinación de checkout | Oracle `ORDER_SERVICE` |
| Payment Service | Pagos y transacciones con proveedor simulado | Oracle `PAYMENT_SERVICE` |
| Notification Service | Consumo de eventos y entrega de notificaciones | Sin base propia inicialmente |

Cada servicio es dueño exclusivo de sus datos. No hay claves foráneas, consultas
SQL ni joins entre esquemas de servicios. Las referencias cruzadas son IDs
lógicos que se validan por API/eventos cuando la regla de negocio lo requiere.
El esquema legado `ecommerce` no es parte de esta aplicación.

### Modelos aprobados en el diseño de datos

- **Auth:** `USERS`, `ROLES`, `USER_ROLES`, `PERMISSIONS`,
  `ROLE_PERMISSIONS`, `REFRESH_TOKENS`.
- **Product:** `CATEGORIES`, `PRODUCTS`, `PRODUCT_IMAGES`.
- **Inventory:** `INVENTORY_STOCK`, `INVENTORY_RESERVATIONS`,
  `INVENTORY_RESERVATION_ITEMS`, `IDEMPOTENCY_KEYS`, `OUTBOX_EVENTS`,
  `INBOX_EVENTS`.
- **Cart:** colección `carts`, un documento activo por usuario e ítems
  embebidos.
- **Order:** `ORDERS`, `ORDER_ITEMS`, `ORDER_ADDRESSES`, `ORDER_HISTORY`,
  `IDEMPOTENCY_KEYS`, `OUTBOX_EVENTS`, `INBOX_EVENTS`.
- **Payment:** `PAYMENTS`, `PAYMENT_TRANSACTIONS`, `IDEMPOTENCY_KEYS`,
  `OUTBOX_EVENTS`, `INBOX_EVENTS`.
- **Notification/Gateway:** sin esquema de negocio propio en la primera etapa.

Los tipos Oracle, longitudes, constraints, índices, auditoría histórica y seeds
son los especificados en el diseño de base de datos. Cada cambio posterior se
realiza con una migración nueva; no se edita un changeset aplicado.
El diseño v1 no incluye una tabla independiente de movimientos de inventario;
definirla y aprobarla antes de prometer historial de movimientos persistido.

## 5. Seguridad, roles y visibilidad del catálogo

- Auth Service autentica y emite JWT. El Gateway y cada servicio protegido
  validan el token; la autorización no depende solamente del Gateway.
- `ADMIN` puede administrar y consultar los estados del catálogo autorizados.
  `CUSTOMER` solo puede consultar productos `ACTIVE`.
- El servidor aplica la visibilidad según la identidad/rol autenticado. Un
  cliente no puede obtener productos no activos enviando `status=DRAFT` o
  `status=INACTIVE` como parámetro.
- `status` sí es un criterio de filtro útil para consultas autorizadas de
  administración; no existe un estado predeterminado implícito al crear un
  producto: la solicitud declara el estado.
- Una categoría inactiva no se puede asignar a un producto nuevo, reclasificar
  ni usar para activar un producto.
- Credenciales y claves se mantienen fuera del repositorio. Contraseñas se
  guardan con hash; tokens y secretos nunca se escriben en logs.
- Datos de prueba no deben habilitar envíos reales ni pagos reales.

## 6. API, DTOs y validación

- APIs JSON versionadas bajo `/api/v1`; las respuestas nunca exponen entidades
  JPA ni documentos internos.
- Controllers traducen HTTP a casos de uso; los servicios aplican reglas de
  negocio y transacciones. DTOs de request usan Jakarta Bean Validation;
  errores se normalizan mediante un handler central.
- Listados admiten filtros tipados, paginación y ordenamiento acotado. En Spring
  MVC, `@ModelAttribute` enlaza query parameters (`name`, `sku`, `categoryId`,
  `status`, `minPrice`, `maxPrice`) al `ProductFilter`; no se necesita un
  `Map` ni `ObjectMapper`.
- Las propiedades de orden se permiten por recurso mediante allow-list. Nunca
  se usan directamente nombres arbitrarios enviados por el cliente en una
  consulta. Página y tamaño tienen valores por defecto y tamaño máximo.
- Respuestas de validación son `400`, recurso inexistente `404`, conflicto de
  unicidad o versión `409`; no se exponen SQL, stack traces ni detalles internos.
- Producto: crear, obtener, actualizar y desactivar (soft delete). `DELETE`
  cambia el estado a `INACTIVE`, conserva la fila y retorna `204`. La versión
  esperada protege actualizaciones/desactivaciones contra escrituras obsoletas.
- Las rutas definitivas de catálogo/admin se fijarán en el contrato de API; no
  se duplicarán controllers para el mismo caso de uso sin una diferencia real
  de autorización o representación.

## 7. Concurrencia, transacciones y consultas

- Oracle usa transacciones locales cortas. `@Version` protege actualizaciones
  optimistas; el cliente recibe conflicto ante versión obsoleta o locking
  concurrente.
- Imágenes son parte del agregado producto: sus cambios validan la versión y
  fuerzan incremento de `Product.VERSION`. La restricción de Oracle garantiza
  como máximo una imagen principal.
- Inventory aplica actualizaciones atómicas que impiden stock negativo; locks
  se eligen según una invariante medida, no por defecto.
- Cart usa operaciones Mongo atómicas con versión/condición cuando corresponda.
- Operaciones críticas reintentables (checkout, reservas, pagos) usan
  idempotency keys persistidas y respuestas reproducibles.
- Eventos: el cambio de negocio y `OUTBOX_EVENTS` se confirman juntos; los
  consumidores deduplican con `INBOX_EVENTS`. Se asume entrega al menos una vez.
- Checkout usa Saga y compensaciones; ningún timeout de pago se reintenta a
  ciegas ni se supone éxito/fallo sin reconciliar el estado.
- Relaciones JPA se mantienen `LAZY`; se usan `EntityGraph`, proyecciones o
  queries explícitas en las lecturas que lo necesitan. `EAGER` no es una cura
  general para N+1. `open-in-view` permanece desactivado.
- Los servicios Spring singleton son stateless. No se protegen datos
  persistentes con locks en memoria, `synchronized` o mapas concurrentes.

## 8. Importación y exportación de productos

La descarga eficiente y segura de archivos grandes es un requisito explícito
del feedback. Los endpoints de importación se consideran una capacidad derivada
para administrar el catálogo y deben compartir controles y límites.

### Exportación

- Endpoint de administración, método `GET`, exporta el resultado de filtros
  autorizados a CSV UTF-8; el formato final del contrato queda sujeto a revisión.
- La respuesta se transmite progresivamente (`StreamingResponseBody` o
  mecanismo equivalente), sin materializar el catálogo completo en memoria.
  Leer en bloques acotados, definir timeout y cerrar recursos al terminar o si
  el cliente cancela la descarga.
- El nombre del archivo es generado por el servidor; enviar `Content-Type` y
  `Content-Disposition` seguros. No aceptar rutas/filename del cliente.
- Proteger contra CSV/formula injection al exportar valores que comiencen con
  caracteres interpretables por hojas de cálculo.
- La exportación requiere rol administrativo; auditar actor, filtros y
  resultado, sin guardar todo el contenido del archivo en logs.

### Importación

- Endpoint de administración `POST multipart/form-data`; parsear por streaming,
  no cargar el archivo entero en heap. Verificar tamaño, tipo/formato real,
  encoding, cabeceras, columnas, número de filas y límites de tiempo.
- Validar por registro usando las reglas del dominio y constraints Oracle.
  Informar fila/campo y resultado sin incluir secretos ni detalles internos.
- El contrato debe decidir si la importación crea solamente o también actualiza
  por SKU, cómo resuelve categorías (se recomienda `slug`) y si los errores
  permiten importación parcial o revierten el lote.
- Para lotes acotados, usar procesamiento y commits por bloques definidos.
  Para volúmenes grandes, usar job asíncrono con estado consultable y
  almacenamiento temporal compartido/durable; no usar memoria local como
  staging entre réplicas.
- Limitar concurrencia y conexiones para no agotar Hikari/Oracle; hacer el
  proceso idempotente o devolver claramente el resultado antes de reintentar.
- La carga de archivos de imagen queda fuera del alcance: solo se importan URLs.

Antes de implementar importación se aprobarán explícitamente formato/columnas,
política SKU, categorías, atomicidad/errores, límites y umbral síncrono/asíncrono.

## 9. Checkout y estados distribuidos

1. El usuario autenticado solicita checkout; Order obtiene el carrito y
   valida/recalcula el snapshot de nombre, SKU, precio y moneda.
2. Order crea una orden `PENDING` con clave idempotente.
3. Inventory reserva cantidades de forma atómica; si falla, Order cancela.
4. Si la reserva se confirma, Order solicita un pago idempotente a Payment.
5. Pago rechazado libera la reserva y cancela la orden.
6. Pago aprobado permite confirmar reserva y orden; fallos posteriores se
   recuperan/compensan, incluyendo reembolso cuando aplique.
7. Los eventos se publican desde outbox; Notification consume y deduplica.

Los estados y transiciones definitivos se documentan junto con las operaciones
de cada servicio; no se modifica una orden histórica cuando cambie el catálogo.

## 10. Práctica técnica derivada del feedback

El proyecto debe incluir ejercicios verificables, no solo dependencias:

- Java Core: ThreadLocal/limpieza, sincronización, atomics, executor,
  CompletableFuture, timeout, virtual threads según el JDK efectivo, dumps y
  profiling.
- Rendimiento: Ley de Little, latencia/throughput, pools HTTP y Hikari,
  despliegues con varias instancias y diagnóstico de saturación.
- Spring: proxy y propagación transaccional, rollback/self-invocation,
  validación, seguridad, N+1 y pruebas MockMvc/Oracle.
- MongoDB: updates atómicos de arrays, índices, `explain`, aggregation,
  consistencia y transacciones.
- Resiliencia: timeout, retry seguro, circuit breaker, bulkhead, fallback,
  idempotencia, Saga y outbox.
- Angular: RxJS, lifecycle/unsubscriptions, OnPush/Signals, paginación y
  virtualización, seguridad y diagnóstico con DevTools. React queda como
  frontend posterior que consume el mismo contrato.
- Operación: métricas/logs, Docker, CI/CD, probes y Kubernetes cuando los
  servicios estén estables.

## 11. Decisiones que requieren aprobación antes de expandir alcance

1. CSV y su esquema/columnas/versionado.
2. Importación create-only frente a upsert por SKU; tratamiento de SKU repetido.
3. Atomicidad, importación parcial y formato del reporte de errores.
4. Límites de tamaño/filas y cuándo una importación se convierte en job
   asíncrono; tecnología de staging compartido.
5. Ruta HTTP final y políticas de autorización diferenciadas para administración
   y catálogo CUSTOMER.
6. Retención, acceso y exposición de auditoría histórica, especialmente datos
   personales.

No añadir tarjetas reales, almacenamiento de imágenes, Redis, Kafka o
complejidad asíncrona al CRUD local hasta que la fase y el caso de uso definidos
lo requieran.
