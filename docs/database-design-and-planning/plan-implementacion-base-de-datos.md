# Plan de implementación de base de datos

## Objetivo

Implementar y verificar la persistencia de Oracle y MongoDB en incrementos pequeños y revisables. Este documento describe el flujo de ejecución; las entidades, campos, restricciones e índices aprobados permanecen en [Planificación y diseño de bases de datos.txt](./Planificaci%C3%B3n%20y%20dise%C3%B1o%20de%20bases%20de%20datos.txt).

Docker Compose queda fuera del alcance de esta etapa. Los contenedores actuales de Oracle y MongoDB son suficientes. Kafka y Redis no son necesarios para ejecutar migraciones de bases de datos.

## Propiedad y herramientas de migración

### Oracle

- Mantener el módulo Maven `migrations/oracle` como proyecto de Liquibase para Oracle, separado de las migraciones MongoDB.
- Mantener en ese módulo los changelogs Oracle, organizados por servicio.
- Asignar a cada servicio Oracle su propio usuario/esquema: `AUTH_SERVICE`, `PRODUCT_SERVICE`, `INVENTORY_SERVICE`, `ORDER_SERVICE` y `PAYMENT_SERVICE`.
- Mantener un único `changelog-master.xml` que incluya directamente los changelogs por tabla de los cinco servicios.
- Etiquetar cada changeset con el contexto de su servicio.
- No crear changesets sin contexto: Liquibase los ejecuta incluso cuando se selecciona un contexto de servicio.
- Ejecutar el mismo master como propietario del esquema seleccionado. Un solo master no implica un solo usuario de base de datos ni un único historial de Liquibase.
- Seleccionar usuario y contexto mediante uno de los perfiles Maven: `auth-service`, `product-service`, `inventory-service`, `order-service` o `payment-service`.
- Leer la contraseña desde la variable de entorno `DB_PASSWORD`; no guardar credenciales en el POM.
- No enlazar las actualizaciones de base de datos al ciclo normal de compilación Maven. Las migraciones requieren una ejecución explícita de Liquibase.

### MongoDB

- Cart Service es propietario de su base MongoDB y de su historial de migraciones.
- Mantener `migrate-mongo`, su configuración y las migraciones JavaScript versionadas en `migrations/mongodb/`, separadas del módulo Oracle y de la futura aplicación Cart Service.
- Ejecutar explícitamente las migraciones desde `migrations/mongodb/`; no ejecutarlas automáticamente al iniciar la aplicación.
- Liquibase no administrará MongoDB.

## Secuencia de aprovisionamiento y migración de Oracle

1. Conectarse al servicio local `FREEPDB1` con una cuenta administrativa y ejecutar localmente `migrations/oracle/scripts/create_schemas.sql`. Este archivo contiene credenciales de desarrollo y está excluido del repositorio.
2. El script crea el usuario de cada servicio. En Oracle, crear el usuario también crea su esquema con el mismo nombre.
3. Mantener separada la cuenta de inicialización de la cuenta de Liquibase. `SYSTEM` se utiliza únicamente para aprovisionar usuarios/esquemas; Liquibase se conecta como propietario del único esquema que migrará.
4. Ejecutar el único changelog maestro mediante el perfil del servicio. El perfil selecciona la cuenta propietaria y el contexto para filtrar los changesets. Mantener un historial distinto de Liquibase en cada esquema.
5. Antes de aplicar cambios, revisar los cambios pendientes y el SQL generado. Aplicar y verificar las migraciones contra el contenedor Oracle local.
6. Establecer `DB_PASSWORD` en la sesión local antes de usar el plugin. El POM no contiene contraseñas por defecto. Nunca usar `SYSTEM` como cuenta de migración.

Liquibase mantiene sus propias tablas de control, como `DATABASECHANGELOG`, en cada esquema que migra. Son metadatos normales del historial de migraciones, no tablas de negocio; no deben borrarse mientras ese historial esté en uso. Una primera ejecución de `liquibase:validate` puede inicializar esos metadatos, pero no aplica los changesets de negocio.

Los cambios de tablas, claves e índices estándar se expresarán con los elementos XML nativos de Liquibase. Se reservará `<sql>` para operaciones que el XSD de Liquibase no represente adecuadamente: las restricciones `CHECK` con nombres explícitos y el índice único basado en una expresión de `PRODUCT_IMAGES`.

Ejemplo en PowerShell para consultar el estado de Product Service (no aplica cambios):

```powershell
$env:DB_PASSWORD = "PRODUCT_SERVICE"
mvn liquibase:status -Pproduct-service
Remove-Item Env:DB_PASSWORD
```

Ejecutar los comandos desde `app/backend/shopping-cart-api/migrations/oracle`. Para otro esquema, usar la contraseña de su usuario y el perfil correspondiente.

Los cinco usuarios de servicio pueden aprovisionarse juntos, pero las tablas y changesets de cada servicio se implementarán incrementalmente después de revisar su modelo v1. No se necesitan claves foráneas ni permisos entre esquemas.

## Secuencia de migración de MongoDB

1. Mantener el ejecutor MongoDB separado del proyecto Oracle y de la futura aplicación Spring Boot de Cart Service, bajo `app/backend/shopping-cart-api/migrations/mongodb`.
2. Instalar `migrate-mongo` en ese directorio y configurar el URI local de MongoDB en `migrate-mongo-config.js`. Mantener fuera del repositorio cualquier credencial o URI de otros entornos.
3. Añadir una migración inicial para la colección `carts` de la base `shopping_cart` y sus índices aprobados, incluido el índice único de `userId` para mantener un carrito activo por usuario.
4. Consultar el estado de las migraciones, aplicarlas contra el contenedor MongoDB existente y verificar la colección, los índices y el historial de migraciones.
5. Mantener los futuros cambios de colecciones, índices y validaciones como nuevas migraciones versionadas. No modificar una migración ya aplicada para representar un cambio nuevo.

Ejecutar los comandos desde `app/backend/shopping-cart-api/migrations/mongodb` y consultar el estado antes de aplicar cambios:

```powershell
npm install
npm run migration:status
npm run migration:up
```

La configuración selecciona la base `shopping_cart`. `migration:status` solo consulta el historial; `migration:up` aplica los cambios pendientes. La migración inicial crea la colección `carts` al crear su índice único `userId`. No ejecutar un rollback sin revisar su efecto.

## Alcance inicial y criterios de finalización

El alcance inicial incluye los modelos v1 aprobados de los cinco esquemas Oracle (`AUTH_SERVICE`, `PRODUCT_SERVICE`, `INVENTORY_SERVICE`, `ORDER_SERVICE` y `PAYMENT_SERVICE`) y la base MongoDB `shopping_cart` de Cart Service.

La implementación se hará por incrementos: el changelog maestro Oracle se ejecutará con cada perfil/propietario para aplicar solo los changesets de su contexto; las migraciones MongoDB, propiedad lógica de Cart Service, se ejecutarán desde `migrations/mongodb` con migrate-mongo. El alcance completo no implica una sola conexión ni una ejecución automática durante el build.

El proyecto de base de datos estará listo para comenzar el desarrollo de aplicaciones cuando:

- El módulo Maven `migrations/oracle` puede ejecutar y verificar migraciones Liquibase para los cinco esquemas Oracle, usando la cuenta propietaria correspondiente en cada caso.
- Las responsabilidades del bootstrap Oracle y de las migraciones Liquibase están documentadas y separadas.
- El flujo `migrate-mongo` de Cart Service desde `migrations/mongodb` está documentado y las migraciones iniciales de la base `shopping_cart` están verificadas contra el contenedor local.
- Las migraciones Oracle y MongoDB se han probado contra los contenedores locales y permiten consultar si hay cambios pendientes.
- No hay contraseñas reales ni credenciales administrativas versionadas.
- Las compilaciones Maven normales no se conectan inesperadamente a Oracle ni modifican una base de datos.

Las migraciones iniciales cubrirán las estructuras aprobadas de todos los servicios persistentes, sin adelantar seeds ni comportamientos de aplicación. Redis, entrega de eventos Kafka y Docker Compose se incorporarán en sus fases correspondientes.
