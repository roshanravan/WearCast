/**
 * WearCast Website AI Concierge — Hybrid Intent-First & Shared Cloudflare Workers AI Adapter.
 *
 * Tier 1 (Online): Shared Cloudflare Workers AI (`POST /api/assistant/chat`) running
 *   `@cf/meta/llama-3.3-70b-instruct-fp8-fast` (`projectId: "wearcast"`), grounded in the
 *   compact WearCast Site & Feature Manifest JSON (`toolCatalog`) + top retrieved doc snippets.
 *   Returns calibrated badge `AI PRODUCT GUIDE` (or `CLARIFY` when asking a clarifying question).
 *
 * Tier 2 (Offline / Automatic Fallback): Upgraded Intent-First Offline Router (`concierge-rag.mjs`)
 *   returning calibrated badges `OFFLINE DOC MATCH`, `SITE GUIDE`, `CLARIFY`, or `POLICY GUARD`.
 */

import { badgeForMode, sanitizeHref, sanitizeInput } from "./concierge-rag.mjs";
import {
  WEARCAST_MANIFEST_BY_ID,
  WEARCAST_MANIFEST_BY_ROUTE,
  WEARCAST_SITE_MANIFEST
} from "./site-manifest.mjs";

export const SHARED_CLOUDFLARE_ENDPOINT =
  "https://mineralatlas-assistant-worker.roshanravan.workers.dev/api/assistant/chat";

export const CLOUDFLARE_WEARCAST_CONTRACT = Object.freeze({
  apiSchemaVersion: "2.1",
  projectId: "wearcast",
  model: "@cf/meta/llama-3.3-70b-instruct-fp8-fast",
  endpoint: SHARED_CLOUDFLARE_ENDPOINT,
  timeoutMs: 12000,
  maxRequestsPerMinute: 12
});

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
  const rawEndpoint = typeof merged.endpoint === "string" ? merged.endpoint.trim() : "";

  return {
    enabled: Boolean(merged.enabled),
    projectId: "wearcast",
    apiSchemaVersion: typeof merged.apiSchemaVersion === "string" ? merged.apiSchemaVersion : "2.1",
    model: typeof merged.model === "string" ? merged.model : CLOUDFLARE_WEARCAST_CONTRACT.model,
    endpoint: isAllowedWorkerEndpoint(rawEndpoint) ? rawEndpoint : "",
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

function stripHtml(text) {
  return String(text || "")
    .replace(/<[^>]+>/g, "")
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function normalizeRecommendedActions(payload, localFallback) {
  const rawList = Array.isArray(payload.recommendedActions)
    ? payload.recommendedActions
    : (Array.isArray(payload.recommendedTools) ? payload.recommendedTools : null);

  const actions = [];
  const links = [];
  const seen = new Set();

  if (rawList) {
    for (const item of rawList) {
      if (!item || typeof item !== "object") continue;
      const byId = item.id ? WEARCAST_MANIFEST_BY_ID.get(String(item.id)) : null;
      const rawTarget = String(item.target || item.route || item.href || byId?.route || "").trim();
      const byRoute = WEARCAST_MANIFEST_BY_ROUTE.get(rawTarget);
      const safeTarget = sanitizeHref(byId?.route || byRoute?.route || rawTarget);
      if (!safeTarget || seen.has(safeTarget)) continue;
      seen.add(safeTarget);

      const baseLabel = stripHtml(item.label || byId?.shortName || byRoute?.shortName || "").slice(0, 48);
      if (!baseLabel) continue;
      const label = baseLabel.endsWith("→") ? baseLabel : `${baseLabel} →`;
      const reason = stripHtml(item.reason || byId?.purpose || byRoute?.purpose || "").slice(0, 140);

      actions.push({
        id: byId?.id || byRoute?.id || safeTarget.replace(/^#/, ""),
        label,
        target: safeTarget,
        route: safeTarget,
        reason
      });
      links.push({ label: baseLabel.replace(/\s*→$/, ""), href: safeTarget });
      if (actions.length >= 3) break;
    }
  }

  // Also support legacy `links` array if no recommendedActions/recommendedTools were returned
  if (!actions.length && Array.isArray(payload.links)) {
    for (const l of payload.links) {
      const href = sanitizeHref(l?.href || l?.target);
      const baseLabel = stripHtml(l?.label).slice(0, 48);
      if (!href || !baseLabel || seen.has(href)) continue;
      seen.add(href);
      links.push({ label: baseLabel, href });
      actions.push({
        id: href.replace(/^#/, ""),
        label: baseLabel.endsWith("→") ? baseLabel : `${baseLabel} →`,
        target: href,
        route: href,
        reason: ""
      });
      if (actions.length >= 3) break;
    }
  }

  if (!actions.length) {
    return {
      recommendedActions: localFallback.recommendedActions || [],
      links: localFallback.links || []
    };
  }

  // For live-weather website-scope notices, ensure Try Verified Demos and Download APK are always present
  if (localFallback?.boundaryNotice && actions.length < 3) {
    for (const fallbackAct of localFallback.recommendedActions || []) {
      if (actions.length >= 3) break;
      if (!seen.has(fallbackAct.target)) {
        seen.add(fallbackAct.target);
        actions.push(fallbackAct);
        links.push({ label: fallbackAct.label.replace(/\s*→$/, ""), href: fallbackAct.target });
      }
    }
  }
  return { recommendedActions: actions, links };
}

export function sanitizeHostedResponse(payload, localFallback) {
  if (!payload || typeof payload !== "object") return localFallback;
  const rawReply = typeof payload.reply === "string"
    ? payload.reply.trim()
    : (typeof payload.answer === "string" ? payload.answer.trim() : "");
  if (!rawReply) return localFallback;

  const cleanReply = stripHtml(rawReply).slice(0, 1500);
  if (!cleanReply) return localFallback;

  const rawDetails = typeof payload.details === "string"
    ? stripHtml(payload.details).slice(0, 900)
    : (localFallback.details || "");

  const { recommendedActions, links } = normalizeRecommendedActions(payload, localFallback);

  const rawFollowUps = Array.isArray(payload.followUpQuestions)
    ? payload.followUpQuestions
    : (Array.isArray(payload.suggestedFollowUps) ? payload.suggestedFollowUps : null);

  const followUpQuestions = rawFollowUps
    ? rawFollowUps.map(s => stripHtml(s).slice(0, 110)).filter(Boolean).slice(0, 3)
    : (localFallback.followUpQuestions || localFallback.followUps || []);

  const mode = payload.mode === "clarify" ? "clarify" : "ai_guided";
  const badge = badgeForMode(mode);
  const confidence = ["high", "medium", "low"].includes(payload.confidence)
    ? payload.confidence
    : (mode === "clarify" ? "medium" : "high");

  return {
    reply: cleanReply,
    answer: cleanReply,
    details: rawDetails,
    steps: localFallback.steps || [],
    mode,
    badge,
    confidence,
    source: typeof payload.source === "string" && payload.source.trim()
      ? stripHtml(payload.source).slice(0, 80)
      : "WearCast AI · Cloudflare Workers AI",
    links,
    recommendedActions,
    followUps: followUpQuestions,
    followUpQuestions,
    isRefusal: Boolean(payload.isRefusal),
    model: typeof payload.model === "string" ? stripHtml(payload.model).slice(0, 80) : CLOUDFLARE_WEARCAST_CONTRACT.model,
    provider: "cloudflare-workers-ai",
    transport: "cloudflare-worker"
  };
}

export function buildWorkerRequestPayload({
  question,
  currentSection = "",
  history = [],
  rag,
  localResponse,
  cf,
  turnstileToken = ""
}) {
  const cleaned = sanitizeInput(question);
  const topHits = rag.search(cleaned, { currentSection, limit: 4 });
  const docSnippets = topHits.map(h => ({
    id: h.entry.id,
    title: h.entry.title,
    source: h.entry.source,
    summary: String(h.entry.summary || "").slice(0, 320),
    excerpt: String(h.entry.details || (h.entry.steps || []).join(" ") || "").slice(0, 380)
  }));

  // For personal live-weather or domain-intent queries, prepend the verified local scope/intent summary
  // so the hosted LLM never pretends to access live weather/GPS and uses the right manifest actions.
  if (localResponse?.boundaryNotice || localResponse?.provider === "local-intent-router") {
    docSnippets.unshift({
      id: `intent.${localResponse.mode || "guide"}`,
      title: localResponse.boundaryNotice
        ? "IMPORTANT Website Scope: No Live Location or Forecast on Web"
        : "WearCast Verified Product Guidance",
      source: localResponse.source || "WearCast Website",
      summary: String(localResponse.reply || localResponse.answer || "").slice(0, 320),
      excerpt: localResponse.boundaryNotice
        ? "State clearly that this website assistant cannot see the visitor's live location or weather forecast; summarize how WearCast's local Android clothing/environmental engine works and direct them to Try Verified Demos (#demos), Explore Intelligence (#intelligence), and Download APK (#install)."
        : String(localResponse.details || "").slice(0, 320)
    });
  }

  const safeHistory = Array.isArray(history)
    ? history
        .slice(-6)
        .filter(t => (t?.role === "user" || t?.role === "assistant") && typeof t?.text === "string")
        .map(t => ({ role: t.role, content: sanitizeInput(t.text).slice(0, 360) }))
    : [];

  return {
    apiSchemaVersion: cf.apiSchemaVersion,
    projectId: cf.projectId,
    message: cleaned,
    question: cleaned,
    query: cleaned,
    language: "en",
    currentSection: String(currentSection || "").slice(0, 48),
    publicContext: {
      sectionId: String(currentSection || "home").slice(0, 48),
      websiteVersion: "v1.7.1",
      noLiveLocationOnWeb: true
    },
    history: safeHistory,
    toolCatalog: WEARCAST_SITE_MANIFEST,
    docSnippets: docSnippets.slice(0, 4),
    groundedContext: {
      mode: localResponse?.mode || "offline_match",
      confidence: localResponse?.confidence || "medium",
      source: localResponse?.source || "WearCast Website",
      summary: String(localResponse?.reply || localResponse?.answer || "").slice(0, 600),
      recommendedActions: (localResponse?.recommendedActions || []).slice(0, 3)
    },
    ...(turnstileToken ? { cf_turnstile_token: turnstileToken, turnstileToken } : {})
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

    // Hard security, medical, and cross-project guardrails always stay 100% local
    if (localResponse.isRefusal) {
      return { ...localResponse, transport: "local-guardrail" };
    }

    const hostedActive = Boolean(cf.enabled) && Boolean(cf.endpoint) && typeof fetchImpl === "function";
    if (!hostedActive) {
      return { ...localResponse, transport: "offline-local" };
    }

    if (!isOnline()) {
      return {
        ...localResponse,
        fallbackNote: "Offline mode active — showing local WearCast product guidance.",
        transport: "offline-fallback"
      };
    }

    if (!limiter.allow()) {
      return {
        ...localResponse,
        fallbackNote: "Browser rate limit reached — showing local WearCast product guidance.",
        rateLimited: true,
        provider: "local-fallback-rate-limit",
        transport: "rate-limited-fallback"
      };
    }

    let turnstileToken = "";
    if (cf.turnstile.enabled && typeof getTurnstileToken === "function") {
      try {
        turnstileToken = String((await getTurnstileToken(cf.turnstile.siteKey)) || "").trim();
      } catch {
        turnstileToken = "";
      }
    }

    const requestBody = buildWorkerRequestPayload({
      question: cleaned,
      currentSection,
      history,
      rag,
      localResponse,
      cf,
      turnstileToken
    });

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
          fallbackNote: "Online AI guide is temporarily busy — showing offline WearCast guidance.",
          rateLimited: true,
          provider: "local-fallback-rate-limit",
          transport: "rate-limited-fallback"
        };
      }
      if (!res.ok) {
        return {
          ...localResponse,
          fallbackNote: "Online AI guide unavailable — showing offline WearCast guidance.",
          provider: "local-fallback-http-error",
          transport: "http-error-fallback"
        };
      }
      const data = await res.json();
      return sanitizeHostedResponse(data, { ...localResponse, transport: "offline-fallback" });
    } catch {
      return {
        ...localResponse,
        fallbackNote: "Offline fallback active — showing local WearCast product guidance.",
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
