# ⚖️ Legal Judgement Search Engine — RAG Powered (Spring Boot + React + Milvus + OpenAI)

A production-grade **Retrieval-Augmented Generation (RAG)** system built for searching, summarizing, and understanding Indian court judgments.  
This project demonstrates **full-stack AI engineering**, including document ingestion, OCR, chunking, embeddings, vector search, hybrid retrieval, and LLM-powered response generation.

Built with:

✔ **Spring Boot** (Backend)  
✔ **React + Tailwind** (Frontend)  
✔ **Milvus** (Vector Database)  
✔ **OpenAI Embeddings + LLM**  
✔ **Apache Tika + Tess4J** (PDF extraction + OCR)  
✔ **Elasticsearch** (Optional BM25 Retrieval)

---

## 🚀 Features

### 🔍 Intelligent Legal Search  
- Natural-language legal queries  
- Summaries with source citations  
- Accurate retrieval from judgments

### 📄 PDF Judgment Ingestion  
- Upload Supreme Court/High Court judgments  
- Automatic text extraction (Tika)  
- OCR support for scanned PDFs (Tess4J + Tesseract)

### 🧠 Advanced RAG Pipeline  
- Semantic chunking  
- OpenAI embedding generation  
- Vector search using Milvus  
- LLM-powered legal responses

### 🎨 Modern Frontend  
- React + Vite  
- Tailwind UI  
- Chat-style query interface  
- PDF upload panel

---

## 🏛️ Architecture Overview

```
User → React UI → Spring Boot API  
         → OCR + Extraction  
         → Chunking + Embeddings  
         → Milvus Vector Search  
         → LLM Answer Generation
```

---

## 📂 Directory Structure

```
legalrag/
│
├── backend/ (Spring Boot)
│   ├── ingestion/
│   ├── embeddings/
│   ├── vectordb/
│   ├── retrieval/
│   └── controller/
│
└── frontend/ (React)
    ├── components/
    ├── api.js
    ├── App.jsx
    ├── index.css
    └── main.jsx
```

---

## 🖥️ Backend Setup

### Requirements
- Java 17+
- Maven
- Docker (Milvus + Postgres)
- OpenAI API key
- Tesseract OCR installed

### Start Services
```bash
docker-compose up -d
```

### Run Backend
```bash
cd backend
mvn spring-boot:run
```

---

## 🎨 Frontend Setup

```bash
cd frontend
npm install
npm run dev
```

Frontend → http://localhost:3000  
Backend → http://localhost:8080/api/v1

---

## 📤 Testing

### Upload a case PDF:
- Puttaswamy (Right to Privacy)  
  https://main.sci.gov.in/supremecourt/2012/35071/35071_2012_Judgement_24-Aug-2017.pdf

### Ask questions:
```
What did the court say about privacy?
Summarize the judgment.
```

---

## 🧩 Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Spring Boot |
| OCR | Apache Tika + Tess4J |
| Embeddings | OpenAI |
| Vector DB | Milvus |
| DB | PostgreSQL |
| Frontend | React + Vite + Tailwind |
| Deployment | Docker |

---

## 🏆 Why This Project Stands Out
- Real-world application  
- End-to-end RAG pipeline  
- Scalable backend architecture  
- Strong recruiter appeal

---

## 📜 License
MIT License
