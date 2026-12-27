# WearCast Website AI Concierge — Cloudflare Worker Integration Proposal

**Current Hosted AI Status:** `READY FOR CONNECTION (BLOCKED BY WORKER DEPLOYMENT/CONFIGURATION)`  
**Active Website Behavior Today:** Offline-first grounded deterministic RAG (`transport: "offline-local"`) — 100% functional without any backend, API key, or network call.

---

## 1. Audit of Existing Ecosystem Cloudflare Infrastructure (Read-Only)

Read-only inspection of `roshanravan/jewelry/backend/worker.js` and `roshanravan/occulta1337/assets/concierge-adapter.mjs` confirmed:

1. **Rayan Gems Jewelry Worker (`roshanravan/jewelry/backend/worker.js`, v2.2):**
   - Hard-imports Jewelry-specific files (`persona_and_rules.md`, `client_guidance.md`, `lab_ocr_rules.md`, `gemology_context.json`) directly into `POST /api/chat`.
   - Does **not** currently multiplex independent `projectId` namespaces (`wearcast`, `mineralatlas`, `mineralatlas-web`).
   - **Action taken:** We did **not** point WearCast at the Jewelry Worker endpoint (which would return jewelry-specialist responses or risk disrupting Rayan Gems).
2. **OCCULTA1337 Adapter Pattern (`roshanravan/occulta1337/assets/concierge-adapter.mjs`):**
   - Uses runtime-configurable `endpoint`, public `turnstileSiteKey`, client-side `RateLimiter`, `AbortController` timeout, `isOnline()` detection, `cf_turnstile_token` forwarding, and automatic local deterministic fallback on offline/429/error states.
   - WearCast's `site/concierge/concierge-adapter.mjs` adopts this exact hardened pattern while adding `projectId: "wearcast"`, multi-turn `history`, and grounded `knowledgeContext` citations.

---

## 2. Proposed Multi-Project Cloudflare Worker Gateway (Separate Deployment — Not Yet Deployed)

Deploy a standalone shared Cloudflare Worker (e.g. `roshanravan-site-concierge`) that keeps Rayan Gems (`jewelry`) and `occulta1337` completely untouched while serving independent project namespaces:

### Allowed `projectId` Registry (Server-Side Controlled)
- `"wearcast"` → imports `site/concierge/persona-and-rules.md` + `site/concierge/assistant-config.json`
- `"mineralatlas"` → imports MineralAtlas public website persona & rules
- `"mineralatlas-web"` → imports MineralAtlas Scientific Assistant persona & rules

### Request Contract (`POST /api/chat`)
```json
{
  "apiSchemaVersion": "1.0.0",
  "projectId": "wearcast",
  "query": "How does WearCast handle ozone vs wildfire smoke?",
  "language": "en",
  "currentSection": "environment",
  "history": [
    { "role": "user", "content": "What is WearCast?" },
    { "role": "assistant", "content": "WearCast is a free, open-source Android app..." }
  ],
  "knowledgeContext": [
    {
      "id": "wc.protective-gear",
      "title": "Protective Equipment & N95 Safety Rules",
      "summary": "...",
      "source": "WearCast Website · Protective Equipment"
    }
  ],
  "cf_turnstile_token": "<optional public Turnstile token>"
}
```

### Response Contract (`200 OK`)
```json
{
  "answer": "Grounded conversational reply...",
  "details": "Optional expandable technical note...",
  "confidence": "high",
  "source": "WearCast AI · Grounded Guide",
  "links": [{ "label": "Protective Equipment", "href": "#protective-equipment" }],
  "suggestedFollowUps": ["How do US EPA AQI and European AQI differ?"]
}
```

### Mandatory Server-Side Security Controls
1. **Strict CORS Origin Allowlist:** `https://roshanravan.omg.lol` (plus optional `http://127.0.0.1` / `http://localhost` for local testing).
2. **Server-Side Persona & Project Isolation:** Reject any unknown `projectId` with HTTP `400`; load system prompts exclusively from server-side bundled files (never accept client-supplied system prompts).
3. **Secrets Only in Cloudflare Worker Secrets:** `GEMINI_API_KEY` and/or `OPENAI_API_KEY`, `TURNSTILE_SECRET_KEY`. **Zero** API keys in browser JS/JSON.
4. **Abuse Prevention:** Optional Cloudflare Turnstile verification (`cf_turnstile_token`), per-IP sliding-window rate limiting (`429 Too Many Requests`), max query length (600 chars), max history turns (6), and provider timeout (10 s).
5. **Zero Data Retention:** Do not store visitor chat messages in KV, R2, or logs.

---

## 3. Activating Hosted AI on WearCast Website Once Worker Is Deployed

Either update `site/concierge/assistant-config.json`:
```json
"cloudflare": {
  "enabled": true,
  "projectId": "wearcast",
  "apiSchemaVersion": "1.0.0",
  "endpoint": "https://<your-worker>.workers.dev/api/chat",
  "timeoutMs": 12000,
  "maxRequestsPerMinute": 12,
  "turnstile": {
    "enabled": true,
    "siteKey": "<public-turnstile-site-key>"
  }
}
```
Or inject `window.WEARCAST_CONCIERGE_CONFIG = { enabled: true, endpoint: "...", turnstileSiteKey: "..." }` before loading `concierge-widget.mjs`. If the Worker is unreachable, slow, or rate-limited (`429`), the widget automatically falls back to verified local offline answers.
