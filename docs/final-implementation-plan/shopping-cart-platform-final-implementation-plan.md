# Plan de implementación final — Shopping Cart Platform

> Estado: hoja de ruta consolidada para ejecutar incrementalmente el diseño
> final. Cada fase debe compilar, probarse y dejar un incremento ejecutable.

## 1. Propósito y reglas de ejecución

Este plan convierte el diseño final y el feedback técnico en entregas pequeñas.
Las prioridades son: corrección funcional, contrato claro, integridad de datos,
pruebas, seguridad y después escalabilidad. No se implementan todos los patrones
ni toda la infraestructura de una vez.

Reglas:

- Antes de cada incremento, confirmar alcance y contrato; no inventar campos o
  transiciones mientras se codifica.
- Modificar esquemas solo con migraciones versionadas. Nunca editar un
  changeset aplicado ni enlazar `liquibase:update` al build normal.
- Mantener secretos fuera de Git y separados por servicio/esquema.
- Construir y probar en pasos pequeños; verificar éxito y casos negativos.
- No hacer llamadas remotas dentro de una transacción de base de datos.
- No usar `@Async`, executors propios, locks en memoria o reintentos genéricos
  sin un caso de uso, límites y estrategia de fallo definidos.
- Mantener los documentos de feedback y diseño de datos como entradas de
  trazabilidad; las decisiones aprobadas nuevas se reflejan en los dos planes
  finales antes de cambiar contratos.

## 2. Estado observado y alcance del repositorio

Al consolidar este plan:

- El backend Maven está bajo `app/backend/shopping-cart-api`, usa Java release
  27 y Spring Boot 4.2.0 según los POM actuales.
- Existe código de `product-service` y `api-gateway`; el módulo Product compila.
  Los demás servicios están definidos en el plan y/o en el parent Maven, pero
  sus directorios de implementación todavía no están presentes en el árbol
  inspeccionado.
- `migrations/oracle` contiene changelogs por servicio y
  `migrations/mongodb` contiene el ejecutor de Cart; validar estado real de cada
  esquema antes de aplicar cambios.
- Product tiene entidades, DTOs, mappers, filtros, specification y servicios
  en progreso; controller, import/export, seguridad integrada y pruebas de
  aceptación deben cerrarse/validarse antes de considerarlo terminado.
- El frontend Angular/React está previsto en el repositorio; su integración
  ocurre después de estabilizar contratos backend.

Este estado es una línea base, no una afirmación de que todos los módulos estén
listos. Revalidarlo al iniciar cada fase.

### Cobertura actual del feedback en código

Los planes finales incluyen el feedback como objetivos de implementación y
práctica, pero eso no significa que la aplicación ya cubra todos esos temas. En
el estado del repositorio revisado:

| Tema del feedback | Estado en el código |
|---|---|
| Product CRUD, validación, DTOs, filtros, paginación y persistencia Oracle | Parcial/en desarrollo; módulo compila, pero faltan pruebas de aceptación y autorización integrada |
| Concurrencia optimista | Parcial en Product mediante `@Version`; falta probar conflictos concurrentes reales |
| Streaming seguro de archivos grandes | Pendiente; exportación aún no implementada |
| Importación de productos | Pendiente y derivada del requisito de archivos; requiere aprobar su contrato |
| Autenticación, JWT y autorización por roles | Pendiente en servicios; necesario antes de exponer rutas administrativas |
| Redis y consistencia de caché | Pendiente |
| MongoDB avanzado y Cart Service | Pendiente |
| Inventory, Order/Checkout y Payment | Pendiente |
| Kafka, Inbox/Outbox y Notification | Pendiente |
| Pruebas MockMvc, Testcontainers, WireMock y carga/concurrencia | Pendiente de verificar/implementar para los casos del feedback |
| Angular/RxJS, seguridad frontend y rendimiento UI | Fuera de los módulos backend inspeccionados; validar en los proyectos frontend |
| Diagnóstico de producción, profiling, Docker/CI/CD/Kubernetes | Pendiente |

Por tanto, el código actual no cubre todavía el feedback completo. Esta matriz
evita confundir cobertura documental con funcionalidad implementada y se debe
actualizar junto con cada fase, después de inspeccionar código y ejecutar sus
pruebas.

## 3. Secuencia de fases

### Fase 0 — Congelar el diseño y preparar el entorno

- Revisar los dos planes finales; registrar las decisiones pendientes como
  bloqueos antes de desarrollar funcionalidad dependiente.
- Confirmar JDK/Maven efectivos, módulos del reactor y comandos de build/test.
- Revisar migraciones con `status`, `validate` y SQL generado; no ejecutar
  `dropAll` contra datos persistentes.
- Confirmar esquemas Oracle propietarios, perfiles Liquibase y variables
  locales; separar credenciales administrativas de las credenciales de servicio.
- Definir contratos API/error, nomenclatura, OpenAPI si se adopta, logging y
  health/readiness básicos.

**Salida:** compilación base reproducible, ambientes locales documentados,
modelos y cambios de esquema revisados.

### Fase 1 — Completar Product Service (administración local)

- Cerrar CRUD de producto, categoría activa, imágenes por URL, DTOs, validación,
  mapper, filtros `name/sku/categoryId/status/minPrice/maxPrice`, Specification
  y respuesta paginada.
- Asegurar versiones optimistas, soft delete, unicidad SKU, categoría activa y
  única imagen principal.
- Validar allow-list de sort y límites de paginación en el servicio; evitar
  N+1 con EntityGraph/proyecciones específicas.
- Mantener los endpoints administrativos limitados al entorno local mientras
  Auth todavía no esté integrado; no exponerlos externamente sin protección.
- Definir contrato de importación/exportación antes del código: CSV/encoding,
  columnas, create/upsert, categorías, atomicidad/errores, límites, job
  asíncrono y staging. No inventar el comportamiento.
- Implementar exportación solo tras aprobación: `GET`, autorización admin,
  filtros consistentes, streaming por bloques, memoria acotada, filename seguro,
  protección CSV injection, cancelación/timeouts y pruebas de archivo grande.
- Implementar importación solo tras aprobación: `POST multipart`, parser
  streaming, validación por fila, límites, commits por lote o job durable según
  decisión, resultado idempotente y reporte de errores.

**Pruebas mínimas:** create/read/update/deactivate, versiones obsoletas,
SKU duplicado, categoría inactiva, filtrado por rol/estado, límites/sort,
paginación, N+1, import/export con archivo pequeño y grande, CSV malformado,
contenido hostil, desconexión de cliente y rollback.

**Salida:** contrato de producto estable y trazado al modelo Oracle.

### Fase 2 — Auth Service y autorización de catálogo

- Implementar usuarios/roles/permisos, hashing seguro, access/refresh tokens,
  expiración, renovación y revocación según el modelo aprobado.
- Proteger rutas mediante JWT y authorities. Implementar `ADMIN` y `CUSTOMER`;
  el Gateway no reemplaza la autorización de los servicios.
- Integrar autorización con Product Service: administración puede consultar
  estados permitidos; CUSTOMER solo `ACTIVE`, aunque intente cambiar el query.
- Probar login, tokens inválidos/expirados, renovación/revocación, acceso
  permitido/denegado y persistencia.
- Nunca registrar password/hash/token; limitar campos de auditoría.

**Salida:** identidad utilizable para proteger endpoints y probar visibilidad
por rol. No hacer pagos ni invocar Auth desde cada petición protegida.

### Fase 3 — Inventory Service

- Crear/actualizar stock y consultar disponibilidad.
- Diseñar reserva, confirmación y liberación con operaciones atómicas que no
  permitan existencias negativas.
- Aplicar optimistic locking o locking condicional respaldado por la base,
  incluyendo concurrencia real desde transacciones separadas.
- Implementar claves idempotentes e inbox/outbox. No añadir una tabla de
  movimientos hasta que su modelo y reglas estén aprobados.
- Validar que referencias lógicas a productos se resuelvan por API/contrato; no
  consultar `PRODUCT_SERVICE`.

**Pruebas:** dos compradores compiten por últimas unidades, reserva duplicada,
reintento, liberación/confirmación y caída a mitad de operación.

### Fase 4 — Cart Service (MongoDB)

- Implementar un carrito activo por usuario, lectura/actualización de ítems,
  cantidades y subtotal usando el modelo aprobado.
- Usar `$set`, `$inc`, operaciones atómicas de arrays, filtros posicionales e
  índices adecuados; evitar leer y reescribir todo el documento cuando no sea
  necesario.
- Medir consultas con `explain()`/`executionStats`; definir límites de items y
  reglas de precio (el precio autoritativo se valida al checkout).
- Probar duplicados, operaciones simultáneas, concurrencia condicional e
  idempotencia según el contrato.

### Fase 5 — Order Service y checkout

- Crear órdenes idempotentes con snapshots de SKU/nombre/precio/moneda y
  dirección; no depender del catálogo para reescribir historial.
- Coordinar la Saga: carrito -> orden PENDING -> reserva -> pago ->
  confirmación; persistir estados que permitan reanudar/reconciliar.
- Implementar compensaciones: pago rechazado libera inventario y cancela; pago
  aprobado con fallo posterior requiere recuperación/reembolso.
- Usar `IDEMPOTENCY_KEYS`, `INBOX_EVENTS` y `OUTBOX_EVENTS` transaccionalmente.
- Timeouts no significan automáticamente fallo: consultar estado antes de
  repetir la acción.

**Salida:** flujo checkout reproducible y comprobable ante cada punto de fallo,
sin transacciones distribuidas ACID.

### Fase 6 — Payment Service

- Implementar solicitud/consulta de pago, transacciones y estados en Oracle.
- Proveedor simulado con resultados de aprobación, rechazo, fondos
  insuficientes, timeout y error técnico; no usar PAN/tarjetas reales.
- Proteger cobro frente a repetición con idempotencia persistente y hash de
  solicitud; contemplar resultado desconocido y reconciliación.
- Implementar outbox/inbox/eventos y definir reembolso como compensación.

### Fase 7 — Eventos y Notification Service

- Definir contratos versionados de eventos, keys de partición, topics,
  consumer groups, offsets y política de retención.
- Publicar solo desde Outbox; consumidores idempotentes con Inbox cuando se
  necesita deduplicación persistente.
- Configurar retry acotado, backoff y Dead Letter Topic; no bloquear una
  transacción HTTP esperando notificaciones.
- Implementar notificaciones solo para eventos aprobados, sin enviar emails
  reales en pruebas; controlar duplicación y acumulación de mensajes.

### Fase 8 — API Gateway y frontends

- Consolidar rutas públicas/protegidas, límites y validación JWT local;
  mantener autorización de dominio en cada servicio.
- Angular consume contratos estables: auth, catálogo, carrito, checkout,
  órdenes y resultado de pago. Usar paginación/virtualización para tablas
  grandes, cancelación de búsquedas y manejo seguro de tokens.
- Probar RxJS (`switchMap`, `concatMap`, etc.) según semántica, lifecycle,
  `AsyncPipe`/`takeUntilDestroyed`, OnPush/Signals, XSS/CSRF/CORS e interceptors.
- React es un cliente posterior del mismo contrato, no otro backend.

### Fase 9 — Redis y rendimiento medido

- Establecer primero una línea base de latencia, throughput, consultas y pool.
- Añadir Redis en lecturas justificadas (inicialmente catálogo/productos) con
  TTL, key design e invalidación al cambiar producto/precio/estado.
- Definir comportamiento si Redis no está disponible y coherencia entre
  instancias. La base sigue siendo la fuente de verdad.
- Probar valores obsoletos, invalidación, cache stampede y recuperación.

### Fase 10 — Observabilidad, CI/CD y despliegue

- Añadir logs estructurados con correlation/trace ID, métricas y trazas sin PII,
  tokens ni datos sensibles.
- Medir tiempos HTTP/SQL, pool Hikari, uso de threads/heap/GC, consumo Kafka y
  retraso Outbox/Inbox; preparar diagnóstico HTTP 500, thread/heap dumps y
  profiling.
- Dimensionar HTTP executors y Hikari usando concurrencia, latencia, throughput,
  Ley de Little, límite Oracle y número total de réplicas; no aumentar pools
  indiscriminadamente.
- Añadir Dockerfiles y pipeline CI; luego Compose para entorno local y
  Kubernetes/Helm, Secrets/ConfigMaps, readiness/liveness y diagnóstico
  `kubectl`.

## 4. Estrategia transversal de pruebas

Por cada servicio:

1. Unit tests de reglas de dominio y mappers relevantes.
2. Pruebas de repositorio contra el motor real cuando importen dialecto,
   transacciones, constraints o locking (Oracle/Mongo Testcontainers cuando el
   entorno CI lo permita).
3. Pruebas web con MockMvc: contrato, validación, roles, status codes, errores
   y paginación.
4. Integración de cliente remoto con WireMock o servidor simulado.
5. Pruebas de concurrencia con transacciones independientes y sin `sleep` como
   mecanismo de sincronización.
6. Pruebas de fallos, retry, duplicados, timeouts, rollback y recuperación.
7. Build/test incremental del módulo afectado antes de ampliar a todo el reactor.

No considerar una prueba con mocks evidencia de locking Oracle ni de atomicidad
MongoDB.

## 5. Criterios globales de terminado

- Cada endpoint tiene contrato, autorización, DTO, validación y errores
  documentados.
- Persistencia respeta el esquema y migraciones propiedad del servicio.
- Los listados son paginados; las consultas y descargas grandes tienen uso de
  memoria acotado.
- Concurrencia/idempotencia están demostradas con pruebas apropiadas.
- Ningún servicio lee/escribe la base de otro.
- Builds y pruebas relevantes pasan; los fallos preexistentes se distinguen de
  los introducidos por la fase.
- Operaciones críticas son observables y recuperables sin revelar datos
  sensibles.
- El incremento se ejecuta localmente y sus instrucciones se mantienen al día.

## 6. Trazabilidad del feedback

| Feedback | Práctica/entrega |
|---|---|
| Java Core, concurrencia, ThreadLocal y async | Ejercicios con lifecycle, contención, timeouts y diagnósticos; async solo para tareas con caso claro |
| Pools, Hikari, Ley de Little y rendimiento | Medición/escenarios de carga en Fases 9–10 |
| Circuit breaker, retry, bulkhead, timeout | Clientes remotos en Order/Inventory/Payment con retry idempotente |
| Idempotencia, locking, Saga y Outbox | Inventory, Order, Payment y consumers |
| Streaming seguro de archivos grandes | Product export; memoria acotada, auth, headers, CSV injection, cancelación y pruebas de volumen |
| Spring, transacciones, N+1, tests | Cada vertical slice y sus gates de pruebas |
| MongoDB CRUD, updates, arrays, explain, aggregation | Fase Cart |
| Redis caché y consistencia | Fase 9, después de la línea base |
| Angular/RxJS, performance y seguridad | Fase 8 |
| Docker, Jenkins/CI, Kubernetes | Fase 10 |
| Code challenge y autonomía | Leer contrato, implementar incremental, compilar y probar escenarios exitosos/error en cada fase |

## 7. Fuentes consolidadas

- `../feedback/technical-interview-feedback.txt`
- `../feedback/comparacion-cv-vs-linkedin.txt`
- `../database-design-and-planning/Planificación y diseño de bases de datos.txt`
- `../database-design-and-planning/plan-implementacion-base-de-datos.md`
- Código y POMs bajo `../../app/backend/shopping-cart-api/` (estado a la fecha
  de revisión de este plan).
