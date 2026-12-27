/**
 * WearCast Website AI Concierge — Hybrid Offline-First & Cloudflare Worker Adapter.
 *
 * - Default: 100% offline grounded deterministic RAG (zero network calls, zero API keys).
 * - Optional: Shared Cloudflare Worker gateway (projectId: "wearcast") with multi-turn
 *   conversation history, grounded knowledgeContext citations, client-side RateLimiter,
 *   optional Cloudflare Turnstile token hook, AbortController timeout, response sanitization,
 *   and automatic local fallback on offline / 429 / HTTP / network errors.
 */

import { sanitizeHref, sanitizeInput } from "./concierge-rag.mjs";

export function isAllowedWorkerEndpoint(url) {
  if (typeof url !== "string" || !url.trim()) return false;
  try {
    const parsed = new URL(url);
    if (parsed.protocol === "https:") return true;
    if (parsed.protocol === "http:" && (parsed.hostname === "localhost" || parsed.hostname === "127.0.0.1")) {
      return true;
    }
    return false;
  } catch {
    return false;
  }
}

export function readConciergeConfig(fileConfig = {}, globalObj = globalThis) {
  const base = fileConfig?.cloudflare || {};
  const override = globalObj?.WEARCAST_CONCIERGE_CONFIG;
  const merged = override && typeof override === "object" ? { ...base, ...override } : { ...base };
  const turnstileSiteKey =
    typeof merged.turnstileSiteKey === "string" && merged.turnstileSiteKey.trim()
      ? merged.turnstileSiteKey.trim()
      : (typeof merged.turnstile?.siteKey === "string" ? merged.turnstile.siteKey.trim() : "");
  const turnstileEnabled = Boolean(merged.turnstile?.enabled || turnstileSiteKey);

  return {
    enabled: Boolean(merged.enabled),
    projectId: "wearcast",
    apiSchemaVersion: typeof merged.apiSchemaVersion === "string" ? merged.apiSchemaVersion : "1.0.0",
    endpoint: isAllowedWorkerEndpoint(merged.endpoint) ? merged.endpoint.trim() : "",
    timeoutMs: Number.isFinite(merged.timeoutMs) && merged.timeoutMs >= 2000 && merged.timeoutMs <= 30000
      ? merged.timeoutMs
      : 12000,
    maxRequestsPerMinute: Number.isFinite(merged.maxRequestsPerMinute) && merged.maxRequestsPerMinute >= 1 && merged.maxRequestsPerMinute <= 60
      ? merged.maxRequestsPerMinute
      : 12,
    turnstile: {
      enabled: turnstileEnabled,
      siteKey: turnstileSiteKey
    }
  };
}

export class RateLimiter {
  constructor(maxPerMinute = 12, nowFn = () => Date.now()) {
    this.maxPerMinute = maxPerMinute;
    this.nowFn = nowFn;
    this.timestamps = [];
  }

  allow() {
    const now = this.nowFn();
    this.timestamps = this.timestamps.filter(ts => now - ts < 60000);
    if (this.timestamps.length >= this.maxPerMinute) return false;
    this.timestamps.push(now);
    return true;
  }

  remaining() {
    const now = this.nowFn();
    this.timestamps = this.timestamps.filter(ts => now - ts < 60000);
    return Math.max(0, this.maxPerMinute - this.timestamps.length);
  }
}

export function sanitizeHostedResponse(payload, localFallback) {
  if (!payload || typeof payload !== "object") return localFallback;
  const rawAnswer = typeof payload.answer === "string" ? payload.answer.trim() : "";
  if (!rawAnswer) return localFallback;

  const cleanAnswer = rawAnswer
    .replace(/<[^>]+>/g, "")
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, 1400);

  const rawDetails = typeof payload.details === "string"
    ? payload.details.replace(/<[^>]+>/g, "").trim().slice(0, 900)
    : localFallback.details || "";

  const links = Array.isArray(payload.links)
    ? payload.links
        .map(l => ({ label: String(l?.label || "").trim().slice(0, 48), href: sanitizeHref(l?.href) }))
        .filter(l => l.label && l.href)
        .slice(0, 3)
    : localFallback.links || [];

  const followUps = Array.isArray(payload.suggestedFollowUps)
    ? payload.suggestedFollowUps
        .map(s => String(s || "").replace(/<[^>]+>/g, "").trim().slice(0, 90))
        .filter(Boolean)
        .slice(0, 3)
    : localFallback.followUps || [];

  const confidence = ["high", "medium", "low"].includes(payload.confidence)
    ? payload.confidence
    : localFallback.confidence;

  return {
    answer: cleanAnswer,
    details: rawDetails,
    confidence,
    source: typeof payload.source === "string" && payload.source.trim()
      ? payload.source.replace(/<[^>]+>/g, "").trim().slice(0, 80)
      : localFallback.source,
    links,
    followUps,
    isRefusal: Boolean(payload.isRefusal),
    provider: "cloudflare-worker",
    transport: "cloudflare-worker"
  };
}

export function createConciergeAdapter({
  config,
  rag,
  globalObj = globalThis,
  rateLimiter = null,
  fetchImpl = typeof fetch === "function" ? fetch.bind(globalThis) : null,
  isOnline = () => (typeof navigator === "undefined" ? true : navigator.onLine !== false),
  getTurnstileToken = null
}) {
  const cf = readConciergeConfig(config, globalObj);
  const limiter = rateLimiter || new RateLimiter(cf.maxRequestsPerMinute);

  async function ask(question, { currentSection = "", lastResponse = null, history = [] } = {}) {
    const cleaned = sanitizeInput(question);
    const localResponse = rag.answer(cleaned, { currentSection, lastResponse });

    // Local refusals, safety boundaries, and website visitor-scope notices stay 100% local
    if (localResponse.isRefusal || localResponse.boundaryNotice) {
      return { ...localResponse, transport: "local-guardrail" };
    }

    const hostedActive = Boolean(cf.enabled) && Boolean(cf.endpoint) && typeof fetchImpl === "function";
    if (!hostedActive) {
      return { ...localResponse, transport: "offline-local" };
    }

    if (!isOnline()) {
      return {
        ...localResponse,
        fallbackNote: "You appear to be offline; showing verified local WearCast answer.",
        transport: "offline-fallback"
      };
    }

    if (!limiter.allow()) {
      return {
        ...localResponse,
        fallbackNote: "Browser rate limit reached for hosted AI; showing verified offline answer.",
        rateLimited: true,
        provider: "local-fallback-rate-limit",
        transport: "rate-limited-fallback"
      };
    }

    const topHits = rag.search(cleaned, { currentSection, limit: 4 });
    const knowledgeContext = topHits.map(h => ({
      id: h.entry.id,
      title: h.entry.title,
      status: h.entry.status || "released",
      summary: h.entry.summary,
      steps: (h.entry.steps || []).slice(0, 5),
      source: h.entry.source
    }));

    const safeHistory = Array.isArray(history)
      ? history
          .slice(-6)
          .filter(t => (t?.role === "user" || t?.role === "assistant") && typeof t?.text === "string")
          .map(t => ({ role: t.role, content: sanitizeInput(t.text).slice(0, 360) }))
      : [];

    let turnstileToken = "";
    if (cf.turnstile.enabled && typeof getTurnstileToken === "function") {
      try {
        turnstileToken = String((await getTurnstileToken(cf.turnstile.siteKey)) || "").trim();
      } catch {
        turnstileToken = "";
      }
    }

    const requestBody = {
      apiSchemaVersion: cf.apiSchemaVersion,
      projectId: cf.projectId,
      query: cleaned,
      language: "en",
      currentSection: String(currentSection || "").slice(0, 40),
      history: safeHistory,
      knowledgeContext,
      ...(turnstileToken ? { cf_turnstile_token: turnstileToken } : {})
    };

    const controller = typeof AbortController === "function" ? new AbortController() : null;
    const timer = controller ? setTimeout(() => controller.abort(), cf.timeoutMs) : null;

    try {
      const res = await fetchImpl(cf.endpoint, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Accept": "application/json"
        },
        body: JSON.stringify(requestBody),
        signal: controller?.signal
      });

      if (res.status === 429) {
        return {
          ...localResponse,
          fallbackNote: "Hosted assistant is temporarily rate-limited; showing verified offline answer.",
          rateLimited: true,
          provider: "local-fallback-rate-limit",
          transport: "rate-limited-fallback"
        };
      }
      if (!res.ok) {
        return {
          ...localResponse,
          fallbackNote: "Hosted assistant unavailable; showing verified offline answer.",
          provider: "local-fallback-http-error",
          transport: "http-error-fallback"
        };
      }
      const data = await res.json();
      return sanitizeHostedResponse(data, { ...localResponse, transport: "offline-local" });
    } catch {
      return {
        ...localResponse,
        fallbackNote: "Offline fallback active; showing verified local WearCast answer.",
        provider: "local-fallback-network",
        transport: "network-error-fallback"
      };
    } finally {
      if (timer) clearTimeout(timer);
    }
  }

  return {
    ask,
    config: cf,
    isHostedEnabled: () => Boolean(cf.enabled) && Boolean(cf.endpoint)
  };
}
