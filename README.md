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

Abrir http://localhost:3000. Usuarios de prueba (LDAP simulado, en `ldap.usuarios` de `application.properties`): `consultor`, `mmeyer`, `jhintermeister`,
`sfarias`, `lcaraballo` y `jgihano`, todos con clave `1234`. Candidatos con cuestionario activo para CU026: DNI `30000006`
clave `ACT00006` y DNI `30000007` clave `ACT00007`.

Las sesiones viven en memoria: si se reinicia la API, el frontend detecta el 401, borra la sesión y vuelve a la pantalla
de ingreso avisando que hay que ingresar de nuevo.

## Tests unitarios

```bash
cd api
mvn test
```

Los tests (JUnit 5 + Mockito) cubren la capa de servicio: hay un test por gestor. El reporte de cobertura queda en
`api/target/site/jacoco/index.html`. Cobertura de instrucciones por gestor:

| Gestor | Cobertura | Gestor | Cobertura |
|---|---|---|---|
| GestorAuditoria | 100 % | GestorEvaluaciones | 97 % |
| GestorAutenticacion | 100 % | GestorFactores | 100 % |
| GestorCandidatos | 100 % | GestorPlantillasRespuesta | 100 % |
| GestorCompetencias | 96 % | GestorPreguntas | 88 % |
| GestorConfiguracion | 100 % | GestorPuestos | 96 % |
| GestorCuestionarios | 100 % | GestorReportes | 98 % |

En total, 163 tests y 96 % de cobertura de instrucciones en el paquete `gestor`.

Chequeo de tipos del frontend: `cd frontend && npx tsc --noEmit`.

## Swagger

Con la API levantada: http://localhost:8080/api/swagger-ui.html (especificación en `/api/v3/api-docs`).

Todos los endpoints menos el ingreso piden el token de sesión. Para probarlos desde Swagger:

1. En **Autenticación (CU001)**, `POST /auth/consultor` con `{"usuario":"consultor","contrasena":"1234"}`.
2. Copiar el `token` de la respuesta.
3. Tocar **Authorize** (arriba a la derecha), pegar el token y confirmar. Desde ahí cada "Try it out" lo manda en
   `Authorization: Bearer`.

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
| CU001 Autenticar usuario | `POST /auth/consultor`, `POST /auth/candidato`, `POST /auth/cerrar` | `/` |
| CU006 Importar candidatos | `POST /candidatos/importacion` (multipart, campo `archivo`; ver `db/candidatos-ejemplo.csv`) | `/candidatos/importar` |
| CU009 Alta de puesto | `POST /puestos`, `GET /puestos?codigo=&nombre=&empresa=` | `/puestos/nueva` |
| CU013 Alta de competencia | `POST /competencias`, `GET /competencias?nombre=` | `/competencias/nueva` |
| CU017 Alta de factor | `POST /factores`, `GET /factores?competencia=&nombre=`, `GET /factores/competencias/{codigo}/ordenes-ocupados` | `/factores/nueva` |
| CU020 Gestionar preguntas | `GET /preguntas?competencia=&factor=&nombre=`, `GET /preguntas/competencias`, `GET /preguntas/competencias/{codigo}/factores` | `/preguntas` |
| CU021 Alta de pregunta | `POST /preguntas` | `/preguntas/nueva` |
| CU022 Modificar pregunta | `GET` y `PUT /preguntas/{codigo}` | `/preguntas/{codigo}` |
| CU023 Baja de pregunta | `DELETE /preguntas/{codigo}` | `/preguntas` |
| CU024 Gestionar opciones | `GET /plantillas?nombre=`, `GET /plantillas/{id}` | `/opciones` |
| CU029 Alta de opción de respuesta | `POST /plantillas` | `/opciones/nueva` |
| CU025 Evaluar candidatos | `GET /candidatos?apellido=&nombre=&nroCandidato=`, `GET /configuracion`, `GET /evaluaciones/puestos/{codigo}/competencias`, `POST /evaluaciones/verificar-candidatos`, `POST /evaluaciones/claves`, `POST /evaluaciones`, `POST /evaluaciones/claves/excel` | `/evaluaciones/nueva` |
| CU026 Completar cuestionario | `GET /cuestionarios/{id}`, `POST /cuestionarios/{id}/comenzar`, `POST /cuestionarios/{id}/bloques/{nro}` | `/cuestionario` |
| CU028 Emitir orden de mérito | `GET /reportes/orden-merito/puestos?codigo=&nombre=&empresa=`, `GET /reportes/orden-merito/puestos/{codigo}/evaluaciones`, `POST /reportes/orden-merito`, `POST /reportes/orden-merito/impresion` | `/orden-merito` |

CU033 (generar pregunta con IA) es opcional y no se implementó.

### Ejemplos con curl

Pensados para correrse en orden sobre la base recién cargada con el seed.

```bash
B=localhost:8080/api

# CU001: autenticar consultor (devuelve {"nombreUsuario":"consultor","token":"..."})
TOKEN=$(curl -s -X POST $B/auth/consultor -H 'Content-Type: application/json' \
  -d '{"usuario":"consultor","contrasena":"1234"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
A="Authorization: Bearer $TOKEN"
# a partir de acá, cada pedido lleva -H "$A" (sin token la API responde 401)

# CU013: alta de competencia (201 sin cuerpo; si hay errores, 400 con {"errores":[...]})
curl -H "$A" -X POST $B/competencias -H 'Content-Type: application/json' \
  -d '{"codigo":"C10","nombre":"Adaptabilidad","descripcion":"Se adapta al cambio"}'

# CU009: alta de puesto con sus competencias y ponderación mínima (0 a 10), y búsqueda
curl -H "$A" -X POST $B/puestos -H 'Content-Type: application/json' \
  -d '{"codigo":"PU10","nombre":"Analista QA","descripcion":"Pruebas de software","empresa":"ACME",
       "competencias":[{"codigoCompetencia":"C10","nombreCompetencia":"Adaptabilidad","ponderacionMinima":3.5}]}'
curl -H "$A" "$B/puestos?nombre=qa"

# CU017: órdenes ya usados en la competencia y alta de factor
curl -H "$A" $B/factores/competencias/C10/ordenes-ocupados
curl -H "$A" -X POST $B/factores -H 'Content-Type: application/json' \
  -d '{"codigo":"F20","nombre":"Flexibilidad","descripcion":"Acepta cambios de prioridades",
       "codigoCompetencia":"C10","nroOrden":1}'

# CU029 y CU024: alta de opción de respuesta y búsqueda
curl -H "$A" -X POST $B/plantillas -H 'Content-Type: application/json' \
  -d '{"nombre":"Intensidad","descripcion":"Qué tan marcada es una conducta",
       "items":[{"orden":1,"descripcion":"Nada"},{"orden":2,"descripcion":"Poco"},
                {"orden":3,"descripcion":"Bastante"},{"orden":4,"descripcion":"Mucho"}]}'
curl -H "$A" "$B/plantillas?nombre=inten"

# CU021: alta de pregunta (el código lo asigna el sistema; las ponderaciones suman 10)
curl -H "$A" -X POST $B/preguntas -H 'Content-Type: application/json' \
  -d '{"nombrePregunta":"Flexibilidad 1",
       "enunciado":"Si cambian las prioridades a mitad de semana, ¿cómo reorganiza su trabajo y el de su equipo?",
       "descripcion":"Mide la flexibilidad","codigoCompetencia":"C10","codigoFactor":"F20",
       "opciones":[{"orden":1,"descripcion":"Nada","ponderacion":0},{"orden":2,"descripcion":"Poco","ponderacion":2},
                   {"orden":3,"descripcion":"Bastante","ponderacion":3},{"orden":4,"descripcion":"Mucho","ponderacion":5}]}'

# CU020: buscar preguntas (devuelve el código asignado, por ejemplo P00026)
curl -H "$A" "$B/preguntas?competencia=C10"

# CU022: modificar la pregunta (no cambia la descripción ni el orden de las opciones, solo las ponderaciones)
curl -H "$A" -X PUT $B/preguntas/P00026 -H 'Content-Type: application/json' \
  -d '{"nombrePregunta":"Flexibilidad 1","enunciado":"¿Cómo reorganiza su trabajo cuando cambian las prioridades?",
       "descripcion":"Mide la flexibilidad","codigoCompetencia":"C10","codigoFactor":"F20",
       "opciones":[{"orden":1,"ponderacion":0},{"orden":2,"ponderacion":1},{"orden":3,"ponderacion":4},{"orden":4,"ponderacion":5}]}'

# CU023: baja de la pregunta
curl -H "$A" -X DELETE $B/preguntas/P00026

# CU006: importar candidatos desde el CSV de ejemplo
curl -H "$A" -X POST $B/candidatos/importacion -F archivo=@db/candidatos-ejemplo.csv
# -> {"candidatosCreados":3,"candidatosActualizados":1,"candidatosEliminados":1}

# CU025: buscar candidatos, ver cuáles ya tienen un cuestionario activo, generar claves,
# exportarlas a Excel y crear la evaluación
curl -H "$A" "$B/candidatos?apellido=g"
curl -H "$A" -X POST $B/evaluaciones/verificar-candidatos -H 'Content-Type: application/json' \
  -d '{"nrosCandidato":[1001,1002,1006]}'        # -> [1006]
curl -H "$A" $B/evaluaciones/puestos/PU01/competencias
curl -H "$A" -X POST $B/evaluaciones/claves -H 'Content-Type: application/json' \
  -d '{"candidatos":[{"nroCandidato":1001,"apellido":"Gómez","nombre":"Lucía","tipoDocumento":"DNI","nroDocumento":"30000001"},
                     {"nroCandidato":1002,"apellido":"Pérez","nombre":"Martín","tipoDocumento":"DNI","nroDocumento":"30000002"}]}'
CLAVES='[{"nroCandidato":1001,"apellido":"Gómez","nombre":"Lucía","tipoDocumento":"DNI","nroDocumento":"30000001","clave":"Lu7cia2Q"},
         {"nroCandidato":1002,"apellido":"Pérez","nombre":"Martín","tipoDocumento":"DNI","nroDocumento":"30000002","clave":"Ma4rtin9"}]'
curl -H "$A" -X POST $B/evaluaciones/claves/excel -H 'Content-Type: application/json' \
  -d "{\"nombrePuesto\":\"Desarrollador Java\",\"claves\":$CLAVES}" -o claves.xlsx
curl -H "$A" -X POST $B/evaluaciones -H 'Content-Type: application/json' \
  -d "{\"codigoPuesto\":\"PU01\",\"claves\":$CLAVES}"

# CU026: el candidato ingresa con su clave, ve las instrucciones, comienza y responde un bloque
CAND=$(curl -s -X POST $B/auth/candidato -H 'Content-Type: application/json' \
  -d '{"tipoDocumento":"DNI","nroDocumento":"30000006","clave":"ACT00006"}')
echo $CAND                                       # -> {"idCuestionario":...,"token":"..."}
TC="Authorization: Bearer <token del candidato>"; ID=<idCuestionario>
curl -H "$TC" $B/cuestionarios/$ID
curl -H "$TC" -X POST $B/cuestionarios/$ID/comenzar   # devuelve el bloque 1 con los ids de preguntas y opciones
curl -H "$TC" -X POST $B/cuestionarios/$ID/bloques/1 -H 'Content-Type: application/json' \
  -d '{"respuestas":[{"idPreguntaCuestionario":<id>,"idItemOpcionElegido":<idOpcion>}, ...]}'
curl -H "$TC" -X POST $B/auth/cerrar

# CU028: puestos con evaluaciones, evaluaciones del puesto, orden de mérito y su PDF
curl -H "$A" "$B/reportes/orden-merito/puestos?codigo=PU01"
curl -H "$A" $B/reportes/orden-merito/puestos/PU01/evaluaciones
curl -H "$A" -X POST $B/reportes/orden-merito -H 'Content-Type: application/json' \
  -d '{"codigoPuesto":"PU01","idsEvaluaciones":[1],"nombrePuesto":"Desarrollador Java Senior"}'
curl -H "$A" -X POST $B/reportes/orden-merito/impresion -H 'Content-Type: application/json' \
  -d '{"codigoPuesto":"PU01","idsEvaluaciones":[1],"nombrePuesto":"Desarrollador Java Senior"}' -o orden-merito.pdf
```

## Datos de prueba

`db/datos-prueba.sql` carga competencias, factores, preguntas con opciones, plantillas, puestos,
candidatos y evaluaciones en distintos estados, de modo que se pueda probar cada caso de uso
(el encabezado del archivo detalla qué datos sirven para cada uno).

## Flujo de trabajo en Git

Gitflow: ramas `feature/*` desde `develop`, Conventional Commits y merge a `develop`; `main` solo recibe versiones listas para entregar.
