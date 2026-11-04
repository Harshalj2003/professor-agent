<div align="center">

# 🎓 Professor Agent

### A local-first AI professor that teaches from your curriculum—not just a chat window.

Bring a Markdown syllabus or a PDF book, follow a guided lesson, and keep learning in a conversational web app powered by a locally hosted language model.

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 3.3.5](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Gradle](https://img.shields.io/badge/Build-Gradle-02303A?logo=gradle&logoColor=white)](https://gradle.org/)
[![PostgreSQL + pgvector](https://img.shields.io/badge/Vector%20store-pgvector-4169E1?logo=postgresql&logoColor=white)](https://github.com/pgvector/pgvector)
[![Redis 7](https://img.shields.io/badge/Cache-Redis%207-DC382D?logo=redis&logoColor=white)](https://redis.io/)
[![Ollama](https://img.shields.io/badge/LLM-Ollama-black?logo=ollama&logoColor=white)](https://ollama.com/)

[🚀 Quick start](#-quick-start) · [🧭 How it works](#-how-it-works) · [🖥️ Try the web app](#️-try-the-web-app) · [🔌 API](#-api-at-a-glance) · [🛠️ Configuration](#️-configuration)

</div>

---

## ✨ Meet your AI professor

Professor Agent is a Spring Boot application for interactive, curriculum-aware learning. Instead of relying only on general chat, it can ingest course material, retrieve relevant passages, and use them to support a guided teaching conversation. A built-in browser interface lets you chat with the professor, discover books, and see ingestion progress.

### Learning, made visual

```mermaid
journey
    title A learning session with Professor Agent
    section Prepare
      Choose a Markdown curriculum or book: 5: Student
      Ingest and index learning material: 4: Student, Professor Agent
    section Learn
      Start or continue a teaching session: 5: Student, Professor Agent
      Ask questions and receive streamed explanations: 5: Student, Professor Agent
      Follow session state and progress: 4: Student, Professor Agent
```

<details>
<summary><strong>🧠 What happens behind the scenes?</strong></summary>

```mermaid
flowchart LR
    A[Markdown curriculum] --> C[Ingestion]
    B[PDF book] --> C
    C --> D[Chunk and embed]
    D --> E[(PostgreSQL + pgvector)]
    F[Student message] --> G[Teaching API]
    G --> H[Teaching orchestration]
    H -. relevant context .-> E
    H --> I[Ollama chat model]
    I --> J[Streamed response]
    J --> K[Browser UI]
    H <--> L[(Redis and session services)]
```

The configured embedding model is `nomic-embed-text`. The chat model name is configurable; this repository's current properties use `my-llama-3.1` by default. Make sure that model is available in Ollama, or change the property to a model you have pulled.

</details>

## 🌟 Explore the experience

| | Capability | What it means for learners |
|---|---|---|
| 💬 | **Streaming lessons** | Responses appear progressively in the built-in chat interface. |
| 📚 | **Bring learning material** | Upload a Markdown curriculum or ingest PDF books to support learning. |
| 🔎 | **Discover books** | Search for books by subject from the web app or API. |
| 🧭 | **Session awareness** | View the session state and receive progress events while content is processed. |
| 🗂️ | **Progress endpoints** | Retrieve learner progress reports and active sessions through the API. |
| 🏠 | **Run locally** | Use Ollama with local PostgreSQL/pgvector and Redis services. |

> **Project status:** The repository contains the application, web UI, API controllers, and local infrastructure configuration. Model quality and available features depend on the curriculum, model, and services configured on your machine.

## 🚀 Quick start

### Prerequisites

- **Java 21**
- **Docker** with Docker Compose
- **Ollama** running and reachable at `http://localhost:11434`
- Ollama models matching the application configuration: `nomic-embed-text` and the configured chat model (default: `my-llama-3.1`)

### 1. Start PostgreSQL and Redis

From the repository root:

```bash
docker compose up -d postgres redis
```

This starts PostgreSQL 16 with pgvector and Redis 7. The local Spring configuration expects PostgreSQL at `localhost:5432` and Redis at `localhost:6379`.

### 2. Prepare Ollama

Ensure Ollama is running and the embedding and chat models are available. For example:

```bash
ollama pull nomic-embed-text
ollama pull llama3.1:8b
```

The checked-in configuration uses `my-llama-3.1` as the chat model name. If your local model has another name, update `spring.ai.ollama.chat.options.model` in `src/main/resources/application.properties` to match it.

### 3. Run the application

```bash
./gradlew bootRun
```

Open **[http://localhost:8080](http://localhost:8080)** for the browser interface. On Windows, use `gradlew.bat bootRun`.

### 4. Run tests

```bash
./gradlew test
```

<details>
<summary><strong>🐳 Run the complete stack with Docker Compose</strong></summary>

The Compose `app` service expects a local image named `professor-agent:latest`. Build the application image, then start the services:

```bash
./gradlew bootJar
docker build -t professor-agent:latest .
docker compose up -d
```

The Compose app is exposed at **[http://localhost:8888](http://localhost:8888)**. Ollama must still be running on the Docker host. The Compose environment currently names the chat model `my-llama-3.1`; adjust it in `docker-compose.yml` if your Ollama model has a different name.

</details>

## 🖥️ Try the web app

The interface is served by the Spring Boot application at `http://localhost:8080` (or port `8888` when using the full Compose stack).

1. Open the app and start a conversation with the Professor.
2. Ask about a subject, or use **Find Books** to search by subject.
3. To use a discovered book, choose **Use as Curriculum** and follow the ingestion progress in the interface.
4. Continue the lesson in chat; session state is displayed above the conversation.

The UI is implemented in [`src/main/resources/static/index.html`](src/main/resources/static/index.html). The API also supports Markdown curriculum ingestion; see the endpoint table below.

## 🔌 API at a glance

The application listens on port `8080` by default. When running locally, Springdoc Swagger UI is available at [`/swagger-ui/index.html`](http://localhost:8080/swagger-ui/index.html).

<details>
<summary><strong>📡 Teaching, curriculum, books, and progress endpoints</strong></summary>

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/teach/stream/{sessionId}?message=...` | Stream a teaching reply as server-sent events. |
| `GET` | `/api/teach/stream/automated/{sessionId}` | Subscribe to automated teaching events for a session. |
| `GET` | `/api/teach/progress/{sessionId}` | Subscribe to session progress events. |
| `POST` | `/api/teach` | Submit a teaching request and receive a response. |
| `GET` | `/api/teach/session/{sessionId}` | Read the current session state. |
| `POST` | `/api/curriculum/upload-md` | Ingest a Markdown file (`file`; optional `subjectName`). |
| `GET` | `/api/books/discover?subject=...` | Discover book suggestions for a subject. |
| `POST` | `/api/books/upload` | Upload a PDF for metadata and intent processing. |
| `POST` | `/api/books/download` | Download and ingest a book using a `DownloadRequest` JSON body. |
| `GET` | `/api/progress/{studentId}/{curriculumId}` | Retrieve a learner progress report. |
| `GET` | `/api/progress/{studentId}/active` | List a learner's active sessions. |

Example: upload a Markdown curriculum from a terminal:

```bash
curl -X POST http://localhost:8080/api/curriculum/upload-md \
  -F "file=@curriculum.md" \
  -F "subjectName=Introduction to Networking"
```

</details>

## 🧩 Project map

| Area | Location | Role |
|---|---|---|
| 🌐 Browser experience | [`src/main/resources/static/`](src/main/resources/static) | Chat interface, book discovery, and progress display. |
| 🚪 REST and streaming API | [`src/main/java/com/professor/agent/controller/`](src/main/java/com/professor/agent/controller) | Teaching, curriculum ingestion, books, authentication, and progress endpoints. |
| 📖 Curriculum & teaching | [`src/main/java/com/professor/agent/service/curriculum/`](src/main/java/com/professor/agent/service/curriculum) | Curriculum ingestion and teaching orchestration. |
| 🧠 LLM integration | [`src/main/java/com/professor/agent/service/llm/`](src/main/java/com/professor/agent/service/llm) | Language model services. |
| 🔍 Retrieval & ingestion | [`src/main/java/com/professor/agent/service/rag/`](src/main/java/com/professor/agent/service/rag) | Retrieval-augmented generation and document ingestion. |
| 📚 Book services | [`src/main/java/com/professor/agent/service/book/`](src/main/java/com/professor/agent/service/book) | Book discovery, PDF download, and intent processing. |
| 🐘 Local infrastructure | [`docker-compose.yml`](docker-compose.yml), [`docker/`](docker) | PostgreSQL/pgvector, Redis, and database initialization. |
| ⚙️ Application settings | [`src/main/resources/application.properties`](src/main/resources/application.properties) | Datasource, Ollama, vector-store, and agent settings. |

## 🛠️ Technology stack

- **Java 21**, **Spring Boot 3.3.5**, and **Gradle**
- **Spring AI 1.0.0-M6** with Ollama integration
- **Llama-compatible local chat model** (configured as `my-llama-3.1`) and **`nomic-embed-text`** embeddings
- **PostgreSQL 16 + pgvector** for relational and vector storage
- **Redis 7** for supporting session services
- **Spring Security** and JWT-based authentication components
- **Springdoc OpenAPI** for API documentation

## ⚙️ Configuration

Local defaults are in [`src/main/resources/application.properties`](src/main/resources/application.properties), and container settings are in [`docker-compose.yml`](docker-compose.yml). In particular, check the following when adapting the app to your machine:

| Setting | Default | Notes |
|---|---|---|
| PostgreSQL | `localhost:5432` | Compose starts the `professor-db` PostgreSQL/pgvector service. |
| Redis | `localhost:6379` | Compose starts the `professor-redis` service. |
| Ollama | `http://localhost:11434` | Chat and embedding models must be available to Ollama. |
| Chat model | `my-llama-3.1` | Change to the exact model name installed in Ollama if needed. |
| Embedding model | `nomic-embed-text` | Keep its vector dimensions compatible with pgvector configuration. |
| Upload storage | `uploads` | Compose mounts persistent storage at `/app/uploads`. |

> 🔐 **Before exposing this app beyond local development:** replace the checked-in sample database credentials and JWT secret with secure values, and configure secrets through environment variables or another secret manager. Do not deploy the development defaults to a public or production environment.

## 🗺️ Where to go next

- **Want to learn?** Start the services and open the [web app](http://localhost:8080).
- **Want to inspect the API?** Open [Swagger UI](http://localhost:8080/swagger-ui/index.html) after starting the app.
- **Want to contribute?** Browse the [source tree](src/main/java/com/professor/agent) and run `./gradlew test` before submitting changes.
- **Need setup notes?** See [`HELP.md`](HELP.md) and the [project specification](GEMINI.md).

---

<div align="center">

**A more structured way to learn, one lesson at a time.** ✨

</div>
