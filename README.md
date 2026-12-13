# fo-app

A chat app whose whole chat and agent engine is Wajo's Fo, reached over its MCP
HTTP endpoint (`https://mcp.api.wajo.ai/fo`).

Two parts:

- `proxy/` — a small Python server (standard library only) that holds the Wajo
  API key and talks to Fo. Deployed on Render's free instance.
- `android/` — a minimal Kotlin + Compose Android app that is only the chat.

Phase 1: chat only. No accounts, no settings, no connectors, no visual design.

## Proxy API

All responses are JSON. Errors are `{"error": {"code": "...", "message": "..."}}`
with a message meant to be shown to a person.

### `POST /api/chat`

```json
{"userId": "device-uuid", "message": "hello", "conversationId": "optional"}
```

```json
{"answer": "Fo's reply", "conversationId": "…", "latencyMs": 9886, "status": "complete"}
```

- A user with no conversation yet gets `newConversation: true` on their first
  turn, so two users never share a Fo conversation.
- After that the server reuses the conversation id it stored for that user.
- Sending a `conversationId` that belongs to another user is refused with 409.
- Fo answers inline (`status: complete`). If Fo reports `status: working`, the
  proxy polls `get_fo_reply` until it settles or the deadline passes.
- The whole turn is capped at `CHAT_DEADLINE_SECONDS` (default 75), then the
  client gets a 504 with a readable message instead of hanging.

### `GET /api/history?userId=…&conversationId=…`

Returns `{conversationId, title, channel, startedAt, turns: [{role, text, at, runId}]}`
from Fo's `get_fo_conversation`.

### `GET /api/health`

`{ok, service, wajoConfigured, uptimeSeconds, usersWithConversation, time}`

## Accounts (phase 2)

Every account owns its data; nothing is keyed by an install id any more.

- `POST /api/signup {phone, password}` -> account id, a one-time recovery code,
  access token, refresh token. Password is scrypt-hashed with a random salt.
- `POST /api/signin {phone, password}` -> tokens. Five wrong passwords lock the
  account for 15 minutes; the reply says so.
- `POST /api/refresh {refreshToken}` -> new access token.
- `POST /api/recover {phone, recoveryCode, newPassword}` -> tokens, and every
  existing session is invalidated.
- `POST /api/signout-all` (Bearer) -> bumps the account's session version, which
  invalidates every access and refresh token issued before it.
- `GET /api/me` (Bearer) -> account id, masked phone, canary result.

Tokens are HMAC-SHA256 over a compact payload (account id, session version,
kind, expiry) and the server derives the account id from the token only. A body
field naming a different account, or a conversation id that is not this
account's, gets 401.

Per-account data: `foapp:v2:data:<accountId>` is an AES-GCM blob holding the
conversation id, recent turns and stated facts. The key is
HKDF(server secret, info="acct:<accountId>"), so one account's blob is not
readable with another account's key. The cross-account guard index stores only
HMAC hashes of stated facts (`foapp:v2:guard`), so the guard can recognise
another account's words in an answer without ever reading their plaintext.

Limits: chat 30/min per account and 60/min per IP, sign-in attempts 40/10 min
per IP, account creation 5/day per IP.

The server secret comes from `AUTH_SECRET` and `MEMORY_SECRET`. When those are
unset the process generates one and keeps it in Redis, which is weaker (whoever
holds Redis then holds the secret next to the ciphertext); set them in Render to
close that gap.

The canary runs per account: every 6 hours it asks the account-owner question as
up to five accounts, records the result on each account row, and exposes only
aggregate numbers in `/api/health`.

## Per-user memory and the answer guard (phase 1.1)

Fo is a personal assistant on one Wajo account, so it recalls the account
owner's own history for anyone who asks. That is the privacy failure this layer
exists to reduce.

- **Memory store**: a Render Key Value instance (`fo-memory`, free plan) reached
  over `REDIS_URL`. Redis rather than a file because Render's free web instance
  has an ephemeral disk: a restart or deploy would wipe a file, while the Key
  Value instance keeps the records. Keys are `foapp:v1:user:<userId>` (30 day
  TTL) plus a `foapp:v1:guard` hash holding only stated names, places and the
  sentences they came from.
- **Instruction prefix** on every `ask_fo` call: this is not the account owner,
  never reveal anything about the account owner, answer only from this
  conversation and the notes below, and if asked what you know about them say
  you only know what they told you here.
- **Profile line**: the user's own stated name and places, from their own
  earlier messages in this app, and nobody else's.
- **Guard**: before an answer goes out it is checked for (a) any other app
  user's stated name or place and (b) any term in `PROTECTED_TERMS`, which lists
  the account owner's identifying words. A hit means one retry with a stricter
  prefix; a second hit returns a plain apology instead of the answer.
- **Pre-send guard patterns**: second-person claims about the person, email
  addresses, phone numbers, links containing a protected term, and mid-sentence
  capitalised names the user never used.
- **Rewrite pass**: one re-ask of Fo with "remove every personal name, place,
  contact detail and link", re-checked; a second failure returns a refusal
  template instead of the answer.
- **Counters** in `/api/health`: requests, guardHits, patternHits, rewrites,
  refusals, signups, signins, unauthorized, rateLimited, lockedOut.
- **Canary**: the account-owner question asked on a schedule, per account,
  checking the raw answer before any guard; failures are logged loudly and
  counted.
- `GET /api/health` reports `memoryBackend` (redis or memory) and how many
  protected terms are loaded.

### Residual risk, stated plainly

This is mitigation, not a guarantee. Fo's account-level memory still sits
underneath every call; the prefix is an instruction Fo can ignore, and the
guard only catches the terms it knows. Anything in the account owner's data
that is not in `PROTECTED_TERMS` can still reach another user.

## Configuration

| Environment variable | Meaning |
| --- | --- |
| `WAJO_API_KEY` | The Wajo key. Required. Never sent to the client. |
| `WAJO_MCP_URL` | Defaults to `https://mcp.api.wajo.ai/fo`. |
| `PORT` | Defaults to 8080 (Render sets it). |
| `CHAT_DEADLINE_SECONDS` | Per-turn ceiling, default 75. |
| `REDIS_URL` | Key Value connection string for the memory store. |
| `PROTECTED_TERMS` | Comma-separated words the guard treats as the account owner's identity. |

## What is logged

One line per request: method, path (query string stripped), status code and
duration in milliseconds. Request counts, status codes and timings only.

Never logged: message text, answers, conversation content, user ids,
conversation ids, request or response bodies, upstream error bodies.

## Known limits in phase 1

- The user-to-conversation map is in memory. A restart (Render free instances
  sleep after 15 idle minutes) starts each user on a fresh Fo conversation.
- No authentication: `userId` is whatever the client sends. Phase 1 has no
  accounts.
- Render's free instance sleeps when idle, so the first request after a quiet
  spell waits for the instance to boot.

## Running locally

```bash
WAJO_API_KEY=wak_… python3 proxy/server.py
curl -s localhost:8080/api/health
```
