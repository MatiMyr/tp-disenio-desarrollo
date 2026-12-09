# Capit@l Humano: Gestión de Evaluaciones de Perfiles

TP de Desarrollo de Software 2026 (UTN FRSF), continuación del TP de Diseño de Sistemas.
Aplicación web para que los consultores configuren puestos, competencias, factores y
preguntas, evalúen candidatos con cuestionarios y emitan el orden de mérito.

| Capa | Tecnología |
|---|---|
| API (`/api`) | Java 21, Spring Boot 3.3.5, Maven, acceso a datos con DAO + `JdbcTemplate` |
| Base de datos (`/db`) | PostgreSQL 16 |
| Frontend (`/frontend`) | Next.js 14, React 18, TypeScript |
| Tests | JUnit 5 + Mockito, cobertura con JaCoCo |
| Documentación | Swagger/OpenAPI (springdoc), Javadoc |

Arquitectura en capas: `controller` → `gestor` (lógica de negocio) → `dao` (interfaz) → `dao/jdbc` (implementación).
Los gestores no dependen de la presentación. Patrones: State (estados del cuestionario),
Adapter (LDAP, Excel, impresora, CSV de candidatos), Strategy (cálculo de puntajes) y Factory (fábricas de estrategias y de factores).
Los diagramas de clases, secuencia, DER y despliegue están en `docs/diagramas`.

## Cómo ejecutarlo

### Opción A: todo con Docker Compose

```bash
docker compose up
```

Levanta PostgreSQL (con el esquema y los datos de prueba ya cargados), la API y el frontend.
La primera vez tarda porque baja las dependencias.

### Opción B: cada parte por separado

**1. Base de datos** (PostgreSQL 16 en `localhost:5432`, usuario `postgres`, clave `postgres123`):

```bash
createdb -h localhost -U postgres capital_humano
```

**Seed** (esquema + datos de prueba):

```bash
psql -h localhost -U postgres -d capital_humano -f db/esquema.sql -f db/datos-prueba.sql
```

Para volver a empezar de cero: `dropdb` y `createdb` de la base y correr el seed otra vez.
La conexión se puede cambiar en `api/src/main/resources/application.properties`.

**2. Backend** (puerto 8080, contexto `/api`):

```bash
cd api
mvn spring-boot:run
```

**3. Frontend** (puerto 3000, redirige `/api` al backend):

```bash
cd frontend
npm ci
npm run dev
```

Abrir http://localhost:3000. Usuarios de prueba (LDAP simulado): `consultor`, `mmeyer`, `mgonzalez`, `jhintermeister`, `sfarias`, todos con clave `1234`.

## Tests unitarios

```bash
cd api
mvn test
```

Los tests (JUnit 5 + Mockito) cubren la capa de servicio. El reporte de cobertura queda en
`api/target/site/jacoco/index.html`. Cobertura de instrucciones por gestor:
GestorCuestionarios, GestorCandidatos, GestorFactores y GestorPlantillasRespuesta 100 %;
GestorPuestos y GestorCompetencias 96 %; GestorPreguntas 87 %.

Chequeo de tipos del frontend: `cd frontend && npx tsc --noEmit`.

## Swagger

Con la API levantada: http://localhost:8080/api/swagger-ui.html (especificación en `/api/v3/api-docs`).

## Endpoints por caso de uso

Base: `http://localhost:8080/api`. Los errores vuelven como `{"errores": ["...", "..."]}` con todos los errores juntos.
Convención de errores: los gestores de alta (`altaPuesto`, `altaCompetencia`, `altaFactor`, `altaPregunta`, etc.) devuelven la lista de
errores de validación, y el controller la traduce a HTTP 400. Si la lista vuelve vacía, el alta se guardó (HTTP 201).
Los nombres de gestores, métodos y DTOs siguen los diagramas de clases de `docs/diagramas`.
Sesión: `POST /auth/consultor` y `POST /auth/candidato` devuelven un `token`; el resto de los endpoints exige el header
`Authorization: Bearer <token>` (sin token responde 401). El token del consultor sirve para todo menos `/cuestionarios/**`;
el del candidato sirve solo para su propio cuestionario (si pide otro responde 403). `POST /auth/cerrar` invalida el token.

| CU | Endpoint | Pantalla |
|---|---|---|
| CU001 Autenticar usuario | `POST /auth/consultor`, `POST /auth/candidato` | `/` |
| CU006 Importar candidatos | `POST /candidatos/importacion` (archivo CSV, ver `db/candidatos-ejemplo.csv`) | `/candidatos/importar` |
| CU009 Alta de puesto | `POST /puestos`, `GET /puestos` | `/puestos/nueva` |
| CU013 Alta de competencia | `POST /competencias`, `GET /competencias?nombre=` | `/competencias/nueva` |
| CU017 Alta de factor | `POST /factores`, `GET /factores`, `GET /factores/competencias/{codigo}/ordenes-ocupados` | `/factores/nueva` |
| CU020 Gestionar preguntas | `GET /preguntas` | `/preguntas` |
| CU021 Alta de pregunta | `POST /preguntas` | `/preguntas/nueva` |
| CU022 Modificar pregunta | `GET` y `PUT /preguntas/{codigo}` | `/preguntas/{codigo}` |
| CU023 Baja de pregunta | `DELETE /preguntas/{codigo}` | `/preguntas` |
| CU024 Gestionar opciones | `GET /plantillas`, `GET /plantillas/{id}` | `/opciones` |
| CU029 Alta de opción de respuesta | `POST /plantillas` | `/opciones/nueva` |
| CU025 Evaluar candidatos | `POST /evaluaciones`, `POST /evaluaciones/claves`, `POST /evaluaciones/claves/excel` | `/evaluaciones/nueva` |
| CU026 Completar cuestionario | `POST /cuestionarios/{id}/comenzar`, `POST /cuestionarios/{id}/bloques/{nro}` | `/cuestionario` |
| CU028 Emitir orden de mérito | `POST /reportes/orden-merito`, `POST /reportes/orden-merito/impresion` | `/orden-merito` |

CU033 (generar pregunta con IA) es opcional y no se implementó.

### Ejemplos con curl

```bash
# CU001: autenticar consultor (devuelve {"nombreUsuario": "...", "token": "..."})
curl -X POST localhost:8080/api/auth/consultor -H 'Content-Type: application/json' \
  -d '{"usuario":"consultor","contrasena":"1234"}'
TOKEN=<el token de la respuesta>
# a partir de acá, cada pedido lleva el header: -H "Authorization: Bearer $TOKEN"

# CU013: alta de competencia
curl -H "Authorization: Bearer $TOKEN" -X POST localhost:8080/api/competencias -H 'Content-Type: application/json' \
  -d '{"codigo":"C10","nombre":"Adaptabilidad","descripcion":"Se adapta al cambio"}'

# CU009: alta de puesto con sus competencias y ponderación deseada (0 a 10)
curl -H "Authorization: Bearer $TOKEN" -X POST localhost:8080/api/puestos -H 'Content-Type: application/json' \
  -d '{"codigo":"PU10","nombre":"Analista QA","descripcion":"Pruebas de software","empresa":"ACME",
       "competencias":[{"codigoCompetencia":"C10","nombreCompetencia":"Adaptabilidad","ponderacionMinima":3.5}]}'

# Buscar puestos
curl 'localhost:8080/api/puestos?nombre=qa'
```

## Datos de prueba

`db/datos-prueba.sql` carga competencias, factores, preguntas con opciones, plantillas, puestos,
candidatos y evaluaciones en distintos estados, de modo que se pueda probar cada caso de uso
(el encabezado del archivo detalla qué datos sirven para cada uno).

## Flujo de trabajo en Git

Gitflow: ramas `feature/*` desde `develop`, Conventional Commits y merge a `develop`; `main` solo recibe versiones listas para entregar.
