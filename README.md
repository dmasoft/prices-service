# Prices service

Servicio REST que devuelve la tarifa y el precio final aplicables a un producto de una cadena en una fecha.

Java 21 · Spring Boot 3.5 · Maven · H2 en memoria · OpenAPI 3 (API first) · Arquitectura hexagonal

## Ejecutar

Requisitos: JDK 21 y Maven 3.9, o solo Docker.

```bash
mvn spring-boot:run
```

```bash
docker build -t prices-service .
docker run --rm -p 8080:8080 prices-service
```

La aplicación escucha en `http://localhost:8080`:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- Contrato: <http://localhost:8080/openapi.yaml>

## Probar

```bash
mvn test
```

| Test | Tipo | Qué cubre |
|---|---|---|
| `PriceTest` | Unitario, dominio | Solape con distinta prioridad, desempates, lista vacía |
| `FindApplicablePriceServiceTest` | Unitario, caso de uso | Precio encontrado y no encontrado |
| `PriceRepositoryAdapterTest` | Integración, JPA + H2 | Mapeo, filtros y límites del rango de fechas |
| `PriceApiE2ETest` | E2E, MockMvc | Los 5 casos del enunciado, 404, 400, idioma de los errores, contrato y Swagger UI |
| `UnexpectedErrorE2ETest` | E2E, servidor HTTP real | Un error inesperado devuelve 500 sin stack trace ni detalles internos |

Los 5 casos del enunciado (producto 35455, cadena 1):

| Test | Fecha | Tarifa | Precio |
|---|---|---|---|
| 1 | 2020-06-14 10:00 | 1 | 35.50 |
| 2 | 2020-06-14 16:00 | 2 | 25.45 |
| 3 | 2020-06-14 21:00 | 1 | 35.50 |
| 4 | 2020-06-15 10:00 | 3 | 30.50 |
| 5 | 2020-06-16 21:00 | 4 | 38.95 |

## Ejemplo de petición

```bash
curl "http://localhost:8080/v1/prices/applicable?applicationDate=2020-06-14T16:00:00&productId=35455&brandId=1"
```

```json
{
  "productId": 35455,
  "brandId": 1,
  "priceList": 2,
  "startDate": "2020-06-14T15:00:00",
  "endDate": "2020-06-14T18:30:00",
  "price": 25.45,
  "currency": "EUR"
}
```

Sin precio aplicable (`404`, `application/problem+json`):

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "No applicable price for product 35455 and brand 1 at 2019-01-01T00:00",
  "instance": "/v1/prices/applicable"
}
```

## Decisiones de diseño

### Arquitectura hexagonal

```
com.dmasoft.prices
├── domain                 Java puro, sin Spring ni JPA
│   ├── model              Price, PriceQuery, PriceNotFoundException
│   └── port
│       ├── in             FindApplicablePriceUseCase
│       └── out            PriceRepository
├── application            FindApplicablePriceService (caso de uso)
└── infrastructure
    ├── config             Registro del caso de uso como bean
    ├── persistence        Adaptador JPA
    └── rest               Controlador y gestión de errores
```

Las dependencias apuntan siempre hacia el dominio. El caso de uso tampoco lleva anotaciones de Spring: se registra en
`UseCaseConfiguration`. `PriceQuery` agrupa los criterios para no pasar dos `long` seguidos que se podrían intercambiar
por error.

### Desambiguación por prioridad

La regla está en el dominio (`Price.selectApplicable`). La consulta solo filtra por producto, cadena y fecha.

- **Por qué en el dominio:** es la regla de negocio central. Así se lee en un único sitio y se prueba sin base de datos.
- **Coste:** se leen todas las tarifas vigentes en ese instante para un producto y una cadena, que son muy pocas filas y
  están cubiertas por un índice. Si llegaran a ser muchas, bastaría con mover la regla a la consulta
  (`ORDER BY PRIORITY DESC` con límite 1).
- **Empates:** el enunciado no dice qué ocurre con dos tarifas de igual prioridad. Para que el resultado sea
  determinista gana la de inicio más reciente y, después, la de mayor identificador de tarifa. Es una suposición que
  habría que validar con negocio.

### API first

`src/main/resources/static/openapi.yaml` es la fuente de verdad. `openapi-generator` crea en cada compilación la
interfaz `PricesApi`, que implementa el controlador, y el DTO de respuesta. Un cambio incompatible en el contrato no
compila. Swagger UI muestra ese mismo fichero y el contrato que springdoc genera a partir del código está desactivado
(`springdoc.enable-default-api-docs: false`), para que solo se publique uno.

### Fechas

- Entrada en ISO-8601 local, sin zona horaria: `2020-06-14T16:00:00` (los segundos son opcionales).
- Un valor con offset (`+02:00`, `Z`) devuelve 400. La tabla no tiene zona horaria, e ignorar el offset daría precios
  erróneos sin avisar.
- El contrato usa el formato propio `local-date-time` porque el estándar `date-time` (RFC 3339) obliga a indicar offset.
- `START_DATE` y `END_DATE` son inclusivas.

### Errores

Todas las respuestas 400 y 404 son `ProblemDetail` (RFC 7807, hoy sustituida por la RFC 9457, compatible).

| Situación | Estado |
|---|---|
| No hay precio aplicable | 404 |
| Parámetro ausente, fecha mal formada o identificador no numérico | 400 |
| Identificador menor que 1 | 400 |

El 404 nace como `PriceNotFoundException` en el dominio y se traduce a HTTP en `ApiExceptionHandler`. Un error inesperado
usa la respuesta 500 por defecto de Spring Boot, que no incluye el stack trace.

Los mensajes de error salen siempre en inglés, sin depender del idioma del servidor ni de la cabecera `Accept-Language`.

### Datos

- `schema.sql` define la tabla y Hibernate solo la valida (`ddl-auto: validate`).
- Se añade `ID` como clave primaria, porque la tabla del enunciado no tiene ninguna y JPA la necesita.
- `PRICE` es `NUMERIC(10,2)` / `BigDecimal`, y `CURR` se mapea a `java.util.Currency`, que solo admite códigos ISO 4217.

### Dependencias

| Dependencia | Motivo |
|---|---|
| `spring-boot-starter-web` | Endpoint REST |
| `spring-boot-starter-validation` | Aplica las restricciones del contrato (`minimum: 1`) |
| `spring-boot-starter-data-jpa` | Adaptador de persistencia |
| `springdoc-openapi-starter-webmvc-ui` | Swagger UI |
| `h2` (runtime) | Base de datos en memoria |
| `spring-boot-starter-test` (test) | JUnit 5, AssertJ y MockMvc |
| `openapi-generator-maven-plugin` (build) | Genera código desde el contrato; no va en el artefacto final |

## Fuera de alcance, deliberadamente

- **Lombok y MapStruct:** los records y dos métodos de mapeo hacen el trabajo.
- **RestAssured:** MockMvc ya viene con Spring Boot y recorre la aplicación completa, salvo el servidor HTTP. El test
  del 500, que sí lo necesita, usa `TestRestTemplate`, también incluido.
- **docker-compose:** hay un único contenedor y ningún servicio externo.
- **ArchUnit:** con este tamaño, los límites entre capas se revisan a simple vista. Sería lo primero que añadiría al crecer.
- **Caché, seguridad, métricas y migraciones (Flyway):** necesarias en producción, pero no las pide el enunciado.
- **Spring Boot 4:** se usa 3.5 porque se pide la versión 3.x. Es la última rama 3.x y su soporte gratuito terminó en
  junio de 2026, así que en un proyecto real el siguiente paso sería migrar.
