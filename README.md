# AI-Powered Resume Analyzer

Full-stack app that compares a resume against a job description and returns an
ATS match score, matching/missing skills, an experience summary, improvement
suggestions, and rewritten bullet points.

## Stack

- **Backend:** Java 21, Spring Boot 3.3, Spring Data JPA, PostgreSQL
- **File parsing:** Apache PDFBox (PDF), Apache POI (DOCX)
- **AI:** OpenAI Chat Completions API (`gpt-4o-mini` by default, swappable)
- **Frontend:** React 18 (Vite), React Router, Tailwind CSS, Axios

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
