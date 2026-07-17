# AI-Powered Resume Analyzer

Full-stack app that compares a resume against a job description and returns an
ATS match score, matching/missing skills, an experience summary, improvement
suggestions, and rewritten bullet points — powered by the OpenAI API.

## Stack

- **Backend:** Java 21, Spring Boot 3.3, Spring Data JPA, PostgreSQL
- **File parsing:** Apache PDFBox (PDF), Apache POI (DOCX)
- **AI:** OpenAI Chat Completions API (`gpt-4o-mini` by default, swappable)
- **Frontend:** React 18 (Vite), React Router, Tailwind CSS, Axios

## Project Structure

```
resume-analyzer/
├── backend/                        Spring Boot API
│   └── src/main/java/com/resumeanalyzer/
│       ├── controller/             REST endpoints
│       ├── service/                Extraction, OpenAI call, scoring/analysis
│       ├── model/                  JPA entities
│       ├── repository/             Spring Data repositories
│       ├── dto/                    Request/response shapes
│       └── exception/              Global error handling
└── frontend/                       React app
    └── src/
        ├── pages/                  Home, Analyze, Result, Reports
        ├── api/                    Axios client
        └── App.jsx                 Routing
```

## Quickest Start: Docker Compose

Requires Docker + Docker Compose (v2.20+ — check with `docker compose version`).
The backend talks to any OpenAI-compatible chat completions API — pick one:

| Option | Cost | Setup effort | Notes |
|---|---|---|---|
| **Groq** (recommended) | Free tier | Sign up, copy a key | Fast, no local hardware needed |
| OpenAI | Paid | Sign up, add billing, copy a key | Best quality |
| Ollama | Free | Nothing to sign up for | Fully local, needs 8GB+ free RAM |

```bash
cp .env.example .env
```

### Option A: Groq (recommended — free, no local model needed)

1. Sign up at **https://console.groq.com**
2. Create a key at **https://console.groq.com/keys**
3. Open `.env` and uncomment/fill in the Groq block:
   ```
   OPENAI_API_KEY=gsk_your_groq_key_here
   OPENAI_API_URL=https://api.groq.com/openai/v1/chat/completions
   OPENAI_MODEL=openai/gpt-oss-20b
   OPENAI_JSON_MODE=true
   ```
   (Groq's model lineup changes fairly often — if this model ever stops
   working, check **https://console.groq.com/docs/models** for the current
   recommended general-purpose model.)
4. Start everything — note there's **no `--profile local-llm` flag**, so
   Ollama is skipped entirely and this comes up fast:
   ```bash
   docker compose up --build
   ```

### Option B: OpenAI (paid, best quality)

Uncomment the OpenAI block in `.env` instead, fill in your key, same command
as above (no profile flag).

### Option C: Ollama (free, fully local)

Leave the `OPENAI_*` lines commented out in `.env` (defaults already point at
Ollama), then start with the `local-llm` profile so the Ollama containers
actually run:
```bash
docker compose --profile local-llm up --build
```
First run downloads the model (a few GB) — this needs real free RAM (8GB+)
or the model process gets OOM-killed. If you hit `llama-server process has
terminated: signal: killed`, that's what happened — either increase Docker's
memory limit or switch to Option A or B instead.

---

- Frontend: http://localhost:5173
- Backend API: http://localhost:8080/api
- Postgres: localhost:5432 (user/pass from `.env`, db `resume_analyzer`)

Tables are created automatically on first backend startup (`ddl-auto: update`).

Useful commands:

```bash
docker compose up --build       # (re)build and start everything
docker compose up -d            # start in the background
docker compose logs -f backend  # tail backend logs
docker compose down             # stop containers, keep data (and model, if using Ollama)
docker compose down -v          # stop and wipe Postgres data AND any downloaded Ollama model
```

Changing `.env` values only needs `docker compose up -d` (no `--build`) —
except `VITE_API_URL`, which is baked into the frontend at build time, so
that one needs `--build` to take effect.

---

## Manual Setup (without Docker)

### 1. Database Setup

```bash
createdb resume_analyzer
# or: psql -U postgres -c "CREATE DATABASE resume_analyzer;"
```

Tables are auto-created by Hibernate (`ddl-auto: update`) on first run, or you
can run `backend/src/main/resources/schema.sql` manually if you prefer explicit
control (recommended for production).

### 2. Backend Setup

```bash
cd backend

# Set required environment variables
export OPENAI_API_KEY=sk-your-key-here
export DB_USERNAME=postgres
export DB_PASSWORD=postgres

mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

**Note on the AI provider:** `OpenAIService.java` calls the standard
`/v1/chat/completions` endpoint. It defaults to OpenAI, but is fully
configurable via env vars — set `OPENAI_API_URL` to Ollama's OpenAI-compatible
endpoint (`http://localhost:11434/v1/chat/completions`), `OPENAI_MODEL` to
your local model name, `OPENAI_JSON_MODE=false`, and `OPENAI_API_KEY` to any
non-empty placeholder (Ollama doesn't check it).

### 3. Frontend Setup

```bash
cd frontend
npm install
npm run dev
```

Opens on `http://localhost:5173`. It talks to the backend at
`http://localhost:8080/api` by default — override with a `.env` file:

```
VITE_API_URL=http://localhost:8080/api
```

## API Reference

| Method | Endpoint                     | Description                              |
|--------|-------------------------------|-------------------------------------------|
| POST   | `/api/resume/analyze`         | multipart: `resume` (file) + `jobDescription` (text) → full analysis |
| GET    | `/api/resume/reports`         | List saved reports (id, filename, score, date) |
| GET    | `/api/resume/reports/{id}`    | Full analysis for one report              |
| DELETE | `/api/resume/reports/{id}`    | Delete a report                           |

### Example: `POST /api/resume/analyze` response

```json
{
  "reportId": 1,
  "atsScore": 76,
  "scoreBreakdown": {
    "skillsMatch": 30,
    "experienceMatch": 20,
    "keywordMatch": 15,
    "formattingClarity": 11
  },
  "matchingSkills": ["Java", "Spring Boot", "AWS"],
  "missingSkills": ["React", "Kafka", "Kubernetes"],
  "experienceSummary": "...",
  "suggestions": ["Add more detail about microservices...", "..."],
  "improvedBullets": [
    { "original": "Worked on APIs using Spring Boot.",
      "improved": "Developed and optimized Spring Boot REST APIs, reducing response time by 36%..." }
  ]
}
```

## How Scoring Works

The AI is prompted to return a strict JSON object with four sub-scores that
sum to 100:

- **Skills Match** (0–40) — required job-description skills found in the resume
- **Experience Match** (0–25) — seniority/domain alignment
- **Keyword Match** (0–20) — presence of important JD phrases
- **Formatting/Clarity** (0–15) — ATS-friendliness of the resume text

The backend clamps and sums these server-side rather than trusting a single
score from the model, which makes the breakdown auditable and harder to game
with prompt injection from resume content.

## Deployment Notes

- **Docker:** `backend/Dockerfile` and `frontend/Dockerfile` are multi-stage
  builds (Maven→JRE and npm→Nginx respectively). `docker-compose.yml` wires
  them together with Postgres — see the Docker Compose section above.
- **Secrets:** never commit `OPENAI_API_KEY` or `.env`; inject via environment
  variables in whatever host you use (Render, Railway, AWS ECS/Elastic
  Beanstalk, etc.). `.env.example` shows what's needed.
- **CORS:** update `CORS_ORIGINS` (env var, or `app.cors.allowed-origins` in
  `application.yml`) to your deployed frontend URL.

## Known Limitations / Next Steps

- No authentication yet — `users` table exists in the schema but isn't wired
  up. Add Spring Security + JWT if you need per-user report ownership.
- Resume/JD text is stored as plain TEXT columns; consider truncation or
  archiving policy for storage at scale.
- The AI call is synchronous; for large resumes or slow API responses,
  consider making `/analyze` async with a polling or websocket status update.
