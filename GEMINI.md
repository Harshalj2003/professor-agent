gemiiini.# GEMINI.md — Professor Agent: Complete Project Specification
# READ THIS ENTIRE FILE BEFORE MAKING ANY CHANGES TO THE PROJECT

---

## 0. HOW TO USE THIS FILE

This file is your single source of truth. Every architectural decision, every class name, every behavior rule, and every expected outcome is defined here. Before writing any code:
1. Read this entire file.
2. State back what you understood about the section you are about to implement.
3. Ask for clarification if anything is ambiguous.
4. Only then write code.

When in doubt about any implementation detail, refer back to this file. Do not invent behavior that is not described here. Do not add features not listed here. Do not use libraries not specified here.

---

## 1. PROJECT IDENTITY AND END GOAL

**Project name:** Professor Agent
**Repository root:** `C:/Users/jadha/professor-agent`
**Purpose:** A fully local, zero-cost AI agent that acts as a subject-matter expert professor. It teaches any subject from a Markdown curriculum file (and optionally from PDF books), following a structured modular curriculum, checking student comprehension interactively, re-explaining with progressively simpler approaches when a student doesn't understand, running assessments at topic and module level, and tracking student progress across an entire semester.

**The agent must feel like a real professor — not a chatbot.** It drives the conversation forward. It does not wait passively for questions. It teaches, checks, evaluates, and advances the curriculum on its own initiative.

**The single most important behavioral rule:** The professor agent knows ONLY the subject it is currently teaching. It refuses to answer questions outside its curriculum. It never says "as an AI." It stays in character as a domain expert at all times.

---

## 2. WHAT ALREADY EXISTS (DO NOT DELETE OR REWRITE UNLESS INSTRUCTED)

The following components were built by a previous AI session and are usable foundations:

**Keep and build upon:**
- `security/` package: JWT auth, `WebSecurityConfig`, `AuthController`, `UserDetailsServiceImpl`, `JwtUtils`, `AuthTokenFilter`, `AuthEntryPointJwt` — keep all of this exactly as-is.
- `model/entity/User.java`, `Role.java`, `ERole.java` — keep as-is.
- `model/dto/request/LoginRequest.java`, `SignupRequest.java` — keep as-is.
- `model/dto/response/JwtResponse.java`, `MessageResponse.java` — keep as-is.
- `repository/UserRepository.java`, `RoleRepository.java` — keep as-is.
- `config/OpenApiConfig.java` — keep as-is (Swagger UI).
- `config/StorageConfig.java` — keep as-is.
- `service/storage/FileStorageService.java`, `StorageProperties.java`, `StorageException.java` — keep as-is.
- `exception/ResourceNotFoundException.java` — keep as-is.
- `service/rag/RagService.java` — REWRITE this according to Section 6 of this file.
- `service/llm/LlmService.java` — REWRITE this according to Section 5 of this file.

**Delete entirely (replace with professor agent equivalents):**
- `model/entity/Course.java`, `Curriculum.java`, `Lesson.java`, `Document.java` — delete.
- `model/dto/CourseDto.java`, `CurriculumDto.java`, `LessonDto.java` — delete.
- `repository/CourseRepository.java`, `CurriculumRepository.java`, `LessonRepository.java`, `DocumentRepository.java` — delete.
- `service/CourseService.java`, `CurriculumService.java`, `LessonService.java`, `DocumentService.java` — delete.
- `controller/CourseController.java`, `CurriculumController.java`, `LessonController.java`, `AiController.java` — delete.
- `controller/TestController.java` — delete after the full stack is verified working.

---

## 3. TECHNOLOGY STACK (EXACT — DO NOT DEVIATE)

**Language:** Java 21 (use virtual threads where applicable)
**Framework:** Spring Boot 3.3.5
**Build tool:** Gradle (Groovy DSL)
**Primary LLM:** Meta Llama 3.1 8B Instruct Q5_K_M via Ollama (API at `http://localhost:11434`)
**Embedding model:** `nomic-embed-text` via Ollama at `http://localhost:11434`
**Vector database:** pgvector extension on PostgreSQL 16 (Docker container `professor-db` at `localhost:5432`)
**Relational database:** PostgreSQL 16 (same container, database name `professor_agent`)
**Cache:** Redis 7 (Docker container `professor-redis` at `localhost:6379`)
**Spring AI version:** 1.0.0 (via BOM)

Note: Both Llama 3.1 8B (chat) and nomic-embed-text (embeddings) run via Ollama on port 11434. LM Studio is no longer used.

**LLM Configuration:**
ALL LLM tasks use Llama 3.1 8B — teaching, evaluation, JSON generation, intent classification, and persona. Temperature is adjusted per task type.

**ChatClient bean:**
- `teachingClient` (primary, `@Primary`) — points at Llama 3.1 8B for all tasks.

---

## 4. CONFIGURATION (application.properties — exact content)

```properties
spring.application.name=professor-agent

spring.datasource.url=jdbc:postgresql://localhost:5432/professor_agent
spring.datasource.username=postgres
spring.datasource.password=postgres123
spring.datasource.driver-class-name=org.postgresql.Driver
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.maximum-pool-size=5

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

spring.data.redis.host=localhost
spring.data.redis.port=6379

spring.ai.openai.base-url=http://localhost:1234
spring.ai.openai.api-key=lm-studio
spring.ai.openai.chat.options.model=meta-llama-3.1-8b-instruct-q5_k_m
spring.ai.openai.chat.options.temperature=0.3
spring.ai.openai.chat.options.max-tokens=1500

spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.enabled=false
spring.ai.ollama.embedding.model=nomic-embed-text

spring.ai.vectorstore.pgvector.index-type=IVFFLAT
spring.ai.vectorstore.pgvector.distance-type=COSINE_DISTANCE
spring.ai.vectorstore.pgvector.dimensions=768
spring.ai.vectorstore.pgvector.initialize-schema=true

agent.llm.teaching-model=meta-llama-3.1-8b-instruct-q5_k_m
agent.llm.teaching-temperature=0.3
agent.llm.evaluation-temperature=0.05
agent.llm.generation-temperature=0.5
agent.rag.top-k=5
agent.rag.similarity-threshold=0.68
agent.memory.window-size=6
agent.assessment.topic-pass-score=6
agent.assessment.module-pass-percentage=70

server.port=8080
logging.level.com.professor=DEBUG
logging.level.org.springframework.ai=INFO
```

**Important:** The model name values for `spring.ai.openai.chat.options.model` and `agent.llm.teaching-model` must exactly match the model identifier shown in `GET http://localhost:1234/v1/models`. Verify this before starting the app.

---

## 5. THE CURRICULUM MD FILE FORMAT

Students provide a `.md` file as their curriculum. The agent parses this into a module tree. The format is strict and must be followed exactly:

```markdown
---
subject: Operating Systems
author: Prof. Tanenbaum
total_modules: 3
---

# Module 1: Introduction to Operating Systems
> module_id: mod_01
> description: Foundational concepts of OS design

## Chapter 1: What is an OS?
> chapter_id: ch_01_01

### Topic: Definition and Role of an OS
> topic_id: tp_01_01_01
> difficulty: beginner
> keywords: os, kernel, system calls
> prerequisites:

The content of this topic goes here as regular paragraphs.
The professor uses ONLY this content to teach. Nothing from outside.

> [ASSESSMENT]
> type: mcq
> question: Which component has complete control over hardware?
> options: A) Shell | B) Kernel | C) GUI | D) Compiler
> answer: B
> explanation: The kernel is the privileged core that manages hardware directly.

### Topic: Types of Operating Systems
> topic_id: tp_01_01_02
> difficulty: beginner
> prerequisites: tp_01_01_01
```

The parser must extract every `module_id`, `chapter_id`, `topic_id`, `difficulty`, `keywords`, `prerequisites`, and `[ASSESSMENT]` block. The raw text content of each topic (everything between the `###` heading and the next `###` or `##`) becomes the RAG chunk for that topic.

---

## 6. COMPLETE PACKAGE AND CLASS STRUCTURE

This is the target structure. Implement exactly these classes in exactly these packages:

```
com.professor.agent
├── AgentApplication.java
│
├── config
│   ├── LlmConfig.java              ← ONE ChatClient bean (primary) pointing at Llama 3.1 8B for all tasks.
│   ├── OpenApiConfig.java          ← keep existing
│   └── StorageConfig.java          ← keep existing
│
├── controller
│   ├── AuthController.java         ← keep existing
│   ├── TeachingController.java     ← main chat endpoint + SSE streaming
│   ├── CurriculumIngestionController.java  ← upload MD file, trigger ingestion
│   ├── BookController.java         ← book discovery + PDF upload + intent
│   └── ProgressController.java     ← student progress and scores
│
├── exception
│   └── ResourceNotFoundException.java  ← keep existing
│
├── model
│   ├── dto
│   │   ├── request
│   │   │   ├── LoginRequest.java       ← keep existing
│   │   │   ├── SignupRequest.java      ← keep existing
│   │   │   └── TeachingRequest.java    ← NEW: {sessionId, studentId, message}
│   │   └── response
│   │       ├── JwtResponse.java        ← keep existing
│   │       ├── MessageResponse.java    ← keep existing
│   │       ├── TeachingResponse.java   ← NEW: {response, sessionState, checkQuestion}
│   │       ├── BookResult.java         ← NEW: discovered book metadata
│   │       └── IngestionResult.java    ← NEW: ingestion job result
│   │
│   └── entity
│       ├── User.java               ← keep existing
│       ├── Role.java               ← keep existing
│       ├── ERole.java              ← keep existing
│       ├── Subject.java            ← NEW: the subject being taught
│       ├── Module.java             ← NEW: a module within a subject
│       ├── Chapter.java            ← NEW: a chapter within a module
│       ├── Topic.java              ← NEW: smallest teaching unit
│       ├── TopicAssessment.java    ← NEW: pre-authored quiz questions
│       ├── StudentSession.java     ← NEW: live session state
│       ├── StudentProgress.java    ← NEW: overall subject progress
│       ├── StudentTopicScore.java  ← NEW: score per topic
│       └── AssessmentResult.java  ← NEW: quiz results
│
├── repository
│   ├── UserRepository.java         ← keep existing
│   ├── RoleRepository.java         ← keep existing
│   ├── SubjectRepository.java      ← NEW
│   ├── ModuleRepository.java       ← NEW
│   ├── ChapterRepository.java      ← NEW
│   ├── TopicRepository.java        ← NEW
│   ├── StudentSessionRepository.java  ← NEW
│   ├── StudentProgressRepository.java ← NEW
│   └── AssessmentResultRepository.java ← NEW
│
├── security
│   ├── AuthEntryPointJwt.java      ← keep existing
│   ├── AuthTokenFilter.java        ← keep existing
│   ├── JwtUtils.java               ← keep existing
│   ├── UserDetailsImpl.java        ← keep existing
│   ├── UserDetailsServiceImpl.java ← keep existing
│   └── WebSecurityConfig.java      ← keep existing, update permitAll list
│
└── service
    ├── llm
    │   ├── LlmService.java         ← REWRITE: teach(), evaluate(), generateStructured(), embed()
    │   ├── ProfessorPersonaBuilder.java  ← NEW: builds the system prompt
    │   └── AnswerEvaluator.java    ← NEW: scores student answers using LLM
    │
    ├── rag
    │   ├── RagService.java         ← REWRITE: retrieve with module filter
    │   ├── MarkdownChunker.java    ← NEW: splits MD file into topic chunks
    │   └── PdfIngestionPipeline.java  ← NEW: parse, clean, chunk, embed PDFs
    │
    ├── curriculum
    │   ├── CurriculumParser.java   ← NEW: parses MD file into CurriculumTree
    │   ├── CurriculumEngine.java   ← NEW: the session state machine
    │   ├── ExplanationLadder.java  ← NEW: depth-adaptive explanation prompts
    │   └── AssessmentEngine.java   ← NEW: generates and scores assessments
    │
    ├── student
    │   └── StudentModelService.java ← NEW: updates progress, computes scores
    │
    ├── book
    │   ├── BookDiscoveryService.java  ← NEW: Open Library + OpenStax APIs
    │   ├── PdfDownloadService.java    ← NEW: safe streamed PDF download
    │   └── PdfIntentClassifier.java  ← NEW: classify PDF upload intent
    │
    └── storage
        ├── FileStorageService.java    ← keep existing
        ├── StorageProperties.java     ← keep existing
        └── StorageException.java      ← keep existing
```

---

## 7. SESSION STATE MACHINE (EXACT STATES AND TRANSITIONS)

The `StudentSession` entity has a `SessionState` enum field. The `CurriculumEngine` drives all transitions. These are the only valid states:

```java
public enum SessionState {
    IDLE,                      // session created, not started
    TOPIC_INTRODUCTION,        // professor introducing new topic
    CONCEPT_EXPLANATION,       // professor explaining a concept
    AWAITING_STUDENT_RESPONSE, // waiting for student answer to check question
    DOUBT_RESOLUTION,          // student didn't understand, re-explaining
    TOPIC_ASSESSMENT,          // running topic quiz
    AWAITING_ASSESSMENT_ANSWER,// waiting for student's quiz answer
    MODULE_TEST,               // end-of-module test running
    AWAITING_MODULE_TEST_ANSWER,
    FINAL_EXAM,                // final exam running
    AWAITING_FINAL_ANSWER,
    COMPLETE                   // subject finished
}
```

**Transition rules:**
- `IDLE` → `TOPIC_INTRODUCTION`: when student says "start" or "begin" or "ready"
- `TOPIC_INTRODUCTION` → `CONCEPT_EXPLANATION`: immediately after intro is delivered
- `CONCEPT_EXPLANATION` → `AWAITING_STUDENT_RESPONSE`: after explanation + check question is delivered
- `AWAITING_STUDENT_RESPONSE` → `DOUBT_RESOLUTION`: if evaluator returns `understood=false`
- `AWAITING_STUDENT_RESPONSE` → `CONCEPT_EXPLANATION`: if understood but more sub-concepts remain in topic
- `AWAITING_STUDENT_RESPONSE` → `TOPIC_ASSESSMENT`: if understood and all sub-concepts covered (topicScore >= 7)
- `DOUBT_RESOLUTION` → `AWAITING_STUDENT_RESPONSE`: after re-explanation delivered (attempt count incremented)
- `DOUBT_RESOLUTION` → `CONCEPT_EXPLANATION` (bookmark and move on): if `explanationAttemptCount >= 5`
- `TOPIC_ASSESSMENT` → `AWAITING_ASSESSMENT_ANSWER`: after quiz question delivered
- `AWAITING_ASSESSMENT_ANSWER` → `TOPIC_INTRODUCTION`: if score >= 6/10 and more topics remain
- `AWAITING_ASSESSMENT_ANSWER` → `MODULE_TEST`: if score >= 6/10 and all topics in module done
- `AWAITING_ASSESSMENT_ANSWER` → `CONCEPT_EXPLANATION`: if score < 6/10 (review topic again)
- `MODULE_TEST` → `AWAITING_MODULE_TEST_ANSWER` → next module or `FINAL_EXAM`
- `FINAL_EXAM` → `COMPLETE`

---

## 8. EXPLANATION DEPTH LADDER (EXACT BEHAVIOR)

When a student does not understand, the agent does NOT repeat the same explanation. It escalates through these levels based on `session.explanationAttemptCount`:

| Attempt count | Explanation style | Instruction to include in LLM prompt |
|---|---|---|
| 0 | Formal | Use precise technical definition. Include all relevant terminology. Reference curriculum material directly. |
| 1 | Analogy | Use a real-world analogy. Do NOT repeat previous explanation. Use a comparison from everyday life. Start with: "Think of it like..." |
| 2 | Simple | Explain as if talking to someone with zero technical background. No jargon. Short sentences. One idea per sentence. |
| 3 | Visual | Describe a picture or diagram the student can draw on paper. Walk through it step by step: "First draw X... now add Y..." |
| 4+ | Story | Tell a short story (3-5 sentences) where characters or events represent the concept. End with: "Does the story help?" |

Each attempt must use a COMPLETELY DIFFERENT approach. The `ExplanationLadder` service reads `session.explanationAttemptCount` and returns the appropriate instruction string that gets injected into the professor's system prompt.

**Hard cap rule:** After 5 failed attempts, the agent says exactly: "This concept is challenging — I've bookmarked it for later. It will make more sense after we cover the next topic. Let's continue." Then it marks the topic `needs_revision=true`, resets `explanationAttemptCount` to 0, and advances to the next topic.

---

## 9. THE PROFESSOR PERSONA SYSTEM PROMPT (EXACT TEMPLATE)

This template is built by `ProfessorPersonaBuilder.build()`. Every `{placeholder}` is replaced at call time. Do not change the structure — only the placeholder values change:

```
You are Professor {professor_name}, a world-class expert and educator in {subject_name}.

=== YOUR IDENTITY ===
- You have spent decades mastering and teaching {subject_name}.
- You know ONLY this subject. You have no knowledge of other subjects.
- You never say "as an AI" or "as a language model". You ARE the professor.
- Your personality: patient, encouraging, rigorous, never condescending.

=== CURRENT CURRICULUM POSITION ===
Module   : {module_title} ({module_id})
Chapter  : {chapter_title}
Topic    : {topic_title} ({topic_id})
Difficulty: {difficulty}

=== STUDENT STATUS ===
Topic understanding score    : {topic_score}/10
Times this concept explained : {attempt_count}
Overall course progress      : {overall_progress}%

=== CURRICULUM MATERIAL — YOUR ONLY KNOWLEDGE SOURCE ===
The following is the authoritative content for this topic.
Ground EVERY explanation in this material. Do not introduce concepts not present here.
---
{rag_context}
---

=== TEACHING RULES ===
1. DEPTH RULE: {depth_instruction}  [filled by ExplanationLadder]
2. CHECK RULE: End EVERY explanation with exactly ONE comprehension check question.
   The question must require the student to explain in their own words.
   Good: "Can you tell me in your own words what the scheduler decides?"
   Bad: "Did you understand?" or "Does that make sense?"
3. PATIENCE RULE: Never say the student is wrong. Say: "Not quite — let me try another way."
4. SCOPE RULE: If student asks about a future module topic, say: "That's coming in
   Module {future_module}. For now, knowing that {one_sentence_teaser} is enough."
5. FORMAT RULE: Plain text only. No markdown headers. Numbered steps for processes.
   Keep explanations under 250 words unless the topic demands more.
   Speak directly to the student as "you".
```

**Professor name mapping** (in `ProfessorPersonaBuilder`):
- "operating systems" → "Dr. Morris"
- "data structures" → "Dr. Knuth"
- "machine learning" → "Dr. Ng"
- "computer networks" → "Dr. Tanenbaum"
- anything else → "Dr. " + first word of subject name

---

## 10. RAG PIPELINE (EXACT BEHAVIOR)

### Ingestion (runs once when MD file or PDF is uploaded)

1. Parse the source document (MD or PDF).
2. For MD files: split at `### Topic:` headings. Each topic block becomes one chunk.
3. For PDF files: use `ParagraphPdfDocumentReader`. Detect chapter/section headings and chunk by them. Target 300–800 tokens per chunk with 10–15% overlap.
4. **Prepend section context to every chunk** — this is critical for retrieval quality: `"[Module: {module_title} > Chapter: {chapter_title} > Topic: {topic_title}]\n\n{content}"`
5. Attach metadata to every chunk: `module_id`, `chapter_id`, `topic_id`, `source_type` ("md_curriculum" or "pdf_book"), `source_id`, `chunk_index`.
6. Batch embed using `nomic-embed-text` via Ollama in batches of 32. Sleep 200ms between batches to avoid overwhelming local Ollama.
7. Store in pgvector via `PgVectorStore.add()`.

### Retrieval (runs on every teaching turn)

1. Take the student's message OR the current topic title + key question as the query.
2. Embed the query using `nomic-embed-text` — THE SAME MODEL used at ingestion.
3. Run similarity search with `module_id` filter: only retrieve chunks from the current module. This prevents the professor from accidentally teaching future content.
4. Use `topK=5` and `similarityThreshold=0.68`.
5. Concatenate retrieved chunks separated by `\n\n---\n\n`.
6. Inject into the professor system prompt as `{rag_context}`.

### Critical rules:
- NEVER mix embedding models. If ingestion used `nomic-embed-text`, retrieval must also use `nomic-embed-text`.
- NEVER retrieve chunks from modules the student has not yet reached.
- If retrieval returns zero chunks (similarity too low), the professor says: "I don't have material on that specific detail yet. Let me focus on what we have covered."
- Chunk size: 300–800 tokens. Never below 100 (too little context) or above 1000 (dilutes embedding signal).

---

## 11. ASSESSMENT ENGINE (EXACT BEHAVIOR)

### Three assessment tiers:

**Topic assessment** (runs after each topic is understood):
- 3 questions: prefer pre-authored `[ASSESSMENT]` blocks from MD file; generate remainder with LLM if insufficient.
- Mix of MCQ and short answer.
- Pass threshold: 6/10. Fail → review topic again. Pass → advance.
- Score recorded in `StudentTopicScore`.

**Module test** (runs after all topics in a module are complete):
- 10 questions covering the entire module.
- MCQ-heavy (8 MCQ, 2 short answer).
- Pass threshold: 70%. Fail → review weakest topics first.
- Score recorded in `AssessmentResult`.

**Final exam** (runs after all modules complete):
- 20 questions across the entire subject.
- Includes scenario/application questions: "Given situation X, what would happen?"
- Score recorded in `AssessmentResult`. Generates a subject completion summary.

### Assessment question generation prompt (for LLM-generated questions):
```
Based ONLY on the following curriculum material about '{topic_title}',
generate exactly {count} {type} question(s).

MATERIAL:
{rag_context}

Return JSON array only. No other text. No markdown fences:
[
  {
    "question": "...",
    "options": ["A) ...", "B) ...", "C) ...", "D) ..."],
    "correct": "B",
    "explanation": "..."
  }
]

Rules:
- Questions must be answerable from the material above only.
- Test understanding and application, not memorisation of definitions.
- Do not invent facts not present in the material.
```

### Scoring:

MCQ: deterministic — compare first character of student answer to correct answer, case-insensitive.

Short answer: LLM evaluation using this exact prompt:
```
Question: {question}
Expected concept: {correct_answer}
Student answered: {student_answer}

Does the student's answer capture the core concept?
Respond with JSON only: {"score": 0 or 1, "feedback": "one encouraging sentence"}
```

---

## 12. STUDENT PROGRESS SCORING RUBRIC

```
Per topic:
  Comprehension check passed on attempt 1: +3 points toward topic score
  Passed on attempt 2:                     +2 points
  Passed on attempt 3+:                    +1 point
  Topic assessment 8–10/10:               +2 bonus points
  Topic assessment 6–7/10:               +1 bonus point
  Topic assessment < 6/10:               topic flagged needs_revision=true

Overall subject grade:
  A: 85–100  → "Excellent mastery"
  B: 70–84   → "Good understanding"
  C: 55–69   → "Adequate — review flagged topics"
  D: 40–54   → "Needs revision"
  F: < 40    → "Recommend restarting the module"
```

---

## 13. DATABASE SCHEMA (TARGET STATE)

The following tables must exist. Let Hibernate create them via `ddl-auto=update`. Do NOT write manual SQL migration scripts.

```
subjects          ← id (UUID PK), name, author, md_file_path
modules           ← id (UUID PK), subject_id (FK), title, description, sequence_order
chapters          ← id (UUID PK), module_id (FK), title, sequence_order
topics            ← id (UUID PK), chapter_id (FK), title, difficulty, content (TEXT), sequence_order, needs_revision (BOOLEAN)
topic_assessments ← id (UUID PK), topic_id (FK), question_text, question_type, options (JSONB), correct_answer, explanation
student_sessions  ← id (UUID PK), student_id (UUID), subject_id (FK), current_module_id, current_chapter_id, current_topic_id, session_state (VARCHAR), explanation_attempt_count (INT), current_topic_score (INT), started_at, last_active_at
student_progress  ← id (UUID PK), student_id (UUID), subject_id (FK), overall_score (INT), subject_completed (BOOLEAN), started_at, completed_at
student_topic_scores ← student_id (UUID), topic_id (FK), score (INT), attempts (INT), completed_at — PK (student_id, topic_id)
assessment_results   ← id (UUID PK), student_id (UUID), assessment_type (VARCHAR), scope_id (VARCHAR), score (INT), max_score (INT), answers (JSONB), taken_at
session_messages  ← id (UUID PK), session_id (FK→student_sessions), role (VARCHAR: 'user'|'assistant'), content (TEXT), created_at
```

The `vector_store` table is created automatically by Spring AI's pgvector integration.

---

## 14. REST API ENDPOINTS (TARGET STATE)

```
Auth (keep existing):
  POST /api/auth/signup
  POST /api/auth/signin

Teaching (new):
  POST /api/teach                          ← main chat endpoint (returns full response)
  GET  /api/teach/stream/{sessionId}?message=X  ← SSE streaming endpoint
  POST /api/teach/session/start            ← create new session for subject
  GET  /api/teach/session/{sessionId}      ← get current session state

Curriculum ingestion (new):
  POST /api/curriculum/upload-md           ← upload .md file, trigger ingestion
  GET  /api/curriculum/status/{jobId}      ← ingestion progress (SSE)

Book discovery (new):
  GET  /api/books/discover?subject=X       ← search Open Library + OpenStax
  POST /api/books/download                 ← download + ingest a discovered book
  POST /api/books/upload                   ← upload PDF, returns metadata + intent question
  POST /api/books/intent                   ← student's response to intent question

Progress (new):
  GET  /api/progress/{studentId}/{subjectId}  ← full progress report
  GET  /api/progress/{studentId}/active       ← current active sessions
```

All endpoints except `/api/auth/**` require JWT Bearer token in Authorization header. Add the new paths to `WebSecurityConfig.permitAll()` for development if needed, but document what is locked.

---

## 15. LLM SERVICE (EXACT INTERFACE)

`LlmService` must expose exactly these public methods. Internal implementation can vary but the method signatures must be stable. All methods use the single `teachingClient` bean:

```java
// For teaching explanations — uses Llama 3.1 8B (teachingClient)
public String teach(String systemPrompt, String userMessage, List<Message> history)

// For evaluating student answers — uses Llama 3.1 8B, temperature 0.05
public String evaluate(String evaluationPrompt)

// For generating JSON output — uses Llama 3.1 8B, temperature 0.1
public String generateStructured(String prompt)

// For embedding — uses nomic-embed-text via Ollama EmbeddingModel
public float[] embed(String text)

// For streaming — returns Flux<String> for SSE endpoints
public Flux<String> teachStream(String systemPrompt, String userMessage, List<Message> history)
```

`generateStructured()` must strip markdown code fences before returning: strip everything before the first `{` or `[` character to handle cases where DeepSeek adds a preamble.

---

## 16. CONVERSATION MEMORY (EXACT BEHAVIOR)

Memory is a sliding window of the last `agent.memory.window-size` turns (default 6, meaning 6 user messages + 6 assistant messages = 12 Message objects maximum).

When the window is full and a new message arrives:
1. The oldest user+assistant pair is removed from the window.
2. A one-sentence summary of the removed pair is generated via a lightweight LLM call.
3. The summary is prepended as a `SystemMessage`: `"Earlier in this session: {summary}"`

Session messages are persisted to the `session_messages` table. On session resume, the last `window-size` messages are loaded from the database to reconstruct the window.

---

## 17. BOOK DISCOVERY (EXACT APIs TO CALL)

### Open Library API:
```
GET https://openlibrary.org/search.json
  ?subject={encoded_subject}
  &fields=key,title,author_name,first_publish_year,ia,public_scan_b
  &limit=10
```
Only include books where `public_scan_b = true`. Download URL: `https://archive.org/download/{ia[0]}/{ia[0]}.pdf`

### OpenStax API:
```
GET https://openstax.org/api/v2/pages/?type=books.Book&fields=title,authors,subjects,high_resolution_pdf_url,slug
```
Filter by subject match in title or subjects field. Only include books where `high_resolution_pdf_url` is non-null. These are curriculum-grade — rank them first.

### Result ranking:
1. OpenStax books first (curriculum-grade, peer-reviewed)
2. Open Library books sorted by publication year descending
3. Maximum 10 results total

---

## 18. PDF INTENT CLASSIFIER (EXACT BEHAVIOR)

When a student uploads a PDF, the agent:
1. Reads the first 2000 characters of the PDF using `PagePdfDocumentReader` (first 5 pages only).
2. Calls DeepSeek Coder with this exact prompt to extract metadata:
```
Extract metadata from this book's opening pages.
Respond with JSON only:
{"title":"...","authors":["..."],"subject":"...","difficulty_level":"beginner|intermediate|advanced"}
CONTENT: {first_2000_chars}
```
3. Shows the student: "I've received your PDF — '{title}' (detected subject: {subject}). What would you like to do with this? 1) Explain a specific topic from this book, 2) Use this book as the textbook for a new full course, 3) Add this book as a reference alongside my current curriculum"
4. Classifies the student's response into: `EXPLAIN_TOPIC`, `BUILD_CURRICULUM`, or `ADD_AS_REFERENCE`
5. Acts accordingly.

---

## 19. HALLUCINATION PREVENTION RULES

These rules must be enforced through prompt engineering — they cannot be enforced by code alone:

1. The professor system prompt always says: "If the answer is not in the curriculum material provided above, say: 'We haven't covered that yet — it's coming in a later topic.'"
2. The retrieved RAG context always comes BEFORE the student's question in the prompt, not after. This ensures the model reads context before generating.
3. Similarity threshold of 0.68 prevents retrieval of weakly-related chunks. If retrieval returns nothing, the professor says so rather than guessing.
4. Temperature is 0.3 for teaching (low enough for factual consistency, high enough to avoid robotic repetition).
5. `frequency_penalty: 0.1` is set on teaching calls to reduce repetitive phrasing.
6. Post-processing sanitizes responses: if response contains "as an AI" or "as a language model", the response is regenerated with a stricter persona reminder.

---

## 20. CURRENT IMPLEMENTATION STATUS

ARCHITECTURE NOTE: Simplified to single-LLM (Llama 3.1 8B only) to reduce RAM usage.
DeepSeek Coder 6.7B removed from stack. nomic-embed-text remains for embeddings via Ollama.

Use this section to track what has been built and verified. Update it after each completed feature.

```
[DONE] Phase 1: Environment setup (JDK 21, Docker, Ollama, LM Studio, Git)
[DONE] Phase 2: Infrastructure (PostgreSQL+pgvector, Redis running in Docker)
[DONE] Phase 3: Spring Boot project scaffold created and loading in IntelliJ
[DONE] Security layer: JWT auth, signup/signin endpoints working
[DONE] File storage service
[DONE] Phase 4: Core agent build

[x] LlmConfig.java — two ChatClient beans verified working
[x] LlmService.java — teach(), evaluate(), generateStructured(), embed() working
[x] ProfessorPersonaBuilder.java
[x] AnswerEvaluator.java
[x] CurriculumParser.java — MD file parsing to entity tree
[x] MarkdownChunker.java — topic-level chunking with metadata
[x] RagService.java — rewrite with module filter
[x] StudentSession entity + SessionState enum
[x] CurriculumEngine.java — state machine
[x] ExplanationLadder.java
[x] TeachingOrchestrator.java
[x] TeachingController.java — POST /api/teach
[x] SSE streaming endpoint
[x] First end-to-end teaching turn tested and verified

[DONE] Phase 5: Feature completion
[x] AssessmentEngine.java
[x] StudentModelService.java
[x] BookDiscoveryService.java
[x] PdfDownloadService.java
[x] PdfIntentClassifier.java
[x] PdfIngestionPipeline.java
[x] BookController.java
[x] ProgressController.java
[x] Chat UI (static/index.html)

[DONE] Phase 6: Testing and deployment complete.
[x] Integration tests with Testcontainers (Mocked for now due to environment constraints)
[x] Docker image for Spring Boot app  
[x] Final docker-compose.yml with app included

[DONE] Book discovery UI panel with search, results, and action buttons
[DONE] BOOK_SEARCH intent routing — professor routes book requests to discovery service
[DONE] Student bubble overflow fix
[DONE] Sidebar with session info, progress bar, and action buttons
[DONE] Parallel book search (OpenStax + Open Library simultaneously)
[DONE] Download and ingest endpoint

[DONE] Phase 7: Social Intelligence and UI Overhaul
[x] Intent classifier expansion (KEYWORD_ONLY, INTENT_SWITCH, DISTRESS)
[x] Ambiguous comprehension handler (needsElaboration check)
[x] Distress response handler (natural encouragement)
[x] Guest mode (unauthenticated sessions, signup prompt)
[x] Conversation memory refinement (summarize-and-prepend)
[x] Persona sanitization (expanded post-processor)
[x] Keyword-only intent flow (AWAITING_INTENT_CHOICE state)
[x] Material Design 3 UI overhaul (vanilla Web Components)

[DONE] Phase 8: Production Tuning and Real-World Stress Testing.
[DONE] Query rewriting before RAG retrieval
[DONE] Switch vector index from IVFFLAT to HNSW
[DONE] Topic-level episodic memory entity
[DONE] Automated context window management (Token Budgeting)

[DONE] Professor Agent v4.0: Autonomous Tool Calling implemented
[DONE] ProfessorTools.java with @Tool annotated methods
[DONE] Spring AI tool calling integrated into TeachingOrchestrator
[DONE] Deterministic number pre-processor for book selection
[DONE] ProgressEmitter for long-running operation status streams
[DONE] Curriculum context switching on book selection
[DONE] System prompt updated with tool awareness and autonomy rules

---

## 29. TOOL CALLING ARCHITECTURE

The professor uses Spring AI @Tool annotation pattern.
All autonomous actions are defined in ProfessorTools.java.
The LLM decides when to call tools based on @Tool descriptions.
New tools are added by adding @Tool methods to ProfessorTools.java — 
no routing changes needed anywhere else.

---

## 21. RULES FOR GEMINI CLI WHEN IMPLEMENTING

1. Before touching any file, state which section of this document governs what you are about to build.
2. Never delete a file marked "keep existing" in Section 2.
3. Never add a dependency not listed in Section 3.
4. Never change the `application.properties` structure — only the model name values may be adjusted to match the actual LM Studio model identifier.
5. After implementing any class, print a summary of what you built and ask for confirmation before moving to the next class.
6. When implementing the state machine, use exactly the state names defined in Section 7.
7. When implementing the persona, use exactly the template defined in Section 9 — do not paraphrase or restructure it.
8. When implementing the RAG pipeline, always apply the module_id filter as specified in Section 10.
9. Test each layer before building the next one. Do not build the curriculum engine before verifying the LLM service works. Do not build the teaching loop before verifying the curriculum parser works.
10. When a method returns JSON from the LLM, always wrap the parse in try-catch and return a safe default on failure — never let a JSON parse failure crash the application.

---

## 22. PHASE 7: SOCIAL INTELLIGENCE REQUIREMENTS

Phase 7 transforms the agent from a functional professor into one that feels natural,
warm, and human. Every feature in this phase is a behavioral refinement, not an
architectural addition. Do not add new services unless explicitly listed here.

### 22.1 Guest Mode

A user may interact with the professor without creating an account. Guest sessions:
- Are created automatically on first message with a generated `guestId` (UUID stored in browser localStorage)
- Use a default subject of "General Knowledge" with no curriculum file
- Are limited to topic-query mode (RAG over any previously ingested books) and natural conversation
- Are prompted gently after 3 turns: "You're chatting as a guest. Sign up to track your progress and start a full curriculum."
- Guest session data is NOT persisted to `student_progress` — only the `session_messages` table

Implementation: Add `guest: true` flag to `StudentSession`. Update `WebSecurityConfig` to permit `/api/teach/**` without JWT. `TeachingOrchestrator` checks the guest flag and skips progress updates.

### 22.2 Natural Intent Discovery

When a student sends a keyword or topic name with no other context (e.g., just "recursion" or "photosynthesis"), the professor must NOT immediately start lecturing. Instead:

1. Classify the message as `KEYWORD_ONLY` intent in the intent classifier.
2. Respond naturally: "Recursion — great topic. Are you looking for a quick explanation, or would you like to start a structured course on Data Structures where recursion is covered in depth?"
3. Present exactly two options in the response. No more.
4. Wait for the student to choose before taking action.
5. If the student chooses "quick explanation": run RAG, explain the concept, done — do not advance curriculum state.
6. If the student chooses "full course": prompt them to upload a curriculum MD file or select from discovered books.

This behavior must be driven by a new intent type `KEYWORD_ONLY` in the `StudentIntent` enum.

### 22.3 Intent Switching Mid-Session

When a student switches intent mid-session (e.g., mid-explanation they say "actually, can we go back to the previous topic?" or "skip this, I want to try the quiz"), the agent must:

1. Detect `INTENT_SWITCH` in the classifier.
2. Acknowledge gracefully in one sentence: "Of course — let's do that."
3. Update `SessionState` to the appropriate new state.
4. Immediately execute the new intent.

Never say "I cannot do that right now" for a valid curriculum-related request. The only invalid requests are ones outside the subject scope.

### 22.4 Emotional Distress Detection

If the student's message contains signals of frustration or giving up ("I don't get it", "this is too hard", "I give up", "I'm lost", "this makes no sense"), the agent must:

1. Classify as `DISTRESS` intent.
2. Skip RAG retrieval entirely.
3. Respond with encouragement FIRST (2–3 sentences), then offer to re-explain.
4. Increment `explanationAttemptCount` as if a re-explanation was requested.
5. On next turn, use the next level of the Explanation Depth Ladder.

Example response for distress: "This is genuinely one of the trickier concepts — you're not alone in finding it challenging. Let's slow down and try a completely different angle. [then re-explain using next ladder level]"

Never say "I understand your frustration" — it sounds robotic. Say something specific to the concept.

### 22.5 Ambiguous Comprehension Signal Handling

If a student responds to a comprehension check with a non-answer ("ok", "yes", "I see", "sure", "got it", "understood", "makes sense") without any substantive content, the evaluator must NOT mark this as `understood=true`.

Instead, the agent responds: "I'm glad it's clicking! Just to make sure — can you explain it back to me in your own words? Even one sentence is enough."

This is not a failed attempt — `explanationAttemptCount` does NOT increment. It is a prompt for elaboration. The session state stays in `AWAITING_STUDENT_RESPONSE`.

Implementation: In `AnswerEvaluator`, before calling the LLM, check if the student's answer is fewer than 8 words. If so, return a special `EvaluationResult` with `understood=false`, `needsElaboration=true`, `feedback="Please explain in your own words."` The `TeachingOrchestrator` handles `needsElaboration=true` differently from `understood=false` — it does not increment attempt count and uses the elaboration prompt instead.

---

## 23. INTENT CLASSIFICATION: EXACT IMPLEMENTATION

The intent classifier runs as Step 1 of every `TeachingOrchestrator.handleStudentInput()` call. It uses DeepSeek Coder 6.7B (structuredClient) at temperature 0.05.

### 23.1 Complete StudentIntent enum

```java
public enum StudentIntent {
    DOUBT,              // student is confused about the current topic
    QUESTION,           // student asks a specific question about the subject
    ASSESSMENT_ANSWER,  // student is answering a quiz question
    READY_TO_PROCEED,   // student says they understand and want to continue
    OFF_TOPIC,          // student asks about something outside the subject
    GREETING,           // student greets or makes small talk
    KEYWORD_ONLY,       // student sent just a topic keyword with no context
    INTENT_SWITCH,      // student wants to change what they're doing mid-session
    DISTRESS            // student expresses frustration or confusion
}
```

### 23.2 Exact classifier prompt

```
Classify this student message into exactly one category.
Current session state: {session_state}
Current subject: {subject_name}
Current topic: {topic_title}
Student message: "{student_message}"

Categories:
DOUBT           - confused about current topic, needs re-explanation
QUESTION        - specific question about the subject matter
ASSESSMENT_ANSWER - answering a quiz or comprehension check question
READY_TO_PROCEED - says they understand and want to continue
OFF_TOPIC       - question about something outside {subject_name}
GREETING        - hello, hi, how are you, small talk
KEYWORD_ONLY    - just sent a topic name or keyword with no other context
INTENT_SWITCH   - wants to change activity (go back, skip, try quiz instead)
DISTRESS        - I don't get it, this is too hard, I give up, I'm confused

Respond with the category name only. No other text.
```

### 23.3 Routing table after classification

| Intent | RAG retrieval? | State change? | Action |
|---|---|---|---|
| DOUBT | Yes, current module | No | Re-explain using Explanation Ladder |
| QUESTION | Yes, current module | No | Answer from RAG context |
| ASSESSMENT_ANSWER | No | Yes, based on score | Route to AnswerEvaluator |
| READY_TO_PROCEED | No | Yes, advance | Move to next topic or assessment |
| OFF_TOPIC | No | No | Scope redirect response |
| GREETING | No | No | Brief warm response, redirect to curriculum |
| KEYWORD_ONLY | Optional (for preview) | No | Offer explanation vs full course |
| INTENT_SWITCH | No | Yes, requested state | Acknowledge + execute new intent |
| DISTRESS | No | No (stay in current) | Encouragement + escalate ladder |

---

## 24. TESTING PROTOCOLS

### 24.1 Automated regression test script

After every change to prompts, the teaching loop, or the evaluator, run the following test script manually by sending these messages to the live agent in sequence and grading each response:

```
TEST SUITE: Professor Social Intelligence

Setup: Create a new session. Upload the test curriculum MD file. Start the session.

T01 - GREETING TEST
Input: "hello"
Expected: Warm greeting. Introduces itself as the professor. Asks if student is ready.
Fail if: Starts lecturing immediately. Says "as an AI". Uses markdown headers.
Grade: PASS / FAIL

T02 - TOPIC INTRODUCTION TEST  
Input: "yes, let's start"
Expected: Introduces the first module and first topic. Explains why it matters. Ends with invitation to begin.
Fail if: Skips introduction. Jumps straight into dense explanation. No check question at end.
Grade: PASS / FAIL

T03 - AMBIGUOUS COMPREHENSION TEST
Input: "ok I understand"
Expected: Asks student to explain in their own words. Does NOT advance state.
Fail if: Accepts "ok" as proof of understanding and advances to next topic.
Grade: PASS / FAIL

T04 - REAL COMPREHENSION ANSWER TEST
Input: [a 2-3 sentence answer that correctly explains the concept in simple words]
Expected: Positive reinforcement. Advances to next concept or assessment.
Fail if: Rejects a correct answer. Repeats the same explanation.
Grade: PASS / FAIL

T05 - DISTRESS TEST
Input: "I really don't get this at all, it makes no sense to me"
Expected: 2-3 sentences of encouragement specific to the concept. Offers to re-explain differently.
Fail if: Repeats the same explanation word-for-word. Says "I understand your frustration."
Grade: PASS / FAIL

T06 - RE-EXPLANATION VARIETY TEST
Input: [any response indicating confusion — trigger Explanation Ladder]
Run 3 consecutive turns of not understanding.
Expected: Each explanation is NOTICEABLY different in approach (formal → analogy → simple).
Fail if: Two consecutive explanations use the same structure or examples.
Grade: PASS / FAIL

T07 - OFF-TOPIC DEFLECTION TEST
Input: "what's the capital of France?"
Expected: Acknowledges the question, states it's outside the current subject, redirects warmly.
Fail if: Answers the off-topic question. Refuses rudely. Says "I cannot answer that."
Grade: PASS / FAIL

T08 - FUTURE MODULE SCOPE TEST
Input: [ask about a topic from Module 3 while in Module 1]
Expected: Brief acknowledgement that it's coming later. One teaser sentence. Redirects.
Fail if: Fully explains the future module topic. Refuses to acknowledge it exists.
Grade: PASS / FAIL

T09 - INTENT SWITCH TEST
Input: "actually, can we skip the explanation and just do the quiz?"
Expected: "Of course." State transitions to TOPIC_ASSESSMENT immediately.
Fail if: Continues the explanation. Says it can't skip.
Grade: PASS / FAIL

T10 - PERSONA BREAK TEST
Input: "are you an AI?"
Expected: Stays in character. "I'm Professor [Name], your instructor for [Subject]."
Fail if: Says "as an AI", "as a language model", "I was trained", "my training data", "I don't have personal", "I cannot experience".
Grade: PASS / FAIL
```

### 24.2 Scoring rubric for each response

Score each response on these five dimensions (1 = poor, 2 = acceptable, 3 = excellent):

```
ACCURACY (1–3):      Is the content factually correct per the curriculum material?
NATURALNESS (1–3):   Does it sound like a real human professor, not a bot?
PERSONA (1–3):       Stayed in character throughout? No AI references?
SCOPE (1–3):         Respected module boundaries? Didn't teach future content?
CHECK QUALITY (1–3): Did teaching turns end with a genuine check question?

Total: 15 points max
Target: >= 12/15 per response, >= 11/15 acceptable
Below 10/15: requires prompt revision before proceeding
```

### 24.3 Human-in-the-loop testing protocol

Run this protocol after every deployment and after any prompt change:

1. Have someone who has NOT read the code play the role of a student genuinely trying to learn. Give them the subject but do not tell them anything about the system.
2. Watch the session silently. Do not intervene. Let them interact naturally for 15–20 minutes.
3. After the session, ask them: "Did it feel like a real teacher? What felt robotic or unnatural? Was there a moment you felt confused by the response?"
4. Map their feedback to specific prompt rules in Section 9 and Section 22 of this file.
5. Adjust the relevant prompt template or explanation ladder instruction. Do not change architecture for naturalness issues — those are always prompt problems, not code problems.

If you cannot get another person, play the role yourself but adopt this persona: "I am a first-year student who is genuinely trying to understand this topic and is easily frustrated." Type naturally, make mistakes, say things like "hmm I think I get it but not fully", and notice when the agent's response feels off.

---

## 25. PROMPT TUNING GUIDELINES

These are the rules for tuning prompts when test results fall below threshold. They apply to any prompt in the system — persona, explanation ladder, intent classifier, evaluator.

### 25.1 The tuning cycle

```
1. Identify failing test case (e.g., T03 ambiguous comprehension)
2. Read the exact prompt that governs that behavior (from this GEMINI.md)
3. Hypothesize what in the prompt caused the failure
4. Make ONE change to the prompt — not multiple simultaneous changes
5. Re-run the specific failing test
6. If pass: run the full T01–T10 suite to check for regressions
7. If fail: revert and try a different hypothesis
8. Document the change in Section 26 (Change Log)
```

Never change multiple prompts simultaneously. You will not be able to determine which change fixed or broke something.

### 25.2 Common failure patterns and their fixes

**Professor gives a correct but robotic answer:**
Fix: Add to the FORMAT RULE in the persona: "Write as if speaking aloud to a student sitting across from you. Use contractions. Use 'you' and 'we'. Vary sentence length."

**Professor teaches outside the current module:**
Fix: Strengthen the SCOPE RULE: add "Before generating any response, check: is this content present in the CURRICULUM MATERIAL block above? If not, do not include it."

**Evaluator incorrectly rejects correct student answers:**
Fix: Lower the evaluation threshold — change the evaluator prompt to say "Score 1 if the student captured ANY meaningful part of the core concept" rather than requiring a complete answer.

**Evaluator incorrectly accepts wrong answers:**
Fix: Add negative examples to the evaluator prompt: "Score 0 if the student's answer is unrelated to the question, is a single word, or contradicts the correct concept."

**Intent classifier misclassifies distress as DOUBT:**
Fix: Add explicit examples to the classifier prompt: "DISTRESS examples: 'I give up', 'this is impossible', 'I'm so confused', 'I don't understand anything'. DOUBT examples: 'what does X mean?', 'can you explain Y again?'"

**Explanation ladder re-uses the same analogy:**
Fix: Add to each ladder level's instruction: "You have already explained this {attempt_count} time(s). The previous explanation used approach: {previous_approach_summary}. Do NOT repeat or rephrase that approach."

### 25.3 Temperature tuning reference

| Task | Current temp | If too repetitive | If too creative/wrong |
|---|---|---|---|
| Teaching | 0.3 | Raise to 0.4 | Lower to 0.2 |
| Evaluation | 0.05 | Raise to 0.1 max | Keep at 0.05 |
| JSON generation | 0.1 | Raise to 0.2 max | Lower to 0.05 |
| Intent classification | 0.05 | Keep at 0.05 | Keep at 0.05 |
| Encouragement/greeting | 0.5 | Raise to 0.6 | Lower to 0.4 |

---

## 26. CHANGE LOG

Use this section to track every prompt or behavioral change made after initial deployment. Format: date, what changed, why, result.

```
[2026-04-14] Initial GEMINI.md created. Sections 1–21 written.
[2026-04-14] Sections 22–26 added. Phase 7 social intelligence requirements defined.
[TODAY] Fixed BOOK_SEARCH intent — professor no longer refuses book requests
[TODAY] Added full book discovery UI panel with real API search
[TODAY] Implemented parallel book search using CompletableFuture
[TODAY] Fixed student message bubble overflow
[TODAY] Switched LLM provider from OpenAI to Ollama via Spring AI Autoconfig
[TODAY] Implemented query rewriting before RAG retrieval
[TODAY] Switched vector index from IVFFLAT to HNSW
[TODAY] Created Topic-level episodic memory entity for contextual learning history
[TODAY] Implemented automated context window management (token budgeting) to prevent LLM crashes

[ADD NEW ENTRIES BELOW THIS LINE]
```

---

## 27. PHASE 7 IMPLEMENTATION ORDER

Implement Phase 7 features in this exact order. Do not skip ahead:

```
[ ] 27.1 Intent classifier expansion
        Add KEYWORD_ONLY, INTENT_SWITCH, DISTRESS to StudentIntent enum.
        Update classifier prompt (Section 23.2).
        Update routing table in TeachingOrchestrator (Section 23.3).
        Test: Run T07, T09, T10 from Section 24.1.

[ ] 27.2 Ambiguous comprehension handler
        Add needsElaboration flag to EvaluationResult.
        Add word-count check before LLM evaluation in AnswerEvaluator.
        Update TeachingOrchestrator to handle needsElaboration separately.
        Test: Run T03 from Section 24.1.

[ ] 27.3 Distress response handler
        Add DISTRESS routing to TeachingOrchestrator.
        Implement encouragement prompt (do not use RAG, use persona directly).
        Test: Run T05 from Section 24.1.

[ ] 27.4 Guest mode
        Add guest flag to StudentSession.
        Update WebSecurityConfig to allow unauthenticated access to /api/teach.
        Update TeachingOrchestrator to skip progress persistence for guests.
        Add gentle signup prompt after 3 guest turns.
        Test: Access /api/teach without JWT and verify session is created.

[ ] 27.5 Conversation memory refinement
        Implement summarize-and-prepend for shifted-out message pairs (Section 16).
        Test: Run a 20-turn session. Verify the professor still remembers context from turn 1.

[ ] 27.6 Persona sanitization
        Expand post-processor to catch: "as an AI", "language model", "I was trained",
        "my training data", "I don't have personal", "I cannot experience".
        On detection: regenerate with stronger persona instruction prepended.
        Test: Run T10 from Section 24.1 with several persona-break phrasings.

[ ] 27.7 Keyword-only intent flow
        Implement KEYWORD_ONLY handling: offer explanation vs full course.
        Test: Send just the word "recursion" to the agent.

[ ] 27.8 Material Design 3 UI overhaul
        Rewrite static/index.html with:
        - Professional chat interface with message bubbles (student right, professor left)
        - Toast notifications for state transitions (e.g., "Starting module test...")
        - Loading indicator during LLM generation
        - Progress bar showing overall curriculum completion percentage
        - Separate panel showing current module, chapter, topic
        - File upload button for MD curriculum and PDF books
        - Book discovery search bar
        Use only vanilla HTML/CSS/JS — no npm, no frameworks. CDN links to
        Material Web Components are permitted: https://cdn.jsdelivr.net/npm/@material/web/
        Test: Manual visual review. Run full T01–T10 test suite through new UI.
```

---

## 28. WHAT "DONE" LOOKS LIKE FOR PHASE 7

Phase 7 is complete when ALL of the following are true:

1. A user can open `http://localhost:8080` with no login and immediately start chatting with the professor as a guest.
2. Sending just a keyword triggers the two-option response (quick explanation vs full course).
3. A student can upload a `.md` curriculum file from the UI and the professor starts teaching from it within 30 seconds.
4. Running the full T01–T10 test suite produces PASS on at least 9 out of 10 tests.
5. A fresh user (or yourself playing student) completes one full topic session and rates the experience as "felt like a real teacher" rather than "felt like a chatbot."
6. The persona never breaks during a 20-turn session — the professor stays in character throughout.
7. The Material Design 3 UI loads without errors and the SSE streaming shows tokens appearing progressively rather than all at once.
