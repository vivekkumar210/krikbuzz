# Krikbuzz Live

A real-time cricket match centre. An always-live demo match (`demo`) bowls a ball every 2 seconds, and every ball is pushed to all fans over WebSockets.

**Live:** YOUR_RAILWAY_LINK

## Test logins

| Role | Email | Password |
|---|---|---|
| Admin | YOUR_ADMIN_EMAIL | YOUR_ADMIN_PASSWORD |
| Fan | Sign up on the site | any password of 6+ characters |

## What works

| Requirement | Status |
|---|---|
| M1 Auth and roles (fan, admin, checked on the server) | Done |
| M2 Live feed, scoreboard and scorecard, legal balls only | Done |
| M3 WebSocket fan-out and catch-up with `since` | Done |
| M4 Predictions, locking, scoring and leaderboard | Done |
| M5 Chat with 5 messages per 10 seconds and AI moderation (422) | Done |
| M6 AI commentary and Ask the match | Done |
| M7 Mobile UI with loading, empty and error states, keyboard and screen-reader basics | Done |
| G1 Redis with 2 instances | Not done |
| G2 Innings summary | Not done |
| Bonus features | Not done |

## API

`GET /api/health`, `POST /api/auth/signup`, `POST /api/auth/login`, `GET /api/matches`, `GET /api/matches/:id/balls?since=`, `WS /ws?matchId=&since=`, `POST /api/matches/:id/predictions`, `GET /api/matches/:id/leaderboard`, `POST /api/matches/:id/chat`, `POST /api/matches/:id/ask`, `POST /api/matches/:id/simulate` (admin only).

## Run locally

1. Install Java 21, Node 24 and PostgreSQL. Create a database named `krikbuzz`.
2. Set the environment variables below.
3. Build the web client: `cd frontend && npm install && npm run build`, then copy `frontend/dist` into `src/main/resources/static`.
4. Run `./mvnw spring-boot:run` and open http://localhost:8080.

For development with live reload, run the Spring app and `npm run dev` in `frontend`, then open http://localhost:5173.

## Environment variables (.env.example)

```
DB_URL=jdbc:postgresql://localhost:5432/krikbuzz
DB_USER=postgres
DB_PASSWORD=
JWT_SECRET=a-long-random-text-of-32-or-more-characters
ADMIN_EMAIL=admin@krikbuzz.test
ADMIN_PASSWORD=
LLM_API_KEY=
PORT=8080
```

## Assumptions

- `over` starts at 1, and a prediction is allowed for any over that has not started.
- "3 points for the next one" means a neighbouring bucket.
- Reading (GET) is public. Writing needs a login.
- `/simulate` bowls one ball now.
- Free AI quotas are small, so commentary is written in batches and cached. Every ball has an instant basic line, and the AI line replaces it a few seconds later.

## AI usage log

- **At runtime:** Gemini (`gemini-3.5-flash-lite`) writes commentary, moderates chat (after a word list) and words answers for Ask the match. Numbers in answers are checked against the stored data, and anything that cannot be answered gets a refusal. The top scorer question is answered directly from SQL.
- **While building:** I used Claude to help plan the architecture and review code. EDIT THIS LINE TO BE TRUE.

## What I would do next

Redis pub/sub for 2 instances, an AI innings summary, a PWA for the offline scorecard, and push notifications for wickets.
