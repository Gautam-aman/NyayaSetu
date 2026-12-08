# NyaySetu: Privacy-First Legal RAG Search Engine

Search and question Indian court judgments with retrieval-augmented generation (RAG) that runs entirely on your own machine. Judgments are parsed, chunked and embedded locally with Ollama, stored in Milvus, and answered by a local Llama 3.1 model, so documents never leave your infrastructure.

![NyaySetu](./logo.png)

## Architecture walkthrough

![NyaySetu architecture walkthrough (animated)](docs/media/nyaysetu.gif)

*48 seconds: what runs where, how a judgment is indexed (dedupe, extraction, chunking, embeddings), and how a question is answered with cited sources. [Watch the MP4 in higher quality](docs/media/nyaysetu.mp4).*

## How it works

```
React UI (Vite)
   │  upload PDF                      ask a question
   ▼                                       ▼
POST /api/v1/ingest/upload          POST /api/v1/rag/query
   │                                       │
   ├─ SHA-256: skip files already indexed  ├─ embed question (Ollama, nomic-embed-text)
   ├─ save file, Document = PENDING        ├─ top-5 cosine search in Milvus
   └─ @Async IngestWorker                  ├─ build prompt from retrieved passages
        ├─ Apache Tika text extraction     └─ Llama 3.1 via Ollama → answer + sources
        ├─ Tess4J OCR if text < 200 chars
        ├─ 800-word chunks, 200-word overlap (char offsets stored)
        ├─ 768-dim embeddings (nomic-embed-text)
        └─ Milvus insert (IVF_FLAT, COSINE)  → Document = COMPLETED / FAILED
```

| Component | Technology |
|-----------|------------|
| Backend | Java 21, Spring Boot 4 (Web MVC + WebClient) |
| Frontend | React 19, Vite, Tailwind |
| Text extraction | Apache Tika 2.9, Tess4J (OCR fallback for scanned PDFs) |
| Embeddings | Ollama `nomic-embed-text` (768 dimensions) |
| Vector store | Milvus 2.4 (IVF_FLAT index, cosine similarity) |
| LLM | Ollama `llama3.1` |
| Metadata | MySQL 8 (documents, chunks, ingestion status) |

## API

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/ingest/upload` | Multipart `file`. Returns the document (status `PENDING`), or the existing one if the same file was already indexed. Max 50 MB. |
| GET | `/api/v1/ingest/status/{id}` | Ingestion status: `PENDING`, `PROCESSING`, `COMPLETED`, `FAILED` (with error message). |
| GET | `/api/v1/ingest/documents` | All uploaded documents. |
| POST | `/api/v1/rag/query` | `{"query": "..."}` → `{"answer": "...", "sources": [{docId, chunkIndex, text, score}]}` |

## Run locally

Prerequisites: Docker, Java 21, Node 20+, and [Ollama](https://ollama.com/download) with the two models:

```bash
ollama pull nomic-embed-text
ollama pull llama3.1
```

**Option A: everything except Ollama in Docker**

```bash
cd Backend
docker compose up -d --build      # MySQL, Milvus (+ etcd, MinIO) and the backend on :8080
```

The backend container reaches Ollama on your host through `host.docker.internal`.

**Option B: backend from your IDE**

```bash
cd Backend
docker compose up -d mysql etcd minio milvus
./mvnw spring-boot:run
```

**Frontend**

```bash
cd Frontend
npm install
npm run dev                       # http://localhost:5173
```

### Configuration

All settings in `application.properties` can be overridden with environment variables:
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `MILVUS_HOST`, `MILVUS_PORT`, `OLLAMA_BASE_URL`,
`OLLAMA_EMBEDDING_MODEL`, `OLLAMA_CHAT_MODEL`, `UPLOAD_DIR`, `MAX_UPLOAD_SIZE`, `TESSDATA_PREFIX`.

For OCR outside Docker, install Tesseract (`brew install tesseract` or `apt install tesseract-ocr`) and set
`TESSDATA_PREFIX` to the folder that contains `eng.traineddata`.

## Try it

Upload `sample_test_judgment.pdf` from this repo, or a public judgment such as
*Justice K.S. Puttaswamy v. Union of India* (right to privacy), then ask:

```
What did the Supreme Court say about the right to privacy?
Which constitutional articles were discussed?
```

## Limitations and next steps

- Retrieval is vector-only; adding BM25 keyword search (hybrid retrieval) would help with exact citations and section numbers.
- No authentication; run it on a trusted machine or network.
- No document deletion yet (the vectors and chunks stay in Milvus and MySQL).
- The only automated test starts the whole application and needs MySQL and Milvus running; CI compiles the backend and lints and builds the frontend.

## License

MIT
