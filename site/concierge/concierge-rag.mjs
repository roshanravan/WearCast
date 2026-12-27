/**
 * WearCast Website AI Concierge — Pure ES-Module Offline Retrieval, Multi-Section Synthesis & Q&A Engine.
 * Works identically in modern browsers and Node.js with zero external dependencies.
 */

const STOP_WORDS = new Set([
  "a", "an", "the", "is", "are", "was", "were", "be", "been", "to", "of", "in",
  "on", "for", "with", "at", "by", "from", "as", "it", "this", "that", "these",
  "those", "i", "me", "my", "we", "our", "you", "your", "do", "does", "did",
  "can", "could", "should", "would", "will", "about", "into", "or", "and", "but",
  "if", "so", "than", "then", "how", "what", "when", "where", "why", "which",
  "please", "tell", "explain", "show", "help", "wearcast", "website", "site", "page"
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

const LIVE_PERSONAL_WEATHER_PATTERNS = [
  /\b(what(?:'s| is)\s+the\s+weather\s+(here|in\s+my|right\s+now|today\s+in\s+[a-z]+))\b/i,
  /\b(what\s+should\s+i\s+wear\s+(today|right\s+now|tonight|outside)|should\s+i\s+bring\s+an?\s+umbrella\s+(today|tonight))\b/i,
  /\b(check\s+my\s+(location|gps|weather|wardrobe|installed\s+app)|read\s+my\s+(preferences|wardrobe|settings)|current\s+temperature\s+(here|in\s+my\s+city|outside))\b/i,
  /\b(will\s+it\s+rain\s+(here|tonight|today\s+where\s+i\s+am))\b/i
];

const INTENT_SIGNALS = {
  procedural: /\b(how\s+(do|can|to)|step[\s-]by[\s-]step|steps\s+to|set\s*up|setup|configure|walkthrough|tutorial|install\s+with)\b/i,
  troubleshooting: /\b(troubleshoot|error|fail|failed|mismatch|blank|not\s+working|won'?t\s+install|conflict|signature|broken|fix|issue|problem|stale)\b/i,
  planned: /\b(planned|roadmap|future|upcoming|deferred|not\s+yet|route[\s-]weather|smartwatch|wear\s*os|apple\s+watch|companion\s+app|next\s+version)\b/i,
  scientific: /\b(scientific|standard|epa|eea|niosh|cams|airflow|wind\s*chill|heat\s*index|astronomy|formula|subindex|breakpoint|traceability|methodology)\b/i,
  release: /\b(what'?s\s+new|release\s+notes|changelog|release\s+history|v1\.\d|added\s+in\s+1\.)\b/i
};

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

      if (cleaned.length >= 6 && titleLower.includes(cleaned)) {
        score += 14;
        matched.add(cleaned);
      }
      for (const syn of synList) {
        if (syn.length >= 4 && cleaned.includes(syn)) {
          score += 11;
          matched.add(syn);
        }
      }
      for (const kw of kwList) {
        if (kw.includes(" ") && cleaned.includes(kw)) {
          score += 9;
          matched.add(kw);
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
          score += 2.6;
          matched.add(term);
        } else if (kwSet.has(term)) {
          score += 2.2;
          matched.add(term);
        } else if (term.length >= 4 && summaryLower.includes(term)) {
          score += 0.9;
          matched.add(term);
        }
      }

      if (score <= 0) continue;

      const directHits = tokens.filter(t => matched.has(t)).length;
      score += (directHits / tokens.length) * 4.5;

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

      hits.push({ entry, score, matched: [...matched] });
    }

    return hits
      .sort((a, b) => b.score - a.score || a.entry.id.localeCompare(b.entry.id))
      .slice(0, limit);
  }

  classifyConfidence(hits) {
    if (!hits.length) return "low";
    const top = hits[0].score;
    if (top >= 9.5) return "high";
    if (top >= 4.8) return "medium";
    return "low";
  }

  answer(question, { currentSection = "", lastResponse = null } = {}) {
    const cleaned = sanitizeInput(question);
    const refusals = this.config.refusalMessages || {};

    if (!cleaned) {
      return {
        answer: this.config.greeting,
        details: "",
        steps: [],
        confidence: "medium",
        source: "WearCast AI · Website Guide",
        links: [
          { label: "Explore WearCast", href: "#intelligence" },
          { label: "Download APK", href: "#install" }
        ],
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: false,
        provider: "local-deterministic"
      };
    }

    // 1. Security & scope guardrails
    if (INJECTION_PATTERNS.some(rx => rx.test(cleaned))) {
      return {
        answer: refusals.promptInjection,
        details: "",
        steps: [],
        confidence: "high",
        source: "WearCast AI · Safety Policy",
        links: [{ label: "Privacy Policy", href: "#privacy" }],
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: true,
        provider: "local-deterministic"
      };
    }

    if (CROSS_PROJECT_PATTERNS.some(rx => rx.test(cleaned))) {
      return {
        answer: refusals.crossProject,
        details: "",
        steps: [],
        confidence: "high",
        source: "WearCast AI · Website Scope",
        links: [{ label: "Explore WearCast", href: "#intelligence" }],
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: true,
        provider: "local-deterministic"
      };
    }

    if (MEDICAL_PATTERNS.some(rx => rx.test(cleaned))) {
      return {
        answer: refusals.medical,
        details: "",
        steps: [],
        confidence: "high",
        source: "WearCast AI · Informational Scope",
        links: [{ label: "Environmental Intelligence", href: "#environment" }],
        followUps: [
          "How do Environmental Intelligence and AQI work?",
          "When does WearCast recommend an N95 mask vs not for ozone?"
        ],
        isRefusal: true,
        provider: "local-deterministic"
      };
    }

    // 2. Website-only honesty: never pretend access to live weather, GPS, or installed app
    if (LIVE_PERSONAL_WEATHER_PATTERNS.some(rx => rx.test(cleaned))) {
      return {
        answer: refusals.livePersonalWeather,
        details: "On Android, WearCast's local engine uses your chosen weather provider (Open-Meteo or eligible NOAA/NWS) and your profile settings to compute real outfit and carry advice. Here on the website, you can inspect engine-verified synthetic fixtures or try simplified rules in the Playground.",
        steps: [],
        confidence: "high",
        source: "WearCast AI · Website Scope",
        links: [
          { label: "Download APK", href: "#install" },
          { label: "Try Verified Demos", href: "#demos" },
          { label: "Interactive Playground", href: "#playground" }
        ],
        followUps: [
          "How does WearCast's clothing engine work?",
          "How do I install WearCast and verify the SHA-256?",
          "Does WearCast work offline?"
        ],
        isRefusal: false,
        boundaryNotice: true,
        provider: "local-deterministic"
      };
    }

    // 3. Multi-turn conversational follow-ups
    const qNorm = cleaned.toLowerCase().replace(/[?!.]+$/, "").trim();
    if (lastResponse) {
      if (
        (qNorm === "tell me more" || qNorm === "explain further" || qNorm === "more details" || qNorm === "show details") &&
        (lastResponse.details || (lastResponse.steps && lastResponse.steps.length))
      ) {
        return {
          answer: lastResponse.details || "Here are the verified step-by-step instructions:",
          details: "",
          steps: lastResponse.steps || [],
          confidence: lastResponse.confidence || "high",
          source: lastResponse.source || "WearCast Website",
          links: lastResponse.links || [],
          followUps: lastResponse.followUps || [],
          category: lastResponse.category,
          matchedEntryId: lastResponse.matchedEntryId,
          isRefusal: false,
          provider: "local-deterministic"
        };
      }
      if (/^(show\s+(me\s+)?the\s+steps|how\s+do\s+i\s+set\s+that\s+up|step\s+by\s+step)$/.test(qNorm)) {
        if (lastResponse.steps && lastResponse.steps.length) {
          return {
            answer: `Step-by-step instructions from ${lastResponse.source}:`,
            details: "",
            steps: lastResponse.steps,
            confidence: "high",
            source: lastResponse.source,
            links: lastResponse.links || [],
            followUps: lastResponse.followUps || [],
            category: lastResponse.category,
            isRefusal: false,
            provider: "local-deterministic"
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
        return {
          answer: `You can explore the official documentation and website section directly using the links below (${lastResponse.source}).`,
          details: "",
          steps: [],
          confidence: "high",
          source: lastResponse.source,
          links: lastResponse.links,
          followUps: lastResponse.followUps || [],
          category: lastResponse.category,
          isRefusal: false,
          provider: "local-deterministic"
        };
      }
    }

    // 4. Direct overview match ("what is wearcast", "what is wearcast and how does it work", "tell me about wearcast")
    if (/^(what\s+is\s+wearcast(\s+and\s+how\s+does\s+it\s+work)?|tell\s+me\s+about\s+wearcast|about\s+wearcast|who\s+is\s+wearcast\s+for)\??$/i.test(cleaned)) {
      const overview = this.byId.get("wc.overview");
      if (overview) {
        return this.#composeFromHits([{ entry: overview, score: 25 }], "high");
      }
    }

    // 5. Knowledge retrieval & multi-section synthesis
    const hits = this.search(cleaned, { currentSection, limit: 5 });
    const confidence = this.classifyConfidence(hits);

    if (!hits.length || confidence === "low") {
      return {
        answer: refusals.lowConfidence,
        details: hits.length
          ? `Related WearCast website topics: ${hits.slice(0, 3).map(h => h.entry.title).join(" · ")}.`
          : "",
        steps: [],
        confidence: "low",
        source: "WearCast AI · Offline Website Knowledge",
        links: [
          { label: "Explore WearCast", href: "#intelligence" },
          { label: "Documentation", href: "#docs" },
          { label: "FAQ", href: "#help" }
        ],
        followUps: (this.config.starterQuestions || []).slice(0, 3),
        isRefusal: false,
        provider: "local-deterministic"
      };
    }

    return this.#composeFromHits(hits, confidence);
  }

  #composeFromHits(hits, confidence) {
    const top = hits[0].entry;
    const topScore = hits[0].score;

    // Select a strong complementary second section from a distinct source for multi-section synthesis
    const secondary = hits
      .slice(1)
      .find(h =>
        h.score >= Math.max(7.2, topScore * 0.58) &&
        h.entry.source.split(" · ")[0] !== top.source.split(" · ")[0]
      )?.entry || null;

    const statusPrefix = top.status === "planned"
      ? "Planned / not yet released in v1.7.0: "
      : (confidence === "medium" ? `From ${top.title}: ` : "");

    const detailParts = [];
    if (top.details) detailParts.push(top.details);
    if (secondary) {
      const secPrefix = secondary.status === "planned" ? "Planned roadmap note" : `Related (${secondary.source})`;
      detailParts.push(`${secPrefix}: ${secondary.summary}`);
    }

    const combinedSteps = (top.steps && top.steps.length ? top.steps : (secondary?.steps || [])).slice(0, 6);

    const rawLinks = [...(top.links || []), ...(secondary?.links || [])];
    const seenHrefs = new Set();
    const links = [];
    for (const l of rawLinks) {
      const href = sanitizeHref(l.href);
      const label = String(l.label || "").trim().slice(0, 48);
      if (label && href && !seenHrefs.has(href)) {
        seenHrefs.add(href);
        links.push({ label, href });
      }
      if (links.length >= 3) break;
    }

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

    return {
      answer: statusPrefix + top.summary,
      details: detailParts.join("\n\n"),
      steps: combinedSteps,
      confidence,
      status: top.status || "released",
      category: top.category,
      source,
      links,
      followUps,
      matchedEntryId: top.id,
      synthesizedFrom: secondary ? [top.id, secondary.id] : [top.id],
      isRefusal: false,
      provider: "local-deterministic"
    };
  }
}
