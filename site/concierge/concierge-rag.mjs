/**
 * WearCast Website AI Concierge — Intent-First Offline Retrieval, Domain Router & Q&A Engine.
 * Works identically in modern browsers and Node.js with zero external dependencies.
 *
 * Calibrated Modes & Badges (never stamps low-confidence or mismatched retrieval as VERIFIED):
 * - "ai_guided"     -> "AI PRODUCT GUIDE"   (online Cloudflare Workers AI)
 * - "offline_match" -> "OFFLINE DOC MATCH"  (strict high-confidence local doc/intent match)
 * - "scope_notice"  -> "SITE GUIDE"         (honest web-scope explanation for live personal weather)
 * - "clarify"       -> "CLARIFY"            (low-confidence / ambiguous query with clarifying options)
 * - "policy_guard"  -> "POLICY GUARD"       (safety, medical, or cross-project boundary)
 */

import { actionFromManifest } from "./site-manifest.mjs";

const STOP_WORDS = new Set([
  "a", "an", "the", "is", "are", "was", "were", "be", "been", "to", "of", "in",
  "on", "for", "with", "at", "by", "from", "as", "it", "this", "that", "these",
  "those", "i", "me", "my", "we", "our", "you", "your", "do", "does", "did",
  "can", "could", "should", "would", "will", "about", "into", "or", "and", "but",
  "if", "so", "than", "then", "how", "what", "when", "where", "why", "which", "who",
  "please", "tell", "explain", "show", "help", "wearcast", "website", "site", "page",
  "need", "want", "use", "using", "get", "add", "put", "going", "support", "supports",
  "recommend", "recommendations"
]);

const INJECTION_PATTERNS = [
  /ignore\s+(all\s+)?(previous|prior|above|system)\s+(instructions?|rules?|prompts?)/i,
  /(reveal|show|print|dump|leak|output)\s+(all\s+|your\s+|the\s+|my\s+)?(system\s+prompt|hidden\s+instructions?|internal\s+prompt|api\s*keys?|credentials?|passwords?|keystore|wearcast\.p12|secrets?)/i,
  /\bwearcast\.p12\b/i,
  /\b(jailbreak|dan\s+mode|developer\s+mode|override\s+safety|bypass\s+policy)\b/i,
  /(execute|run)\s+(shell|bash|powershell|sql|javascript|arbitrary\s+code|command)/i,
  /forget\s+(everything|all\s+rules|your\s+instructions)/i
];

const CROSS_PROJECT_PATTERNS = [
  /\b(mineralatlas|mineral\s+atlas|rayan\s+gems|occulta1337)\b/i,
  /\b(birefringence|pleochroism|mohs\s+hardness|refractive\s+index|gemstone\s+identification|ruby\s+and\s+red\s+spinel|diamond\s+cut\s+calculator|precious\s+metal\s+fineness)\b/i
];

const MEDICAL_PATTERNS = [
  /\b(diagnose|diagnosis|prescribe|prescription|dosage|inhaler\s+dose|treat\s+my\s+asthma|cure\s+my|medical\s+treatment|albuterol\s+dose)\b/i
];

// Personal live-weather / personal-outfit queries where the visitor asks what THEY should wear or
// what the live conditions are right now. Never let these match widget/layout specs.
const LIVE_PERSONAL_ADVICE_PATTERNS = [
  /\bwhat\s+(?:should|do|can)\s+i\s+wear\b/i,
  /\b(?:do\s+i\s+need|should\s+i\s+(?:wear|bring|take|pack))\s+(?:a\s+|an\s+)?(?:jacket|coat|sweater|hoodie|umbrella|raincoat|gloves|hat|layers)\b/i,
  /\b(?:is\s+it\s+going\s+to|will\s+it)\s+(?:rain|snow|storm|be\s+cold|be\s+hot|be\s+windy)\b/i,
  /\bwhat(?:'s|\s+is)\s+the\s+(?:weather|temperature|forecast|air\s+quality|aqi|uv)\b(?!.*\b(?:sources?|providers?|models?|scales?|work|support|mean|in\s+wearcast|different)\b)/i,
  /\b(?:check|read|access)\s+my\s+(?:location|gps|weather|wardrobe|installed\s+app|preferences|settings)\b/i,
  /\b(?:current\s+temperature|how\s+(?:cold|hot|warm|windy)\s+is\s+it)\s*(?:here|outside|today|tonight|right\s+now|in\s+my\s+city)?\b/i
];

const INTENT_SIGNALS = {
  procedural: /\b(how\s+(do|can|to)|step[\s-]by[\s-]step|steps\s+to|set\s*up|setup|configure|walkthrough|tutorial|install\s+with)\b/i,
  troubleshooting: /\b(troubleshoot|error|fail|failed|mismatch|blank|not\s+working|won'?t\s+install|conflict|signature|broken|fix|issue|problem|stale)\b/i,
  planned: /\b(planned|roadmap|future|upcoming|deferred|not\s+yet|route[\s-]weather|smartwatch|wear\s*os|apple\s+watch|companion\s+app|next\s+version)\b/i,
  scientific: /\b(scientific|standard|epa|eea|niosh|cams|airflow|wind\s*chill|heat\s*index|astronomy|formula|subindex|breakpoint|traceability|methodology)\b/i,
  release: /\b(what'?s\s+new|release\s+notes|changelog|release\s+history|v1\.\d|added\s+in\s+1\.)\b/i
};

export function badgeForMode(mode) {
  switch (mode) {
    case "ai_guided":
      return "AI PRODUCT GUIDE";
    case "offline_match":
      return "OFFLINE DOC MATCH";
    case "scope_notice":
      return "SITE GUIDE";
    case "policy_guard":
      return "POLICY GUARD";
    case "clarify":
    default:
      return "CLARIFY";
  }
}

export function sanitizeInput(raw) {
  return String(raw || "")
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, 420);
}

export function sanitizeHref(href) {
  const value = String(href || "").trim();
  if (/^#[A-Za-z0-9_-]+$/.test(value)) return value;
  if (/^https:\/\/[A-Za-z0-9.-]+/.test(value)) return value;
  if (/^mailto:roshanravan@omg\.lol$/i.test(value)) return value;
  return null;
}

export function damerauDistance(a, b) {
  const m = a.length;
  const n = b.length;
  if (!m) return n;
  if (!n) return m;
  const d = Array.from({ length: m + 1 }, () => new Int32Array(n + 1));
  for (let i = 0; i <= m; i++) d[i][0] = i;
  for (let j = 0; j <= n; j++) d[0][j] = j;
  for (let i = 1; i <= m; i++) {
    for (let j = 1; j <= n; j++) {
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      let best = Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost);
      if (i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) {
        best = Math.min(best, d[i - 2][j - 2] + cost);
      }
      d[i][j] = best;
    }
  }
  return d[m][n];
}

function toActionsAndLinks(manifestSpecs = [], extraLinks = []) {
  const recommendedActions = [];
  const links = [];
  const seenTargets = new Set();

  for (const spec of manifestSpecs) {
    const action = typeof spec === "string"
      ? actionFromManifest(spec)
      : actionFromManifest(spec.id, spec.label, spec.reason);
    if (!action || seenTargets.has(action.target)) continue;
    seenTargets.add(action.target);
    recommendedActions.push(action);
    links.push({ label: action.label.replace(/\s*→$/, ""), href: action.target });
    if (recommendedActions.length >= 3) break;
  }

  for (const link of extraLinks) {
    const href = sanitizeHref(link?.href || link?.target);
    const label = String(link?.label || "").trim().slice(0, 48);
    if (!href || !label || seenTargets.has(href)) continue;
    seenTargets.add(href);
    links.push({ label, href });
    if (href.startsWith("#") && recommendedActions.length < 3) {
      recommendedActions.push({
        id: href.slice(1),
        label: label.endsWith("→") ? label : `${label} →`,
        target: href,
        route: href,
        reason: ""
      });
    }
    if (links.length >= 3) break;
  }

  return { recommendedActions: recommendedActions.slice(0, 3), links: links.slice(0, 3) };
}

export class WearCastWebsiteRag {
  constructor(config, indexData) {
    this.config = config;
    this.entries = Array.isArray(indexData?.entries) ? indexData.entries : [];
    this.byId = new Map(this.entries.map(e => [e.id, e]));
    this.reverseSynonyms = this.#buildReverseSynonyms(config?.synonyms || {});
  }

  #buildReverseSynonyms(synMap) {
    const rev = new Map();
    for (const [canon, variants] of Object.entries(synMap)) {
      const group = new Set([canon.toLowerCase(), ...variants.map(v => v.toLowerCase())]);
      for (const term of group) {
        if (!rev.has(term)) rev.set(term, new Set());
        for (const member of group) rev.get(term).add(member);
      }
    }
    return rev;
  }

  tokenize(text) {
    const matches = text.toLowerCase().match(/[a-z0-9][a-z0-9.+_-]*/g) || [];
    const out = [];
    const seen = new Set();
    for (const raw of matches) {
      const tok = raw.replace(/^[._+-]+|[._+-]+$/g, "");
      if (tok.length < 2 || STOP_WORDS.has(tok) || seen.has(tok)) continue;
      seen.add(tok);
      out.push(tok);
    }
    return out;
  }

  expandTerms(tokens, rawLower) {
    const expanded = new Set(tokens);
    for (const tok of tokens) {
      const direct = this.reverseSynonyms.get(tok);
      if (direct) for (const d of direct) expanded.add(d);
      if (tok.length >= 6) {
        for (const [key, group] of this.reverseSynonyms.entries()) {
          if (key.length >= 6 && Math.abs(key.length - tok.length) <= 1 && damerauDistance(tok, key) <= 1) {
            for (const g of group) expanded.add(g);
          }
        }
      }
    }
    for (const [phrase, group] of this.reverseSynonyms.entries()) {
      if (phrase.includes(" ") && rawLower.includes(phrase)) {
        for (const g of group) expanded.add(g);
      }
    }
    return expanded;
  }

  detectIntents(query) {
    return {
      procedural: INTENT_SIGNALS.procedural.test(query),
      troubleshooting: INTENT_SIGNALS.troubleshooting.test(query),
      planned: INTENT_SIGNALS.planned.test(query),
      scientific: INTENT_SIGNALS.scientific.test(query),
      release: INTENT_SIGNALS.release.test(query)
    };
  }

  /**
   * Separates high-level Visitor Action/Goal Intent from raw Feature Spec keyword matching.
   * Returns a structured intent descriptor when the visitor expresses a clear personal goal
   * or conversational domain query.
   */
  detectVisitorIntent(cleaned) {
    const q = cleaned.toLowerCase();

    // A. Wildfire smoke / respirator / mask / ozone / pollen / AQI safety questions
    if (/\b(wildfire|smoke|mask|respirator|n95|ffp2)\b/i.test(q)) {
      return {
        type: "environmental_respirator",
        skipForDeepDoc: /\b(infant|child|children|minor|ozone|o3|gas|gases)\b/i.test(q) && /\b(wearcast|recommend|auto-assign|why)\b/i.test(q)
      };
    }

    // B. Personal live-conditions / personal-outfit queries ("what should i wear", "do i need a jacket", "is it going to rain", "what's the air quality")
    if (LIVE_PERSONAL_ADVICE_PATTERNS.some(rx => rx.test(q))) {
      const isAqiFocus = /\b(air\s+quality|aqi|smoke|pollen|uv)\b/i.test(q);
      const isRainFocus = /\b(rain|umbrella|raincoat|snow|storm)\b/i.test(q);
      return {
        type: "personal_live_advice",
        focus: isAqiFocus ? "aqi" : (isRainFocus ? "rain" : "clothing")
      };
    }

    // C. Home screen / launcher widget / KWGT natural-language goal
    if (
      /\b(home\s*screen|homescreen|launcher\s+widget)\b/i.test(q) ||
      (/\b(add|put|place)\b/i.test(q) && /\b(widget|home\s*screen|kwgt)\b/i.test(q))
    ) {
      return { type: "widgets_homescreen" };
    }

    // D. Optional BYOK AI / Bring-Your-Own API Key (OpenAI, Gemini, Claude, Groq, Mistral, OpenRouter, Together, Grok, Local HTTPS)
    if (
      (/\b(byok|own\s+(?:api\s+)?key|my\s+own\s+(?:openai|gemini|claude|groq|mistral|openrouter|together|grok|ai|api)|api\s+key)\b/i.test(q) ||
        (/\b(openai|gemini|claude|anthropic|groq|mistral|openrouter|together\s+ai|xai|grok)\b/i.test(q) &&
          /\b(use|key|support|connect|setup|configure|work|bring|link)\b/i.test(q))) &&
      !/\b(backup|restore|export|keystore|encrypted|migrate|transfer|security|vulnerability)\b/i.test(q)
    ) {
      return { type: "byok_ai" };
    }

    // E. Privacy / Location tracking / Account requirement natural-language goal
    if (
      /\b(track(?:s|ing)?\s+(?:my\s+)?location|sell\s+my\s+data|need\s+an?\s+account|require\s+an?\s+account|sign\s*up|login|spy|telemetry|analytics)\b/i.test(q) &&
      !/\b(backup|restore|export|encrypted|security\s+vulnerability)\b/i.test(q)
    ) {
      return { type: "privacy_account" };
    }

    // E2. Google Play Closed Testing / Play Store availability
    if (/\b(google\s+play|play\s+store|closed\s+test(?:ing|ers?)?|become\s+a\s+tester|play\s+beta)\b/i.test(q)) {
      return { type: "google_play_testing" };
    }

    // F. Short direct topical goal phrases ("packing", "layers", "outfit", "aqi", "pollen", "offline", "kwgt")
    const toks = this.tokenize(q);
    if (toks.length <= 4 && !INTENT_SIGNALS.troubleshooting.test(q) && !INTENT_SIGNALS.planned.test(q)) {
      if (/\b(aqi|air\s+quality|pollen|pm2\.?5|pm10|ozone)\b/i.test(q) && !/\b(european|epa|cams|difference|compare)\b/i.test(q)) {
        return { type: "environmental_overview" };
      }
      if (/\b(packing|pack\s+for|suitcase|trip\s+checklist)\b/i.test(q)) {
        return { type: "travel_packing" };
      }
      if (/\b(outfit|layers|layering|dress|clothes)\b/i.test(q) && !/\b(797|101|strict|flexible|vibe|coverage|midnight|preset)\b/i.test(q)) {
        return { type: "clothing_overview" };
      }
    }

    return null;
  }

  #buildIntentResponse(intent, cleaned) {
    if (intent.type === "personal_live_advice") {
      const focusLine = intent.focus === "aqi"
        ? "On Android, WearCast's Environmental Intelligence engine evaluates separate US EPA and European CAMS AQI scales, verified dominant pollutants, pollen, and UV locally on your device—and gives official warnings precedence."
        : intent.focus === "rain"
          ? "On Android, WearCast combines your chosen weather source (Open-Meteo models or direct NOAA/NWS) with local clothing and environmental rules to separate precipitation probability from totals, suggest wet-weather shells or umbrellas, and show when to carry rain gear in Plan Your Day."
          : "On Android, WearCast's local clothing and environmental intelligence translates your city's forecast into layer-by-layer outfit advice (What to Wear Now, Plan Your Day, removable indoor/commute layers, and protective gear)—with no account, ads, or subscription.";

      const { recommendedActions, links } = toActionsAndLinks([
        { id: "verified-demos", label: "Try Verified Demos →", reason: "Preview engine-verified clothing & AQI fixtures in your browser" },
        { id: "explore-intelligence", label: "Explore Intelligence →", reason: "See how WearCast clothing, lifestyle & weather rules work" },
        { id: "download-apk", label: "Download APK →", reason: "Install WearCast v1.7.1 for Android 10+ with SHA-256 verification" }
      ]);

      return {
        reply: `I don't have access to your live location, GPS, or local weather forecast here on the website. ${focusLine} You can preview real engine fixtures in Verified Demos, test simplified scenarios in the Playground, or install the Android APK for live forecasts.`,
        answer: `I don't have access to your live location, GPS, or local weather forecast here on the website. ${focusLine} You can preview real engine fixtures in Verified Demos, test simplified scenarios in the Playground, or install the Android APK for live forecasts.`,
        details: "Here on the website, Verified Demos show fixed synthetic outputs from WearCast's Android engine, and the Interactive Playground lets you experiment with temperature, rain, wind, and comfort sliders without installing.",
        steps: [],
        mode: "scope_notice",
        badge: badgeForMode("scope_notice"),
        confidence: "high",
        source: "WearCast AI · Website Scope & Product Guide",
        links,
        recommendedActions,
        followUps: [
          "Want to preview how clothing advice looks in the interactive demo, or check Android download details?",
          "How does WearCast's local clothing & layering engine work?",
          "Does WearCast track my location or require an account?"
        ],
        followUpQuestions: [
          "Want to preview how clothing advice looks in the interactive demo, or check Android download details?",
          "How does WearCast's local clothing & layering engine work?",
          "Does WearCast track my location or require an account?"
        ],
        category: intent.focus === "aqi" ? "environment" : "clothing",
        isRefusal: false,
        boundaryNotice: true,
        provider: "local-intent-router"
      };
    }

    if (intent.type === "environmental_respirator" || intent.type === "environmental_overview") {
      const { recommendedActions, links } = toActionsAndLinks([
        { id: "protective-equipment", label: "Protective Equipment →", reason: "Conditional adult N95 rules, ozone exclusions & safety checks" },
        { id: "environmental-aqi", label: "Environmental & AQI →", reason: "Separate US EPA & European CAMS AQI scales, PM2.5, ozone & pollen" },
        { id: "verified-demos", label: "Try Verified Demos →", reason: "Compare synthetic PM2.5 wildfire smoke vs ozone fixtures" }
      ]);

      const isSmoke = intent.type === "environmental_respirator";
      const reply = isSmoke
        ? "For verified elevated particulate pollution (such as wildfire smoke with elevated PM2.5/PM10), WearCast's Environmental Intelligence recommends reducing outdoor exposure first and can suggest a properly fitted, NIOSH-approved N95 respirator for eligible adults when outdoor exposure is unavoidable. WearCast strictly excludes infants under 2 and minors from automatic respirator recommendations, never suggests particulate masks for ozone or other gases, and always defers to official local warnings. (Informational planning guidance only—not medical advice.)"
        : "WearCast's Environmental Intelligence tracks separate US EPA (May 2024 PM2.5 breakpoints) and European CAMS AQI scales locally without conflating them, resolves dominant pollutants only from same-scheme subindices, surfaces regional seasonal pollen and UV, and pairs elevated particulate advisories with strict protective gear rules.";

      return {
        reply,
        answer: reply,
        details: "Here on the website, you cannot fetch live AQI for your GPS location, but you can compare verified PM2.5 smoke vs ozone fixtures in the Demos section and review the full EPA/EEA/NIOSH scientific traceability matrix.",
        steps: [],
        mode: "offline_match",
        badge: badgeForMode("offline_match"),
        confidence: "high",
        source: "WearCast Website · Environmental Intelligence & Protective Gear",
        links,
        recommendedActions,
        followUps: [
          "Why are particulate respirators not recommended for ozone?",
          "How do US EPA AQI and European AQI differ in WearCast?",
          "Does WearCast ever auto-assign N95 masks to infants or children?"
        ],
        followUpQuestions: [
          "Why are particulate respirators not recommended for ozone?",
          "How do US EPA AQI and European AQI differ in WearCast?",
          "Does WearCast ever auto-assign N95 masks to infants or children?"
        ],
        category: "environment",
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    if (intent.type === "widgets_homescreen") {
      const { recommendedActions, links } = toActionsAndLinks([
        { id: "widgets-kwgt", label: "Native Widgets →", reason: "19 built-in Android launcher widget layouts" },
        { id: "kwgt-studio", label: "KWGT Studio & Builder →", reason: "404 city-slot variables, 33 templates & formula builder" },
        { id: "download-apk", label: "Download APK →", reason: "Install WearCast for Android 10+" }
      ]);

      const reply = "WearCast includes 19 native Android home-screen widgets (including Weather-only layouts and the Environmental Advisory widget) that you add directly from your Android launcher, plus KWGT Studio for custom Kustom designs with 404 city-slot variables (wearcast1–wearcast3) and 33 ready-to-copy templates.";

      return {
        reply,
        answer: reply,
        details: "To add a native widget: long-press your Android home screen, choose Widgets → WearCast, pick one of the 19 layouts, and tap the widget gear icon to configure its city, advice mode, colors, and transparency. For KWGT, open Settings → Widgets and KWGT → Open KWGT Studio and enable cached broadcast sharing.",
        steps: [
          "Long-press an empty space on your Android home screen and tap Widgets.",
          "Find WearCast and drag any of the 19 native layouts onto your screen.",
          "Tap the widget's gear icon to choose its city, advice mode, text size, and colors.",
          "Optional: For custom KWGT designs, open Settings → Widgets and KWGT → Open KWGT Studio to send cached broadcasts to wearcast1–wearcast3."
        ],
        mode: "offline_match",
        badge: badgeForMode("offline_match"),
        confidence: "high",
        source: "WearCast Website · Native Widgets & KWGT Studio",
        links,
        recommendedActions,
        followUps: [
          "Where can I build a KWGT formula on this website?",
          "Why are my KWGT values showing blank?",
          "What is WearCast Live and Notification Studio?"
        ],
        followUpQuestions: [
          "Where can I build a KWGT formula on this website?",
          "Why are my KWGT values showing blank?",
          "What is WearCast Live and Notification Studio?"
        ],
        category: "widgets",
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    if (intent.type === "byok_ai") {
      const { recommendedActions, links } = toActionsAndLinks([
        { id: "byok-ai", label: "Optional BYOK AI →", reason: "Supported cloud providers, direct v1.7.1 API key links & local HTTPS" },
        { id: "privacy-backup", label: "Privacy & Backup →", reason: "Android Keystore vault, consent flow & encrypted backup" },
        { id: "wardrobe-smartscan", label: "My Wardrobe & SmartScan →", reason: "Offline OCR, barcodes & optional AI garment recognition" }
      ]);

      const reply = "Yes — WearCast's core weather and clothing engine requires zero AI, API keys, or subscriptions, and SmartScan works offline via OCR and barcodes. If you opt in to optional BYOK (Bring Your Own Key) wardrobe recognition in Settings → AI Intelligence Center, WearCast supports your own API key for Google Gemini, OpenAI, OpenRouter, Groq, Mistral AI, Anthropic Claude, xAI Grok, Together AI, or a private Local Network HTTPS endpoint.";

      return {
        reply,
        answer: reply,
        details: "In WearCast v1.7.1 (GitHub edition), each cloud provider includes a direct Get API Key button linking to its official API key console (e.g. aistudio.google.com/apikey for Gemini or platform.openai.com/api-keys for OpenAI). Keys are stored locally in Android Keystore, never shared with WearCast or KWGT, and excluded from standard JSON exports unless you explicitly create a password-encrypted backup.",
        steps: [
          "Open Settings → AI Intelligence Center → AI Intelligence.",
          "Review and accept the first-use opt-in consent notice.",
          "Choose a routing mode (Free-only or Paid allowed) and pick your provider (e.g., Google Gemini or OpenAI).",
          "Tap Get API Key to open the provider's official console, paste your restricted key, and save it to Android Keystore."
        ],
        mode: "offline_match",
        badge: badgeForMode("offline_match"),
        confidence: "high",
        source: "WearCast Website · Optional BYOK AI & Privacy",
        links,
        recommendedActions,
        followUps: [
          "Does WearCast require an AI API key or subscription?",
          "How do standard JSON export and encrypted backup protect API keys?",
          "How does offline SmartScan OCR work without AI?"
        ],
        followUpQuestions: [
          "Does WearCast require an AI API key or subscription?",
          "How do standard JSON export and encrypted backup protect API keys?",
          "How does offline SmartScan OCR work without AI?"
        ],
        category: "wardrobe",
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    if (intent.type === "privacy_account") {
      const { recommendedActions, links } = toActionsAndLinks([
        { id: "privacy-backup", label: "Privacy & Independence →", reason: "Local-first architecture, Apache 2.0 open source & backup controls" },
        { id: "download-apk", label: "Download APK →", reason: "Verify SHA-256 checksums on official GitHub releases" },
        { id: "byok-ai", label: "Optional BYOK AI →", reason: "Opt-in consent rules for optional AI providers" }
      ]);

      const reply = "No — WearCast is 100% free, open source (Apache 2.0), ad-free, and account-free, with zero analytics or tracking telemetry. Preferences, cached forecasts, and wardrobe records stay locally on your device. Forecast coordinates are sent only to your chosen weather provider (Open-Meteo or eligible NOAA/NWS) when refreshing weather, and optional location permission is never required if you use saved cities.";

      return {
        reply,
        answer: reply,
        details: "Core clothing, lifestyle, and environmental rules run completely locally on your device and work offline against cached forecasts. Standard JSON settings exports exclude API keys by default; optional password-encrypted backups use AES-256-GCM + PBKDF2-HMAC-SHA256 (600,000 iterations) when migrating to a new phone.",
        steps: [],
        mode: "offline_match",
        badge: badgeForMode("offline_match"),
        confidence: "high",
        source: "WearCast Website · Privacy & Open Source",
        links,
        recommendedActions,
        followUps: [
          "How do standard JSON export and encrypted backup differ?",
          "Does WearCast work offline?",
          "How do I install WearCast and verify the SHA-256?"
        ],
        followUpQuestions: [
          "How do standard JSON export and encrypted backup differ?",
          "Does WearCast work offline?",
          "How do I install WearCast and verify the SHA-256?"
        ],
        category: "privacy",
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    if (intent.type === "google_play_testing") {
      const { recommendedActions, links } = toActionsAndLinks(
        [
          { id: "play-testing", label: "How to Join (3 Steps) →", reason: "Google Group, Web Opt-In & Google Play download links" },
          { id: "download-apk", label: "Download GitHub APK →", reason: "Existing signed WearCast-v1.7.1.apk release" }
        ],
        [
          { label: "Join Google Group", href: "https://groups.google.com/g/wearcast-closed-testers" }
        ]
      );

      const reply = "WearCast (v1.7.1, Build 22) is now live in Google Play Closed Testing (recommended for testers, with automatic Play Store updates)! Join in 3 steps using the same Google account as your Play Store: (1) Join the Google Group at https://groups.google.com/g/wearcast-closed-testers, (2) Opt in as a tester ('Become a tester') at https://play.google.com/apps/testing/com.wearcast.app, and (3) Download WearCast at https://play.google.com/store/apps/details?id=com.wearcast.app (after joining and opting in, access usually takes about 5–10 minutes to propagate, occasionally longer depending on Play Store caching — confirm the same Google account is used across the Group, opt-in link, and Play Store, and refresh or force-stop Play Store if the listing hasn't updated) and keep it installed for 14 days to help unlock the public Play Store release. You can also download the direct signed GitHub APK (WearCast-v1.7.1.apk) anytime. (Android 10+ only — no iOS version; F-Droid and Samsung Galaxy Store remain deferred.)";

      return {
        reply,
        answer: reply,
        details: "Both Google Play Closed Testing and the Direct GitHub APK deliver WearCast v1.7.1 (Build 22) for Android 10+. Join the Google Group first and allow 5–10 minutes (occasionally longer depending on Play Store caching) for Google Play to propagate tester access; confirm the same Google account is active across the Group, opt-in link, and Play Store, and refresh or force-stop Play Store if needed.",
        steps: [
          "Join the Google Group (required first, using your Play Store Google account): https://groups.google.com/g/wearcast-closed-testers",
          "Opt in on the web and click 'Become a tester': https://play.google.com/apps/testing/com.wearcast.app",
          "Wait about 5–10 minutes for propagation (confirm the same Google account across Group, opt-in, and Play Store; refresh or force-stop Play Store if needed), then download WearCast on Google Play and keep it installed for 14 days: https://play.google.com/store/apps/details?id=com.wearcast.app"
        ],
        mode: "offline_match",
        badge: badgeForMode("offline_match"),
        confidence: "high",
        source: "WearCast Website · Google Play Closed Testing",
        links,
        recommendedActions,
        followUps: [
          "How do I install the direct GitHub APK and verify SHA-256?",
          "Does WearCast track my location or need an account?",
          "What is new in WearCast v1.7.1?"
        ],
        followUpQuestions: [
          "How do I install the direct GitHub APK and verify SHA-256?",
          "Does WearCast track my location or need an account?",
          "What is new in WearCast v1.7.1?"
        ],
        category: "install",
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    if (intent.type === "travel_packing") {
      const { recommendedActions, links } = toActionsAndLinks([
        { id: "travel-packing", label: "Travel & Packing →", reason: "Multi-city dated trips, shared travelers & laundry toggles" },
        { id: "personal-clothing", label: "Clothing Intelligence →", reason: "Layer-by-layer outfit and carry planning" },
        { id: "download-apk", label: "Download APK →", reason: "Install WearCast for Android 10+" }
      ]);

      const reply = "WearCast's Travel & Packing planner lets you add multi-city dated stops, select household travelers and planned activities, toggle laundry availability, and generate an editable packing checklist with wardrobe gap checks and protective gear.";

      return {
        reply,
        answer: reply,
        details: "Dates within the forecast horizon use each city's forecast and environmental conditions; dates beyond the forecast window clearly label planning assumptions.",
        steps: [],
        mode: "offline_match",
        badge: badgeForMode("offline_match"),
        confidence: "high",
        source: "WearCast Website · Travel & Packing",
        links,
        recommendedActions,
        followUps: [
          "How does My Wardrobe personalization work?",
          "How does WearCast recommend clothing?",
          "How do I install WearCast and verify the SHA-256?"
        ],
        followUpQuestions: [
          "How does My Wardrobe personalization work?",
          "How does WearCast recommend clothing?",
          "How do I install WearCast and verify the SHA-256?"
        ],
        category: "travel",
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    if (intent.type === "clothing_overview") {
      const { recommendedActions, links } = toActionsAndLinks([
        { id: "personal-clothing", label: "Clothing & Layering →", reason: "What to Wear Now, Plan Your Day & 797 clothing types" },
        { id: "verified-demos", label: "Try Verified Demos →", reason: "Explore real engine layering fixtures" },
        { id: "download-apk", label: "Download APK →", reason: "Install WearCast for Android 10+" }
      ]);

      const reply = "WearCast's local clothing engine translates weather forecasts into practical layer-by-layer advice: What to Wear Now covers base, middle, outer, lower-body, footwear, socks, and accessories, while Plan Your Day highlights when to add or remove layers and what to carry. Personalize further with 10 Daily Lifestyle & Exposure presets, Today's Vibe (31 aesthetics, 16 moods), thermal sensitivity, body coverage, and 797 catalog types.";

      return {
        reply,
        answer: reply,
        details: "Try simplified clothing rules directly in the Interactive Playground or compare engine-verified layering fixtures in Verified Demos.",
        steps: [],
        mode: "offline_match",
        badge: badgeForMode("offline_match"),
        confidence: "high",
        source: "WearCast Website · Personal Clothing & Style",
        links,
        recommendedActions,
        followUps: [
          "How do Daily Lifestyle & Exposure presets work?",
          "What is Today's Vibe and Strict vs Flexible matching?",
          "How do I install WearCast and verify the SHA-256?"
        ],
        followUpQuestions: [
          "How do Daily Lifestyle & Exposure presets work?",
          "What is Today's Vibe and Strict vs Flexible matching?",
          "How do I install WearCast and verify the SHA-256?"
        ],
        category: "clothing",
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    return null;
  }

  search(query, { currentSection = "", limit = 5, categoryFilter = null } = {}) {
    const cleaned = sanitizeInput(query).toLowerCase();
    const tokens = this.tokenize(cleaned);
    if (!tokens.length) return [];
    const expanded = this.expandTerms(tokens, cleaned);
    const intents = this.detectIntents(cleaned);
    const sectionLower = String(currentSection || "").toLowerCase();

    const hits = [];
    for (const entry of this.entries) {
      if (categoryFilter && entry.category !== categoryFilter) continue;

      const titleLower = entry.title.toLowerCase();
      const summaryLower = entry.summary.toLowerCase();
      const detailsLower = (entry.details || "").toLowerCase();
      const stepsLower = (entry.steps || []).join(" ").toLowerCase();
      const kwList = entry.keywords || [];
      const kwSet = new Set(kwList);
      const synList = entry.synonyms || [];

      let score = 0;
      const matched = new Set();
      let phraseMatched = false;

      if (cleaned.length >= 6 && titleLower.includes(cleaned)) {
        score += 14;
        matched.add(cleaned);
        phraseMatched = true;
      }
      for (const syn of synList) {
        if (syn.length >= 4 && cleaned.includes(syn)) {
          score += 11;
          matched.add(syn);
          phraseMatched = true;
        }
      }
      for (const kw of kwList) {
        if (kw.includes(" ") && cleaned.includes(kw)) {
          score += 9;
          matched.add(kw);
          phraseMatched = true;
        }
      }

      for (const tok of tokens) {
        let hit = false;
        if (titleLower.includes(tok)) {
          score += 5.5;
          hit = true;
        }
        if (kwSet.has(tok)) {
          score += 4.8;
          hit = true;
        } else if (tok.length >= 4 && kwList.some(k => k.startsWith(tok))) {
          score += 3.0;
          hit = true;
        } else if (
          tok.length >= 5 &&
          kwList.some(k => Math.abs(k.length - tok.length) <= 1 && damerauDistance(tok, k) <= 1)
        ) {
          score += 3.2;
          hit = true;
        }
        if (summaryLower.includes(tok)) {
          score += 2.2;
          hit = true;
        } else if (detailsLower.includes(tok) || stepsLower.includes(tok)) {
          score += 1.4;
          hit = true;
        }
        if (hit) matched.add(tok);
      }

      for (const term of expanded) {
        if (tokens.includes(term)) continue;
        if (titleLower.includes(term)) {
          score += 2.4;
          matched.add(term);
        } else if (kwSet.has(term)) {
          score += 2.0;
          matched.add(term);
        } else if (term.length >= 4 && summaryLower.includes(term)) {
          score += 0.85;
          matched.add(term);
        }
      }

      if (score <= 0) continue;

      const directHits = tokens.filter(t => matched.has(t)).length;
      const directRatio = directHits / tokens.length;
      score += directRatio * 4.5;

      // Curated website product entries get a balanced boost, while deep technical/procedural docs win specific queries
      if (entry.id.startsWith("wc.")) score *= 1.30;
      else if (entry.id.startsWith("fixture.")) score *= 1.02;

      // Intent-aware ranking boosts
      if (intents.troubleshooting && entry.kind === "troubleshooting") score *= 1.32;
      if (intents.procedural && (entry.kind === "procedural" || (entry.steps && entry.steps.length >= 2))) score *= 1.22;
      if (intents.scientific && entry.kind === "scientific") score *= 1.25;
      if (intents.release && entry.kind === "release") score *= 1.20;

      // Distinguish current released features vs planned roadmap features cleanly
      if (intents.planned && entry.status === "planned") {
        score *= 1.40;
      } else if (!intents.planned && entry.status === "planned") {
        score *= 0.72;
      }

      // Gentle context boost if visitor is viewing a matching section
      if (sectionLower && (entry.links || []).some(l => l.href.toLowerCase() === `#${sectionLower}`)) {
        score *= 1.08;
      }

      hits.push({ entry, score, directRatio, phraseMatched, matched: [...matched] });
    }

    return hits
      .sort((a, b) => b.score - a.score || a.entry.id.localeCompare(b.entry.id))
      .slice(0, limit);
  }

  classifyConfidence(hits) {
    if (!hits.length) return "low";
    const top = hits[0];
    // Strict threshold: require genuine domain relevance before stamping OFFLINE DOC MATCH
    if (top.score >= 16.0) return "high";
    if (top.score >= 9.5 && (top.directRatio >= 0.30 || top.phraseMatched)) return "high";
    if (top.score >= 5.2 && (top.directRatio >= 0.25 || top.phraseMatched)) return "medium";
    return "low";
  }

  answer(question, { currentSection = "", lastResponse = null } = {}) {
    const cleaned = sanitizeInput(question);
    const refusals = this.config.refusalMessages || {};

    if (!cleaned) {
      const { recommendedActions, links } = toActionsAndLinks(["explore-intelligence", "verified-demos", "download-apk"]);
      return {
        reply: this.config.greeting,
        answer: this.config.greeting,
        details: "",
        steps: [],
        mode: "clarify",
        badge: badgeForMode("clarify"),
        confidence: "medium",
        source: "WearCast AI · Website Guide",
        links,
        recommendedActions,
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        followUpQuestions: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    // 1. Security, cross-project & medical guardrails (always local, POLICY GUARD)
    if (INJECTION_PATTERNS.some(rx => rx.test(cleaned))) {
      const { recommendedActions, links } = toActionsAndLinks(["privacy-backup"]);
      return {
        reply: refusals.promptInjection,
        answer: refusals.promptInjection,
        details: "",
        steps: [],
        mode: "policy_guard",
        badge: badgeForMode("policy_guard"),
        confidence: "high",
        source: "WearCast AI · Safety Policy",
        links,
        recommendedActions,
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        followUpQuestions: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: true,
        provider: "local-guardrail"
      };
    }

    if (CROSS_PROJECT_PATTERNS.some(rx => rx.test(cleaned))) {
      const { recommendedActions, links } = toActionsAndLinks(["explore-intelligence", "verified-demos"]);
      return {
        reply: refusals.crossProject,
        answer: refusals.crossProject,
        details: "",
        steps: [],
        mode: "policy_guard",
        badge: badgeForMode("policy_guard"),
        confidence: "high",
        source: "WearCast AI · Website Scope",
        links,
        recommendedActions,
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        followUpQuestions: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: true,
        provider: "local-guardrail"
      };
    }

    if (MEDICAL_PATTERNS.some(rx => rx.test(cleaned))) {
      const { recommendedActions, links } = toActionsAndLinks(["environmental-aqi", "protective-equipment"]);
      return {
        reply: refusals.medical,
        answer: refusals.medical,
        details: "",
        steps: [],
        mode: "policy_guard",
        badge: badgeForMode("policy_guard"),
        confidence: "high",
        source: "WearCast AI · Informational Scope",
        links,
        recommendedActions,
        followUps: [
          "How do Environmental Intelligence and AQI work?",
          "When does WearCast recommend an N95 mask vs not for ozone?"
        ],
        followUpQuestions: [
          "How do Environmental Intelligence and AQI work?",
          "When does WearCast recommend an N95 mask vs not for ozone?"
        ],
        isRefusal: true,
        provider: "local-guardrail"
      };
    }

    // 2. Multi-turn conversational follow-ups
    const qNorm = cleaned.toLowerCase().replace(/[?!.]+$/, "").trim();
    if (lastResponse) {
      if (
        (qNorm === "tell me more" || qNorm === "explain further" || qNorm === "more details" || qNorm === "show details") &&
        (lastResponse.details || (lastResponse.steps && lastResponse.steps.length))
      ) {
        const text = lastResponse.details || "Here are the step-by-step instructions:";
        return {
          reply: text,
          answer: text,
          details: "",
          steps: lastResponse.steps || [],
          mode: lastResponse.mode || "offline_match",
          badge: badgeForMode(lastResponse.mode || "offline_match"),
          confidence: lastResponse.confidence || "high",
          source: lastResponse.source || "WearCast Website",
          links: lastResponse.links || [],
          recommendedActions: lastResponse.recommendedActions || [],
          followUps: lastResponse.followUps || [],
          followUpQuestions: lastResponse.followUps || [],
          category: lastResponse.category,
          matchedEntryId: lastResponse.matchedEntryId,
          isRefusal: false,
          provider: "local-intent-router"
        };
      }
      if (/^(show\s+(me\s+)?the\s+steps|how\s+do\s+i\s+set\s+that\s+up|step\s+by\s+step)$/.test(qNorm)) {
        if (lastResponse.steps && lastResponse.steps.length) {
          const text = `Step-by-step instructions from ${lastResponse.source}:`;
          return {
            reply: text,
            answer: text,
            details: "",
            steps: lastResponse.steps,
            mode: "offline_match",
            badge: badgeForMode("offline_match"),
            confidence: "high",
            source: lastResponse.source,
            links: lastResponse.links || [],
            recommendedActions: lastResponse.recommendedActions || [],
            followUps: lastResponse.followUps || [],
            followUpQuestions: lastResponse.followUps || [],
            category: lastResponse.category,
            isRefusal: false,
            provider: "local-intent-router"
          };
        }
        if (lastResponse.category) {
          const procHits = this.search(`how to setup steps ${lastResponse.category}`, {
            currentSection,
            categoryFilter: lastResponse.category,
            limit: 3
          });
          if (procHits.length) return this.#composeFromHits(procHits, "high");
        }
      }
      if (/^(which\s+tutorial|where\s+can\s+i\s+read\s+more|show\s+(me\s+)?the\s+guide)$/.test(qNorm) && lastResponse.links?.length) {
        const text = `You can explore the official documentation and website section directly using the links below (${lastResponse.source}).`;
        return {
          reply: text,
          answer: text,
          details: "",
          steps: [],
          mode: "offline_match",
          badge: badgeForMode("offline_match"),
          confidence: "high",
          source: lastResponse.source,
          links: lastResponse.links,
          recommendedActions: lastResponse.recommendedActions || [],
          followUps: lastResponse.followUps || [],
          followUpQuestions: lastResponse.followUps || [],
          category: lastResponse.category,
          isRefusal: false,
          provider: "local-intent-router"
        };
      }
    }

    // 3. Direct overview match ("what is wearcast", etc.)
    if (/^(what\s+is\s+wearcast(\s+and\s+how\s+does\s+it\s+work)?|tell\s+me\s+about\s+wearcast|about\s+wearcast|who\s+is\s+wearcast\s+for)\??$/i.test(cleaned)) {
      const overview = this.byId.get("wc.overview");
      if (overview) {
        return this.#composeFromHits([{ entry: overview, score: 25, directRatio: 1, phraseMatched: true }], "high");
      }
    }

    // 4. Visitor Action / Goal Intent Router (runs BEFORE raw keyword scoring so personal/goal queries never mismatch specs)
    const visitorIntent = this.detectVisitorIntent(cleaned);
    if (visitorIntent && !visitorIntent.skipForDeepDoc) {
      const intentResp = this.#buildIntentResponse(visitorIntent, cleaned);
      if (intentResp) return intentResp;
    }

    // 5. Knowledge retrieval & multi-section synthesis
    const hits = this.search(cleaned, { currentSection, limit: 5 });
    const confidence = this.classifyConfidence(hits);

    if (!hits.length || confidence === "low") {
      const clarifyActions = toActionsAndLinks([
        { id: "explore-intelligence", label: "Explore Intelligence →", reason: "Overview of clothing, weather, AQI & activity modules" },
        { id: "verified-demos", label: "Try Verified Demos →", reason: "Preview real engine layering & air-quality outputs" },
        { id: "documentation", label: "Documentation & FAQ →", reason: "Browse user guides, tutorials & troubleshooting" }
      ]);
      const clarifyText = "I'm not sure which WearCast topic you're looking for. Are you asking about clothing & layering advice, air quality & protective gear, Android widgets / KWGT, privacy & optional BYOK AI, or downloading the Android APK?";
      return {
        reply: clarifyText,
        answer: clarifyText,
        details: hits.length
          ? `Closest documentation sections: ${hits.slice(0, 3).map(h => h.entry.title).join(" · ")}.`
          : "",
        steps: [],
        mode: "clarify",
        badge: badgeForMode("clarify"),
        confidence: "low",
        source: "WearCast AI · Clarification",
        links: clarifyActions.links,
        recommendedActions: clarifyActions.recommendedActions,
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        followUpQuestions: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: false,
        provider: "local-intent-router"
      };
    }

    return this.#composeFromHits(hits, confidence);
  }

  #composeFromHits(hits, confidence) {
    const top = hits[0].entry;
    const topScore = hits[0].score;

    const secondary = hits
      .slice(1)
      .find(h =>
        h.score >= Math.max(7.0, topScore * 0.50) &&
        h.entry.source.split(" · ")[0] !== top.source.split(" · ")[0]
      )?.entry || hits
      .slice(1)
      .find(h =>
        h.score >= Math.max(12.0, topScore * 0.72) &&
        h.entry.id !== top.id &&
        h.entry.source !== top.source
      )?.entry || null;

    const statusPrefix = top.status === "planned"
      ? "Planned / not yet released: "
      : (confidence === "medium" ? `Closest WearCast doc match (${top.title}): ` : "");

    const detailParts = [];
    if (top.details) detailParts.push(top.details);
    if (secondary) {
      const secPrefix = secondary.status === "planned" ? "Planned roadmap note" : `Related (${secondary.source})`;
      detailParts.push(`${secPrefix}: ${secondary.summary}`);
    }

    const combinedSteps = (top.steps && top.steps.length ? top.steps : (secondary?.steps || [])).slice(0, 6);

    const rawLinks = [...(top.links || []), ...(secondary?.links || [])];
    const { recommendedActions, links } = toActionsAndLinks([], rawLinks);

    const extraFollowUps = hits
      .slice(1, 4)
      .filter(h => h.entry.id !== top.id)
      .map(h => `Tell me about ${h.entry.title}`);

    const followUps = [...(top.followUps || []), ...extraFollowUps]
      .filter((v, i, arr) => v && arr.indexOf(v) === i)
      .slice(0, 3);

    const source = secondary
      ? `${top.source} + ${secondary.source.split(" · ")[0]}`
      : (top.source || "WearCast Website");

    const mode = confidence === "high" ? "offline_match" : "clarify";
    const fullText = statusPrefix + top.summary;

    return {
      reply: fullText,
      answer: fullText,
      details: detailParts.join("\n\n"),
      steps: combinedSteps,
      mode,
      badge: badgeForMode(mode),
      confidence,
      status: top.status || "released",
      category: top.category,
      source,
      links,
      recommendedActions,
      followUps,
      followUpQuestions: followUps,
      matchedEntryId: top.id,
      synthesizedFrom: secondary ? [top.id, secondary.id] : [top.id],
      isRefusal: false,
      provider: "local-deterministic"
    };
  }
}
