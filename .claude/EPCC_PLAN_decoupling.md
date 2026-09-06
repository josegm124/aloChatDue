# Plan: Desacoplar aloChatDue en módulos de responsabilidad única (rumbo a AWS Lambda)

**Creado**: 2026-09-05 | **Complejidad**: Alta (rediseño de arquitectura, 4 subproyectos)
**Alcance**: Reestructurar `/home/jose-guerrero/Desktop/aloChatDue` internamente. **No** se mueve a
`aloApp` en este paso — eso es una fase posterior, manual, cuando el usuario traiga esto de vuelta.

---

## 1. Objetivo

**Meta**: convertir los 4 componentes de aloChatDue (hoy acoplados vía llamadas HTTP directas y
DTOs duplicados) en módulos independientes con responsabilidad única — `front`, `back`, `envoltorio
mcp`, `services`, `common` — de modo que cada uno se pueda construir, desplegar y (eventualmente)
correr en AWS Lambda por separado, y que la futura fusión con el monorepo `aloApp` sea una
operación mecánica de mover carpetas, tal como se hizo con mailchimp/lusha.

**Por qué ahora**: el proyecto actual funciona pero cada pieza sabe demasiado de las otras (ver
§2). Antes de pensar en Lambda o en fusionar con `aloApp`, hay que romper ese acoplamiento.

**Éxito medible**:
- Cada módulo se construye y arranca de forma aislada, sin código muerto de los otros.
- `KnowledgeChunk` y los DTOs del contrato `search_knowledge` existen en **un solo lugar**, no
  duplicados entre `backend` y `mcp-knowledge-server`.
- Existe un adaptador MCP real (stdio, como `mailchimp-mcp`/`lusha-mcp` en `aloApp`) que hoy **no
  existe** — lo que hoy se llama `mcp-knowledge-server` es en realidad un servicio REST, no habla
  protocolo MCP.
- Cada pieza backend (Java) tiene documentado explícitamente qué le falta para correr en Lambda,
  sin haber roto nada de lo que ya funciona localmente.

---

## 2. Lo que existe hoy (verificado leyendo el código, no el README)

```
Web App (React/Vite) → Backend (Spring Boot, :8080) → REST "MCP" (Spring Boot, :8081) → OpenSearch
                              │                                    │
                              └── AnthropicLlmClient (SDK directo) └── HttpQueryEmbeddingProvider
                                                                         → embedding-service (FastAPI, :8082)
```

**Hallazgos clave que cambian el plan:**

1. **`mcp-knowledge-server` no es un servidor MCP.** Es un `@RestController`
   (`SearchKnowledgeController`) que expone `POST /tools/search_knowledge` como transporte
   temporal — así lo dice su propio Javadoc y `docs/contracts.md` §3. El backend le habla con
   `java.net.http.HttpClient` crudo (`McpKnowledgeRetriever.java`), no con un cliente MCP. **No
   existe hoy ningún componente que hable el protocolo MCP real.** Esto es importante porque el
   "envoltorio mcp" que pides no es "renombrar la carpeta" — hay que **construirlo**.

2. **DTOs duplicados, no compartidos.** `backend/.../model/KnowledgeChunk.java` y
   `mcp-knowledge-server/.../model/KnowledgeChunk.java` son dos clases distintas que representan
   el mismo contrato congelado (`docs/contracts.md` §2/§5). Cada proyecto Maven es standalone
   (`spring-boot-starter-parent` como parent directo, sin reactor) — no hay módulo `common` hoy.

3. **`embedding-service` ya fue diseñado pensando en Lambda.** Su propio docstring en `main.py`
   dice: *"Stateless by design (text in -> vector out, no session) so it maps directly to API
   Gateway + Lambda later without restructuring"*. Es la pieza más lista de las cuatro. El único
   problema real: `sentence-transformers` + los pesos de `intfloat/multilingual-e5-base` (~1.1 GB)
   no caben en el límite de 250 MB descomprimido de un Lambda .zip — necesita **Lambda por imagen
   de contenedor** (hasta 10 GB), no el empaquetado zip estándar.

4. **El backend tiene un endpoint de streaming (SSE) ya diseñado**, `POST /api/questions/stream`
   (ver `ApiClient.ts` y `contracts.md` §1 "planned, F09"). Esto es un **riesgo arquitectónico
   real para Lambda**: API Gateway + Lambda (integración proxy clásica) no soporta
   Server-Sent Events de verdad. La única vía es **Lambda Function URLs con `InvokeMode:
   RESPONSE_STREAM`**, que no pasa por API Gateway. Esto obliga a decidir si el endpoint de
   streaming vive en un despliegue distinto al del resto de la API.

5. **Secretos van por variables de entorno planas** (`.env`: `LLM_API_KEY`,
   `OPENSEARCH_PASSWORD`), no por un `SecretProvider` como en `aloApp`. Para Lambda esto debería
   migrar a AWS Secrets Manager / SSM Parameter Store detrás de una interfaz, para no acoplar la
   lógica de negocio al SDK de AWS.

6. **`web-app` ya está bien desacoplado.** Habla por `VITE_API_BASE_URL` + contrato congelado
   (`docs/contracts.md` §1). Es la pieza que menos trabajo de desacople necesita.

---

## 3. Estructura objetivo (dentro de aloChatDue, antes de fusionar con aloApp)

Mismo patrón por capas que ya usa `aloApp` (`common/`, `services/`, `mcp/`), más una carpeta
`web/` que `aloApp` todavía no tiene:

```
aloChatDue/
├── common/
│   └── common-knowledge/            # NUEVO módulo Maven: KnowledgeChunk, RetrievedContext/
│                                     # SearchQuery — el contrato compartido entre backend y
│                                     # retrieval-service, hoy duplicado.
│
├── services/
│   ├── knowledge-backend/           # antes backend/ — SOLO orquestación:
│                                     # QuestionController, KnowledgeEngine, PromptBuilder,
│                                     # AnthropicLlmClient. Habla HTTP con knowledge-retrieval-
│                                     # service (ya no se llama "MCP" porque no lo es).
│   │
│   ├── knowledge-retrieval-service/ # antes mcp-knowledge-server/ — RENOMBRADO porque su nombre
│                                     # actual miente sobre lo que hace. SearchKnowledgeTool →
│                                     # KnowledgeSearchService → OpenSearchRepository +
│                                     # HttpQueryEmbeddingProvider. Sigue exponiendo el mismo
│                                     # POST /tools/search_knowledge (contrato congelado).
│   │
│   └── embedding-service/           # sin cambios de ubicación, Python/FastAPI. Ya es la pieza
│                                     # más lista para Lambda (ver §2.3) — solo falta el
│                                     # empaquetado como imagen de contenedor.
│
├── mcp/
│   └── knowledge-mcp/                # NUEVO, no existe hoy. Adaptador Node delgado sobre stdio,
│                                     # protocolo MCP real (a diferencia del REST de hoy),
│                                     # traduce llamadas MCP → HTTP contra knowledge-retrieval-
│                                     # service. Mismo patrón que mailchimp-mcp/lusha-mcp en
│                                     # aloApp: fuera del camino de petición del usuario humano
│                                     # (web-app → backend), es una puerta lateral para un LLM
│                                     # cliente (Claude Desktop).
│
├── web/
│   └── knowledge-web-app/            # antes web-app/ — sin cambios internos, solo ubicación.
│
├── docs/                             # sin cambios — contracts.md es el activo más valioso,
│                                     # debe sobrevivir la reestructuración palabra por palabra.
│
├── pom.xml                           # NUEVO: reactor Maven para common-knowledge +
│                                     # knowledge-backend + knowledge-retrieval-service.
│                                     # embedding-service (Python) y knowledge-web-app (Node)
│                                     # quedan fuera del reactor, se construyen aparte — igual
│                                     # que en aloApp.
└── README.md                         # actualizado a la nueva estructura.
```

Esta forma es deliberadamente el mismo layout de `aloApp` para que la fusión futura sea mover
carpetas, no rediseñar nada:
`common/common-knowledge` → `aloApp/common/`, `services/*` → `aloApp/services/`,
`mcp/knowledge-mcp` → `aloApp/mcp/`, `web/knowledge-web-app` → `aloApp/web/` (carpeta nueva en
aloApp), `docs/` → `aloApp/docs/knowledge/`.

---

## 4. Tareas

### Fase A — Extraer el módulo común (~3h)
1. **Crear `common/common-knowledge`** (1h) — módulo Maven nuevo con `KnowledgeChunk`,
   `RetrievedContext`/`SearchQuery`. Deps: ninguna. Riesgo: bajo.
2. **Apuntar `backend` y `mcp-knowledge-server` a la clase compartida**, borrar las copias
   locales (1.5h) — actualizar imports, recompilar, correr tests existentes de ambos módulos.
   Deps: Tarea A1. Riesgo: medio (los tests `DtoSerializationTest` de ambos lados verifican forma
   exacta del JSON — no deben cambiar el contrato, solo la ubicación de la clase).
3. **Crear `pom.xml` raíz como reactor** agrupando `common/common-knowledge`, `backend`,
   `mcp-knowledge-server` (0.5h). Riesgo: bajo (mismo patrón que `aloApp`).

### Fase B — Renombrar y aislar `knowledge-retrieval-service` (~2h)
4. **Renombrar `mcp-knowledge-server/` → `services/knowledge-retrieval-service/`**, artifactId,
   paquete Java `com.meetingknowledge.mcp` → `com.meetingknowledge.retrieval` (1.5h). Esto es
   puramente cosmético pero importante: el nombre actual bloquea razonar bien sobre la
   arquitectura (confunde "es un MCP" con "hace retrieval sobre OpenSearch"). Riesgo: medio —
   muchos imports que tocar, hacerlo con búsqueda/reemplazo + recompilar entre pasos, no todo de
   una vez.
5. **Mover `backend/` → `services/knowledge-backend/`**, artifactId, sin cambios internos más
   allá de paths (0.5h). Riesgo: bajo.

### Fase C — Construir el envoltorio MCP real (~4h)
6. **Crear `mcp/knowledge-mcp`** (Node, `@modelcontextprotocol/sdk`, stdio) — copiar el patrón
   exacto de `aloApp/mcp/lusha-mcp` (single tool, `ensure_api_running` + `check_configuration` +
   `search_knowledge`) (3h). Deps: Fase B (necesita la URL del `knowledge-retrieval-service` ya
   renombrado). Riesgo: medio — es el único componente 100% nuevo del plan, sin código previo que
   migrar.
7. **Verificar con un cliente MCP real** (igual que se hizo en `aloApp`) que el adaptador lista
   solo su tool, sin nada del backend/web-app (0.5h). Riesgo: bajo.
8. **Documentar en el README de `knowledge-mcp`** que esto es la vía **alterna** para que un LLM
   consulte la base de conocimiento directamente — no reemplaza el camino
   `web-app → knowledge-backend → knowledge-retrieval-service`, es un camino paralelo (0.5h).

### Fase D — Preparar cada pieza para AWS Lambda (~6h, la fase de más riesgo)
9. **`knowledge-retrieval-service` → handler Lambda** (2h). Es el mejor candidato: sin estado,
   sin SSE. Usar `aws-serverless-java-container-springboot3` (envuelve el `DispatcherServlet`
   existente sin reescribir controladores) o migrar a Spring Cloud Function si se prefiere evitar
   esa dependencia. Riesgo: medio — verificar cold start si OpenSearch está en una VPC (Lambda en
   VPC añade latencia de attach de ENI).
10. **`knowledge-backend` → separar el endpoint de streaming del resto** (2h). Este es el punto
    más delicado del plan entero (ver §2.4): `POST /api/questions` (no-streaming) puede ir por
    API Gateway + Lambda proxy normal; `POST /api/questions/stream` (SSE) necesita **Function URL
    con `RESPONSE_STREAM`**, que es un mecanismo de invocación distinto. Documentar la decisión
    (¿mismo jar con dos configuraciones de despliegue, o el streaming se queda en un servidor
    tradicional mientras el resto va a Lambda?) — **esta es una decisión que debe tomar el
    usuario, no asumirla el plan.** Riesgo: alto.
11. **`embedding-service` → imagen de contenedor Lambda** (1.5h). `Dockerfile` ya existe — ajustar
    para el runtime base de Lambda (`public.ecr.aws/lambda/python`), verificar que el tamaño de
    imagen con los pesos del modelo cabe holgado bajo 10 GB. Riesgo: bajo — la pieza ya fue
    diseñada para esto.
12. **Reemplazar `.env` planos por una interfaz de secretos** (0.5h) — una interfaz mínima
    (`SecretSource` o similar) con dos implementaciones: una que lee `System.getenv()` (dev local,
    sin cambios de comportamiento) y un stub documentado para AWS Secrets Manager / SSM (sin
    implementarla todavía — solo dejar el punto de extensión listo, igual que `SecretProvider` en
    `aloApp`). Riesgo: bajo.

### Fase E — Documentación (~1.5h)
13. Actualizar `README.md` raíz de `aloChatDue` con la nueva estructura y el diagrama de flujo
    real (incluyendo el nuevo camino MCP paralelo).
14. Actualizar `docs/contracts.md` con la ubicación nueva de los DTOs compartidos (sección nueva:
    "dónde vive cada contrato ahora").
15. Un README por servicio (`knowledge-backend`, `knowledge-retrieval-service`,
    `embedding-service`, `knowledge-mcp`, `knowledge-web-app`) documentando qué hace cada uno
    hoy y qué le falta específicamente para Lambda.

**Total estimado**: ~16.5h

---

## 5. Riesgos

| Riesgo | Impacto | Probabilidad | Mitigación |
|---|---|---|---|
| SSE + Lambda no son compatibles vía API Gateway clásico | Alto | Alta (es un hecho, no una posibilidad) | Decidir explícitamente en Tarea D10 antes de tocar código: Function URL con streaming, o dejar ese endpoint fuera de Lambda por ahora |
| Peso del modelo de embeddings excede límites de Lambda .zip | Alto | Alta (ya confirmado: ~1.1GB > 250MB) | Empaquetar `embedding-service` como imagen de contenedor desde el inicio (Tarea D11), no como .zip |
| OpenSearch en VPC añade cold-start alto a `knowledge-retrieval-service` en Lambda | Medio | Media (depende de dónde esté desplegado OpenSearch hoy) | Medir cold start real antes de comprometerse; considerar Provisioned Concurrency si es inaceptable |
| Renombrar `mcp-knowledge-server` rompe tests que asumen el nombre viejo | Bajo | Alta | Recompilar y correr tests entre cada paso de la Fase B, no todo de un tirón |
| El "envoltorio MCP" nuevo (Fase C) introduce un comportamiento distinto al REST actual sin querer | Medio | Media | Reusar el mismo contrato JSON de `search_knowledge` sin modificarlo — el adaptador solo traduce transporte, no cambia forma |

**Supuestos**: OpenSearch y el índice `finkok-manual` siguen disponibles sin cambios; no se toca
la lógica de retrieval en sí (dedup, scoring, chunking) — eso ya está validado y fuera de alcance
tanto de este plan como del proyecto original.

**Fuera de alcance de este plan**: escribir el código de despliegue real de Lambda (Terraform/CDK/
SAM), decidir el proveedor final de STT en la nube, cualquier cambio al mecanismo de RAG ya
verificado en `docs/current-rag-discovery.md`.

---

## 6. Decisión pendiente que necesita al usuario (no la resuelvo yo)

**El streaming SSE del backend (`/api/questions/stream`) es incompatible con el modelo estándar
de API Gateway + Lambda.** Antes de la Tarea D10, hay que elegir una de estas tres:

- **A. Function URL con `RESPONSE_STREAM`** para ese endpoint específico — el resto de la API va
  por API Gateway normal. Dos mecanismos de invocación distintos para el mismo servicio.
- **B. Todo el `knowledge-backend` corre en un servidor tradicional** (ECS/Fargate, o incluso
  seguir en una VM) y solo `embedding-service` + `knowledge-retrieval-service` van a Lambda.
- **C. Quitar el streaming** y aceptar que la respuesta completa llegue de una vez (regresión de
  UX, pero simplifica todo el despliegue a Lambda + API Gateway clásico).

No hay una respuesta "correcta" sin saber qué tan importante es la latencia percibida del
streaming para este producto — por eso queda explícitamente abierta.

---

## 7. Entrega

Cuando termines esta reestructuración dentro de `aloChatDue`, tráela de vuelta y la fusiono en
`aloApp` con el mismo criterio que usamos para mailchimp/lusha: verificar que cada `pom.xml`
resuelve, que `mvn dependency:tree` no cruza dependencias entre dominios, y que el adaptador MCP
nuevo lista solo su propia tool. La fusión en sí (mover carpetas, ajustar el `pom.xml` padre de
`aloApp` para sumar los módulos Java, decidir si `aloApp` gana una carpeta `web/` a nivel raíz)
la hago yo en ese momento — no hace falta que la planifiques tú.
