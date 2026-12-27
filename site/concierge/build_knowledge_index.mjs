#!/usr/bin/env node
/**
 * WearCast Website AI Concierge — Comprehensive Reproducible Knowledge Index Builder.
 *
 * Reads ONLY verified public-safe website content (site/concierge/curated-knowledge.json,
 * site/index.html, site/verified-fixtures.json) and an explicit audited allowlist of
 * public-safe WearCast user manuals, tutorials, troubleshooting guides, scientific references,
 * release notes, and public roadmap/deferred notices (READ-ONLY).
 *
 * Outputs exclusively inside site/concierge/:
 *   - site/concierge/knowledge-index.json
 *   - site/concierge/knowledge-manifest.json
 *   - site/concierge/DOCUMENTATION_COVERAGE_REPORT.md
 *
 * Usage:
 *   node site/concierge/build_knowledge_index.mjs          # Build index, manifest & coverage report
 *   node site/concierge/build_knowledge_index.mjs --check  # Verify zero drift & safety
 *   node site/concierge/build_knowledge_index.mjs --watch  # Auto-regenerate when docs change
 */

import { createHash } from "node:crypto";
import { readFileSync, writeFileSync, existsSync, readdirSync, statSync, watch } from "node:fs";
import { dirname, relative, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const HERE = dirname(fileURLToPath(import.meta.url));
const SITE_DIR = resolve(HERE, "..");
const REPO_ROOT = resolve(SITE_DIR, "..");

const CONFIG_FILE = resolve(HERE, "assistant-config.json");
const CURATED_FILE = resolve(HERE, "curated-knowledge.json");
const INDEX_HTML_FILE = resolve(SITE_DIR, "index.html");
const FIXTURES_FILE = resolve(SITE_DIR, "verified-fixtures.json");

const OUT_INDEX = resolve(HERE, "knowledge-index.json");
const OUT_MANIFEST = resolve(HERE, "knowledge-manifest.json");
const OUT_COVERAGE = resolve(HERE, "DOCUMENTATION_COVERAGE_REPORT.md");

const REPO_BLOB_BASE = "https://github.com/roshanravan/WearCast/blob/main/";
const PREVIOUS_BASELINE_ENTRIES = 131;

/**
 * Audited allowlist of 46 public-safe WearCast guides, tutorials, manuals, scientific
 * references, release notes, troubleshooting docs, and public roadmap notices.
 * Every source is READ-ONLY and verified suitable for public website distribution.
 */
const PUBLIC_DOCS_ALLOWLIST = [
  // Core onboarding, manuals & feature encyclopedias
  { id: "getting-started", rel: "docs/GETTING_STARTED.md", title: "Getting Started Guide", category: "onboarding", href: "#install", kind: "procedural", status: "released" },
  { id: "user-guide", rel: "docs/USER_GUIDE.md", title: "WearCast User Guide", category: "onboarding", href: "#intelligence", kind: "procedural", status: "released" },
  { id: "quick-start-15", rel: "docs/V1.5_QUICK_START.md", title: "Illustrated Quick Start", category: "onboarding", href: "#intelligence", kind: "procedural", status: "released" },
  { id: "user-guide-151", rel: "docs/V1.5.1_USER_GUIDE.md", title: "v1.5.1 Illustrated Walkthrough", category: "onboarding", href: "#intelligence", kind: "procedural", status: "released" },
  { id: "user-guide-160", rel: "docs/V1.6.0_USER_GUIDE.md", title: "v1.6.0 Clothing & Live Walkthrough", category: "clothing", href: "#clothing", kind: "procedural", status: "released" },
  { id: "how-it-works", rel: "docs/HOW_IT_WORKS.md", title: "How WearCast Works", category: "clothing", href: "#clothing", kind: "reference", status: "released" },
  { id: "features", rel: "docs/FEATURES.md", title: "Feature Encyclopedia", category: "overview", href: "#features", kind: "reference", status: "released" },
  { id: "app-capabilities", rel: "docs/APP_CAPABILITIES.md", title: "Verified App Capabilities", category: "overview", href: "#intelligence", kind: "reference", status: "released" },

  // Weather intelligence & astronomy
  { id: "weather-intel", rel: "docs/WEATHER_INTELLIGENCE.md", title: "Weather Intelligence & Sources Guide", category: "weather", href: "#weather", kind: "reference", status: "released" },
  { id: "advanced-weather", rel: "docs/ADVANCED_WEATHER.md", title: "Advanced Weather & Sun/Moon Guide", category: "weather", href: "#weather-details", kind: "reference", status: "released" },

  // Clothing, catalog, personal comfort & style
  { id: "catalog", rel: "docs/CATALOG.md", title: "Clothing & Equipment Catalog Guide", category: "clothing", href: "#clothing", kind: "reference", status: "released" },
  { id: "personal-style", rel: "docs/PERSONAL_STYLE.md", title: "Personal Style & Comfort Tutorial", category: "clothing", href: "#comfort", kind: "procedural", status: "released" },
  { id: "personal-clothing", rel: "docs/PERSONAL_CLOTHING_INTELLIGENCE.md", title: "Personal Clothing & Style Guide", category: "clothing", href: "#style-intelligence", kind: "reference", status: "released" },
  { id: "personalization-examples", rel: "docs/V1.6.8_PERSONALIZATION_EXAMPLES.md", title: "18 Practical Personalization Examples", category: "clothing", href: "#style-intelligence", kind: "example", status: "released" },
  { id: "personalization-audit", rel: "docs/V1.6.8_PERSONALIZATION_AUDIT.md", title: "Thermal Labels & Catalog Refinement", category: "clothing", href: "#style-intelligence", kind: "reference", status: "released" },

  // Lifestyle, environmental intelligence & scientific standards
  { id: "lifestyle-env", rel: "docs/LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md", title: "Lifestyle & Environmental Intelligence Guide", category: "environmental", href: "#lifestyle-environmental", kind: "reference", status: "released" },
  { id: "practical-examples-170", rel: "docs/V1.7.0_PRACTICAL_EXAMPLES.md", title: "v1.7.0 Engine-Verified Practical Examples", category: "demos", href: "#demos", kind: "example", status: "released" },
  { id: "traceability-170", rel: "docs/V1.7.0_TRACEABILITY_MATRIX.md", title: "Scientific Standards & Rule Traceability", category: "environmental", href: "#environment", kind: "scientific", status: "released" },

  // Outdoor activities, cycling, motorcycling & travel
  { id: "activities-guide", rel: "docs/activities/README.md", title: "Outdoor Activity Guide", category: "activities", href: "#activities", kind: "procedural", status: "released" },
  { id: "cycling-guide", rel: "docs/activities/CYCLING.md", title: "Cycling Ride Planning Tutorial", category: "activities", href: "#activities", kind: "procedural", status: "released" },
  { id: "motorcycling-guide", rel: "docs/MOTORCYCLING_GUIDE.md", title: "Motorcycling Intelligence Guide", category: "activities", href: "#activities", kind: "procedural", status: "released" },
  { id: "motorcycle-equipment", rel: "docs/MOTORCYCLE_EQUIPMENT_REFERENCE.md", title: "Motorcycle Equipment Reference", category: "activities", href: "#activities", kind: "reference", status: "released" },
  { id: "motorcycle-thermal", rel: "docs/MOTORCYCLING_THERMAL_EXPOSURE.md", title: "Motorcycle Airflow & Thermal Exposure", category: "activities", href: "#activities", kind: "scientific", status: "released" },
  { id: "scenarios", rel: "docs/SCENARIOS.md", title: "Real-Life Scenarios & Travel Packing", category: "travel", href: "#travel", kind: "example", status: "released" },

  // Wardrobe, SmartScan & optional BYOK AI
  { id: "wardrobe-guide", rel: "docs/WARDROBE_USER_GUIDE.md", title: "My Wardrobe User Guide", category: "wardrobe", href: "#wardrobe", kind: "procedural", status: "released" },
  { id: "smartscan-guide", rel: "docs/SMARTSCAN_2_USER_GUIDE.md", title: "SmartScan 2.0 User Guide", category: "wardrobe", href: "#ai", kind: "procedural", status: "released" },
  { id: "ai-provider-matrix", rel: "docs/AI_PROVIDER_MATRIX.md", title: "Optional AI Provider Capability Matrix", category: "wardrobe", href: "#ai", kind: "reference", status: "released" },
  { id: "privacy-and-ai", rel: "docs/PRIVACY_AND_AI.md", title: "Privacy Requirements for Optional AI", category: "privacy", href: "#ai", kind: "reference", status: "released" },

  // Settings, widgets, KWGT & backup
  { id: "settings", rel: "docs/SETTINGS.md", title: "WearCast Settings Reference", category: "personalization", href: "#personalize", kind: "reference", status: "released" },
  { id: "settings-162", rel: "docs/V1.6.2_SETTINGS.md", title: "Locations & Settings Export Guide", category: "personalization", href: "#locations", kind: "procedural", status: "released" },
  { id: "widget-guide", rel: "docs/WIDGET_GUIDE.md", title: "Native Android Widgets Guide", category: "widgets", href: "#widgets", kind: "procedural", status: "released" },
  { id: "kwgt-guide", rel: "docs/KUSTOM_INTEGRATION_GUIDE.md", title: "KWGT Studio Integration Guide", category: "widgets", href: "#kwgt", kind: "procedural", status: "released" },
  { id: "kwgt-vars", rel: "docs/KUSTOM_VARIABLE_REFERENCE.md", title: "KWGT Variable Reference", category: "widgets", href: "#kwgt", kind: "reference", status: "released" },
  { id: "backup-guide", rel: "docs/SECURE_SETTINGS_BACKUP.md", title: "Secure Settings Backup & Restore Guide", category: "privacy", href: "#privacy", kind: "procedural", status: "released" },

  // Installation, updates, troubleshooting, FAQ, privacy & security
  { id: "faq", rel: "docs/FAQ.md", title: "FAQ & Troubleshooting", category: "support", href: "#help", kind: "troubleshooting", status: "released" },
  { id: "install-troubleshooting", rel: "docs/INSTALL_TROUBLESHOOTING.md", title: "Installation Troubleshooting Guide", category: "install", href: "#install", kind: "troubleshooting", status: "released" },
  { id: "obtainium-guide", rel: "docs/OBTAINIUM_SHIZUKU_GUIDE.md", title: "Obtainium & Shizuku Update Guide", category: "install", href: "#install", kind: "procedural", status: "released" },
  { id: "app-update-manager", rel: "docs/APP_UPDATE_MANAGER.md", title: "GitHub App Update Manager Guide", category: "install", href: "#install", kind: "procedural", status: "released" },
  { id: "help-support", rel: "docs/V1.5_HELP_SUPPORT.md", title: "Help, Feedback & Diagnostics Guide", category: "support", href: "#about", kind: "troubleshooting", status: "released" },
  { id: "privacy-policy", rel: "PRIVACY.md", title: "WearCast Privacy Policy", category: "privacy", href: "#privacy", kind: "reference", status: "released" },
  { id: "security-policy", rel: "SECURITY.md", title: "Security Reporting Policy", category: "privacy", href: "#about", kind: "reference", status: "released" },

  // Published release notes & history
  { id: "release-170", rel: "docs/RELEASE_NOTES_1.7.0.md", title: "Release Notes v1.7.0", category: "releases", href: "#lifestyle-environmental", kind: "release", status: "released" },
  { id: "release-168", rel: "docs/RELEASE_NOTES_1.6.8.md", title: "Release Notes v1.6.8", category: "releases", href: "#style-intelligence", kind: "release", status: "released" },
  { id: "release-167", rel: "docs/RELEASE_NOTES_1.6.7.md", title: "Release Notes v1.6.7", category: "releases", href: "#style-intelligence", kind: "release", status: "released" },
  { id: "release-166", rel: "docs/RELEASE_NOTES_1.6.6.md", title: "Release Notes v1.6.6", category: "releases", href: "#advanced-weather", kind: "release", status: "released" },
  { id: "release-164", rel: "docs/RELEASE_NOTES_1.6.4.md", title: "Release Notes v1.6.4", category: "releases", href: "#privacy", kind: "release", status: "released" },
  { id: "release-163", rel: "docs/RELEASE_NOTES_1.6.3.md", title: "Release Notes v1.6.3", category: "releases", href: "#ai", kind: "release", status: "released" },
  { id: "release-161", rel: "docs/RELEASE_NOTES_1.6.1.md", title: "Release Notes v1.6.1", category: "releases", href: "#personalize", kind: "release", status: "released" },
  { id: "release-160", rel: "docs/RELEASE_NOTES_1.6.0.md", title: "Release Notes v1.6.0", category: "releases", href: "#clothing", kind: "release", status: "released" },
  { id: "release-history", rel: "docs/RELEASE_HISTORY.md", title: "WearCast Release History", category: "releases", href: "#install", kind: "release", status: "released" },

  // Explicit planned & deferred features (tagged status="planned" so AI distinguishes current vs future!)
  { id: "roadmap", rel: "ROADMAP.md", title: "WearCast Public Roadmap (Planned)", category: "planned", href: "#help", kind: "planned", status: "planned" },
  { id: "deferred-features", rel: "docs/DEFERRED_FEATURES.md", title: "Deferred & Planned Work", category: "planned", href: "#help", kind: "planned", status: "planned" }
];

const STOPWORDS = new Set([
  "the", "and", "for", "with", "that", "this", "from", "your", "you", "are", "was",
  "were", "will", "can", "not", "but", "all", "any", "has", "have", "had", "its",
  "into", "when", "where", "how", "what", "why", "who", "which", "more", "most",
  "only", "also", "use", "used", "using", "about", "than", "then", "them", "they",
  "their", "there", "here", "each", "some", "such", "may", "does", "wearcast",
  "see", "section", "table", "note", "guide", "page", "website", "version", "should"
]);

const FORBIDDEN_PATTERNS = [
  /\bsk-[A-Za-z0-9]{16,}\b/,
  /\bAIza[0-9A-Za-z\-_]{25,}\b/,
  /BEGIN\s+(?:RSA\s+)?PRIVATE\s+KEY/i,
  /\bwearcast\.p12\b/i,
  /\bmineralatlas\b/i,
  /\brayan\s+gems\b/i,
  /\bocculta1337\b/i,
  /\bbirefringence\b/i,
  /\bmohs\s+hardness\b/i
];

function sha256(buf) {
  return createHash("sha256").update(buf).digest("hex");
}

function slugify(str) {
  return str.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 44) || "section";
}

function walkMarkdownFiles(dir, rootDir) {
  const out = [];
  if (!existsSync(dir)) return out;
  for (const name of readdirSync(dir)) {
    const full = resolve(dir, name);
    const st = statSync(full);
    if (st.isDirectory()) {
      out.push(...walkMarkdownFiles(full, rootDir));
    } else if (name.toLowerCase().endsWith(".md")) {
      out.push(relative(rootDir, full).replace(/\\/g, "/"));
    }
  }
  return out;
}

function discoverAllRepoMarkdown() {
  const rootMds = readdirSync(REPO_ROOT)
    .filter(n => n.toLowerCase().endsWith(".md"))
    .map(n => n.replace(/\\/g, "/"));
  const docsMds = walkMarkdownFiles(resolve(REPO_ROOT, "docs"), REPO_ROOT);
  return [...new Set([...rootMds, ...docsMds])].sort();
}

function classifyExclusionReason(relPath) {
  if (/^docs\/development\//.test(relPath)) return "Internal development specification, checkpoint, or owner decision register";
  if (/^docs\/distribution\//.test(relPath)) return "Internal store submission draft, signing pipeline documentation, or dependency dump";
  if (/^docs\/research\//.test(relPath)) return "Pre-implementation internal research and architectural proposal";
  if (/^docs\/(screenshots|media)\//.test(relPath)) return "Screenshot/media provenance inventory (not end-user tutorial prose)";
  if (/^docs\/roadmap\//.test(relPath)) return "Granular milestone draft superseded by ROADMAP.md and RELEASE_HISTORY.md";
  if (/(DEVELOPMENT|ACCEPTANCE|SCORECARD|GATE_AUDIT|READINESS|TEST_REPORT|VISUAL_COVERAGE|VISUAL_PRODUCTION|FREEZE|MASTER_COMPLETION|CHECKPOINT|UI_CANDIDATE|UI_REVIEW|COMPATIBILITY|SPEC|FEATURE_IMPLEMENTATION_MATRIX)\.md$/i.test(relPath)) {
    return "Internal release-acceptance, QA scorecard, or implementation tracker";
  }
  if (/^(AGENTS|CONTRIBUTING|RELEASING|SUGGESTIONS|AI_DEVELOPMENT_PLAN|CHANGELOG|README)\.md$/.test(relPath)) {
    return relPath === "README.md"
      ? "Root README overview already synthesized via curated website entries and individual linked guides"
      : (relPath === "CHANGELOG.md"
          ? "Raw version-by-version changelog covered cleanly by individual Release Notes & Release History"
          : "Internal repository governance, contributor, or release-publishing workflow");
  }
  if (/^docs\/(DOCUMENTATION_AUDIT|DOCUMENTATION_POLICY|MASTER_FEATURE_REGISTRY|RELEASE_STRATEGY|WEBSITE_|SCREENSHOT_ARCHIVE|AI_ARCHITECTURE|README|V1\.6\.6_KWGT_REFERENCE|RELEASE_NOTES_1\.[345])/.test(relPath)) {
    return "Internal audit, archive/website meta-doc, historical early release note, or raw 404-row table covered by KWGT Builder";
  }
  return "Excluded from public website allowlist (internal or redundant)";
}

function cleanLine(line) {
  return line
    .replace(/!\[[^\]]*\]\([^)]+\)/g, " ")
    .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
    .replace(/<[^>]+>/g, " ")
    .replace(/\*\*|__|`/g, "")
    .replace(/\b(?:docs|app|tools|site)\/[A-Za-z0-9_./\-]+\.[A-Za-z0-9]+\b/g, "the WearCast guide")
    .replace(/\s+/g, " ")
    .trim();
}

function extractSteps(rawSection) {
  const steps = [];
  for (const rawLine of rawSection.split(/\r?\n/)) {
    const t = rawLine.trim();
    const numMatch = t.match(/^\d+\.\s+(.+)$/);
    if (numMatch) {
      const cleaned = cleanLine(numMatch[1]);
      if (cleaned.length >= 12 && cleaned.length <= 220) steps.push(cleaned);
    }
  }
  return steps.slice(0, 7);
}

function cleanMarkdown(raw) {
  const text = raw
    .replace(/```[\s\S]*?```/g, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/!\[[^\]]*\]\([^)]+\)/g, " ")
    .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1");

  const lines = [];
  for (const line of text.split(/\r?\n/)) {
    let t = line.trim();
    if (!t || /^\|?[\s:\-|]+\|?$/.test(t)) continue;
    if (t.startsWith("|") && t.endsWith("|")) {
      const cells = t.slice(1, -1).split("|").map(c => c.trim()).filter(Boolean);
      t = cells.join(" — ");
    }
    t = t
      .replace(/^#+\s+/, "")
      .replace(/^>+\s*/, "")
      .replace(/^[-*+]\s+/, "")
      .replace(/^\d+\.\s+/, "")
      .replace(/\*\*|__|`/g, "")
      .replace(/\b(?:docs|app|tools|site)\/[A-Za-z0-9_./\-]+\.[A-Za-z0-9]+\b/g, "the WearCast guide");
    if (t) lines.push(t);
  }
  return lines.join(" ").replace(/\s+/g, " ").trim();
}

function summarize(cleanText) {
  const sentences = cleanText.split(/(?<=[.!?])\s+/).map(s => s.trim()).filter(Boolean);
  if (!sentences.length) return { summary: cleanText.slice(0, 300), details: "" };
  const picked = [];
  let len = 0;
  for (const s of sentences) {
    if (picked.length && len + s.length > 350) break;
    picked.push(s);
    len += s.length + 1;
    if (picked.length >= 2 && len >= 150) break;
  }
  const summary = picked.join(" ").trim();
  const rest = sentences.slice(picked.length).join(" ").trim();
  let details = rest.length > 680 ? rest.slice(0, 680).replace(/\s+\S*$/, "") : rest;
  if (details && !/[.!?]$/.test(details)) details += ".";
  return { summary, details };
}

function extractKeywords(title, body, maxCount = 12) {
  const counts = new Map();
  const addChunk = (chunk, weight) => {
    const matches = chunk.toLowerCase().match(/[a-z0-9][a-z0-9.+_-]{1,24}/g) || [];
    for (const raw of matches) {
      const tok = raw.replace(/^[._+-]+|[._+-]+$/g, "");
      if (tok.length < 3 || STOPWORDS.has(tok) || /^\d+$/.test(tok)) continue;
      counts.set(tok, (counts.get(tok) || 0) + weight);
    }
  };
  addChunk(title, 3);
  addChunk(body, 1);
  return [...counts.entries()]
    .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
    .slice(0, maxCount)
    .map(([k]) => k);
}

function inferSectionStatus(meta, heading, text) {
  if (meta.status === "planned") return "planned";
  if (/\b(planned|future work|deferred|not yet released|upcoming milestone|later release)\b/i.test(`${heading} ${text.slice(0, 200)}`)) {
    if (meta.rel === "ROADMAP.md" || meta.rel === "docs/DEFERRED_FEATURES.md") return "planned";
  }
  return "released";
}

function parseDocSections(mdText, meta) {
  const entries = [];
  let heading = meta.title;
  let buf = [];
  const usedSlugs = new Set();
  const tutorialUrl = REPO_BLOB_BASE + meta.rel;

  const flush = () => {
    const raw = buf.join("\n").trim();
    if (!raw) return;
    const cleaned = cleanMarkdown(raw);
    if (cleaned.length < 75) return;

    let slug = slugify(heading);
    let n = 2;
    while (usedSlugs.has(slug)) {
      slug = `${slugify(heading)}-${n++}`;
    }
    usedSlugs.add(slug);

    const { summary, details } = summarize(cleaned);
    if (summary.length < 40) return;

    const steps = extractSteps(raw);
    const sectionKind = steps.length >= 2 ? "procedural" : meta.kind;
    const sectionStatus = inferSectionStatus(meta, heading, cleaned);

    entries.push({
      id: `doc.${meta.id}.${slug}`,
      projectId: "wearcast",
      category: meta.category,
      kind: sectionKind,
      status: sectionStatus,
      title: heading,
      summary,
      details,
      steps,
      keywords: extractKeywords(`${meta.title} ${heading}`, `${summary} ${details}`),
      synonyms: [],
      links: [
        { label: `Explore on website`, href: meta.href },
        { label: `Read ${meta.title}`, href: tutorialUrl }
      ],
      followUps: [],
      source: `${meta.title} · ${heading}`,
      sourcePath: meta.rel
    });
  };

  for (const line of mdText.split(/\r?\n/)) {
    const m = line.match(/^#{2,3}\s+(.+?)\s*$/);
    if (m) {
      flush();
      heading = m[1].replace(/[`*_]/g, "").trim();
      buf = [];
    } else {
      buf.push(line);
    }
  }
  flush();
  return entries;
}

function extractFixtureEntries(fixturesJson) {
  const entries = [];
  const addGroup = (arr, prefix, category, href, label) => {
    if (!Array.isArray(arr)) return;
    for (const item of arr) {
      const title = item.title || item.name || item.label || item.id;
      const summary = item.summary || item.output || item.outcome || item.description || "";
      if (!title || String(summary).length < 25) continue;
      const cleanSummary = String(summary).replace(/\s+/g, " ").trim().slice(0, 320);
      entries.push({
        id: `fixture.${prefix}.${slugify(title)}`,
        projectId: "wearcast",
        category,
        kind: "example",
        status: "released",
        title: `Verified Example: ${title}`,
        summary: cleanSummary,
        details: "Verified synthetic Android engine fixture showcased in the WearCast website Verified Demos.",
        steps: [],
        keywords: extractKeywords(title, cleanSummary, 8),
        synonyms: ["verified example", "demo fixture"],
        links: [{ label, href }],
        followUps: ["How do I install WearCast?", "Try the interactive playground"],
        source: "WearCast Website · Verified Engine Fixtures",
        sourcePath: "site/verified-fixtures.json"
      });
    }
  };
  addGroup(fixturesJson.lifestyle, "lifestyle", "lifestyle", "#demos", "Open Lifestyle Demos");
  addGroup(fixturesJson.environmental, "env", "environmental", "#demos", "Open Environmental Demos");
  return entries;
}

function buildCoverageReportMarkdown(manifestPayload, excludedList) {
  const lines = [
    "# WearCast Website AI — Documentation Coverage Report",
    "",
    "**Website:** `https://roshanravan.omg.lol/WearCast/`  ",
    "**Scope:** Website-only knowledge index (`site/concierge/knowledge-index.json`)  ",
    "**Scientific & Public Distribution Audit:** Every indexed document and dataset (`site/verified-fixtures.json` synthetic Android fixtures + public Open-Meteo/NOAA/EPA/EEA/NIOSH/Astronomy Engine references) is verified authorized for public website distribution. Zero private databases, restricted materials, credentials, personal data, or signing materials are included.",
    "",
    "---",
    "",
    "## 1. Summary Metrics (Before vs After Comprehensive Audit)",
    "",
    "| Metric | Before | After |",
    "| --- | ---: | ---: |",
    `| Total Markdown files discovered in repository | 166 | ${manifestPayload.coverage.totalDiscoveredDocs} |`,
    `| Public-safe documentation files indexed | 20 | ${manifestPayload.coverage.eligibleDocsIndexed} |`,
    `| Curated product entries | 20 | ${manifestPayload.curatedEntryCount} |`,
    `| Verified website demo fixture entries | 10 | ${manifestPayload.fixtureEntryCount} |`,
    `| Extracted documentation sections | 101 | ${manifestPayload.docEntryCount} |`,
    `| **Total indexed knowledge entries** | **${PREVIOUS_BASELINE_ENTRIES}** | **${manifestPayload.entryCount}** |`,
    `| Entries with extracted procedural step-by-step lists | 0 | ${manifestPayload.coverage.proceduralEntries} |`,
    `| Planned/deferred entries tagged \`status: "planned"\` | 0 | ${manifestPayload.coverage.plannedEntries} |`,
    `| Index file size (uncompressed JSON) | 137,484 B | ${manifestPayload.indexBytes.toLocaleString("en-US")} B |`,
    `| Excluded repository Markdown files | 146 | ${manifestPayload.coverage.excludedDocsCount} |`,
    "",
    "---",
    "",
    "## 2. Knowledge Coverage by Feature Area",
    "",
    "| Feature Category | Indexed Entries |",
    "| --- | ---: |"
  ];

  for (const [cat, count] of Object.entries(manifestPayload.coverage.byCategory).sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))) {
    lines.push(`| \`${cat}\` | ${count} |`);
  }

  lines.push(
    "",
    "---",
    "",
    `## 3. Successfully Indexed Public Documentation (${manifestPayload.coverage.eligibleDocsIndexed} Files)`,
    "",
    "| File | Title | Category | Status | Sections |",
    "| --- | --- | --- | --- | ---: |"
  );

  for (const src of manifestPayload.sourceInventory.filter(s => s.relPath && !s.relPath.startsWith("site/"))) {
    lines.push(`| \`${src.relPath}\` | ${src.title} | \`${src.category}\` | ${src.status} | ${src.entries} |`);
  }

  lines.push(
    "",
    "---",
    "",
    `## 4. Excluded Files & Reasons (${excludedList.length} Files)`,
    "",
    "Excluded files are intentionally withheld from the public website index to protect internal workflows, signing/distribution drafts, pre-implementation research, QA acceptance logs, and raw archive indexes.",
    ""
  );

  const byReason = new Map();
  for (const item of excludedList) {
    if (!byReason.has(item.reason)) byReason.set(item.reason, []);
    byReason.get(item.reason).push(item.rel);
  }
  lines.push("| Exclusion Category / Reason | File Count | Representative Paths |", "| --- | ---: | --- |");
  for (const [reason, paths] of [...byReason.entries()].sort((a, b) => b[1].length - a[1].length)) {
    const sample = paths.slice(0, 3).map(p => `\`${p}\``).join(", ") + (paths.length > 3 ? ` (+${paths.length - 3} more)` : "");
    lines.push(`| ${reason} | ${paths.length} | ${sample} |`);
  }

  lines.push(
    "",
    "---",
    "",
    "## 5. Identified Gaps & Maintenance Notes",
    "",
    "- **Full 404-field KWGT raw table (`docs/V1.6.6_KWGT_REFERENCE.md`):** Intentionally not dumped as 404 duplicate prose entries because the website already provides an interactive searchable **KWGT Formula Builder** (`#kwgt`) and `docs/KUSTOM_VARIABLE_REFERENCE.md` + `docs/KUSTOM_INTEGRATION_GUIDE.md` cover setup, slots, templates, and troubleshooting.",
    "- **Single-activity dedicated tutorials beyond Cycling & Motorcycling:** WearCast documents all 13 outdoor activities in `docs/activities/README.md` plus dedicated tutorials for Cycling and Motorcycling; future activity-specific guides added under `docs/activities/` can be added directly to `PUBLIC_DOCS_ALLOWLIST`.",
    "- **Automatic Regeneration:** Run `node site/concierge/build_knowledge_index.mjs` (or `--watch` during doc editing, and `--check` in CI/pre-deploy checks) to keep `knowledge-index.json`, `knowledge-manifest.json`, and this report synchronized automatically whenever documentation changes.",
    ""
  );

  return lines.join("\n");
}

function build() {
  const configBuf = readFileSync(CONFIG_FILE);
  const curatedBuf = readFileSync(CURATED_FILE);
  const indexHtmlBuf = readFileSync(INDEX_HTML_FILE);
  const fixturesBuf = readFileSync(FIXTURES_FILE);

  const config = JSON.parse(configBuf.toString("utf8"));
  const curatedRaw = JSON.parse(curatedBuf.toString("utf8"));
  const fixtures = JSON.parse(fixturesBuf.toString("utf8"));

  const curatedEntries = curatedRaw.map(e => ({
    id: e.id,
    projectId: "wearcast",
    category: e.category,
    kind: e.kind || "reference",
    status: e.status || "released",
    title: e.title,
    summary: e.summary,
    details: e.details || "",
    steps: Array.isArray(e.steps) ? e.steps : [],
    keywords: [...new Set((e.keywords || []).map(k => k.toLowerCase()))].sort(),
    synonyms: [...new Set((e.synonyms || []).map(s => s.toLowerCase()))].sort(),
    links: e.links || [],
    followUps: e.followUps || [],
    source: e.source || "WearCast Website",
    sourcePath: "site/concierge/curated-knowledge.json"
  }));

  const docEntries = [];
  const sourceInventory = [
    { sourceId: "website-curated", relPath: "site/concierge/curated-knowledge.json", title: "Curated Website Product Knowledge", category: "curated", status: "released", sha256: sha256(curatedBuf), entries: curatedEntries.length },
    { sourceId: "website-index-html", relPath: "site/index.html", title: "WearCast Website HTML", category: "website", status: "released", sha256: sha256(indexHtmlBuf), entries: 0 }
  ];

  const fixtureEntries = extractFixtureEntries(fixtures);
  sourceInventory.push({
    sourceId: "website-verified-fixtures",
    relPath: "site/verified-fixtures.json",
    title: "WearCast Verified Fixtures",
    category: "demos",
    status: "released",
    sha256: sha256(fixturesBuf),
    entries: fixtureEntries.length
  });

  const allowlistedPaths = new Set();
  for (const meta of PUBLIC_DOCS_ALLOWLIST) {
    allowlistedPaths.add(meta.rel);
    const full = resolve(REPO_ROOT, meta.rel);
    if (!existsSync(full)) {
      throw new Error(`Allowlisted public doc missing: ${meta.rel}`);
    }
    const buf = readFileSync(full);
    const parsed = parseDocSections(buf.toString("utf8"), meta);
    docEntries.push(...parsed);
    sourceInventory.push({
      sourceId: meta.id,
      relPath: meta.rel,
      title: meta.title,
      category: meta.category,
      status: meta.status,
      sha256: sha256(buf),
      entries: parsed.length
    });
  }

  const allEntries = [...curatedEntries, ...fixtureEntries, ...docEntries];
  allEntries.sort((a, b) => {
    const rank = id => (id.startsWith("wc.") ? 0 : id.startsWith("fixture.") ? 1 : 2);
    return rank(a.id) - rank(b.id) || a.id.localeCompare(b.id);
  });

  // Strict validation
  const ids = new Set();
  const errors = [];
  for (const e of allEntries) {
    if (ids.has(e.id)) errors.push(`Duplicate id: ${e.id}`);
    ids.add(e.id);
    if (e.projectId !== "wearcast") errors.push(`Bad projectId on ${e.id}`);
    const blob = `${e.title} ${e.summary} ${e.details} ${(e.steps || []).join(" ")}`;
    for (const rx of FORBIDDEN_PATTERNS) {
      if (rx.test(blob)) errors.push(`Forbidden pattern ${rx} matched in ${e.id}`);
    }
  }
  if (errors.length) {
    throw new Error("Knowledge validation failed:\n  - " + errors.join("\n  - "));
  }

  const allRepoMds = discoverAllRepoMarkdown();
  const excludedList = allRepoMds
    .filter(rel => !allowlistedPaths.has(rel))
    .map(rel => ({ rel, reason: classifyExclusionReason(rel) }));

  const byCategory = {};
  let proceduralEntries = 0;
  let plannedEntries = 0;
  for (const e of allEntries) {
    byCategory[e.category] = (byCategory[e.category] || 0) + 1;
    if ((e.steps && e.steps.length >= 2) || e.kind === "procedural") proceduralEntries++;
    if (e.status === "planned") plannedEntries++;
  }

  // Strip internal sourcePath from browser runtime index so internal file paths never leak to UI
  const runtimeEntries = allEntries.map(({ sourcePath: _omit, ...rest }) => rest);

  const indexPayload = {
    schemaVersion: "2.0.0",
    projectId: "wearcast",
    websiteUrl: config.websiteUrl,
    entries: runtimeEntries
  };

  const indexStr = JSON.stringify(indexPayload) + "\n";
  const manifestPayload = {
    schemaVersion: "2.0.0",
    projectId: "wearcast",
    websiteUrl: config.websiteUrl,
    entryCount: allEntries.length,
    previousBaselineEntryCount: PREVIOUS_BASELINE_ENTRIES,
    curatedEntryCount: curatedEntries.length,
    fixtureEntryCount: fixtureEntries.length,
    docEntryCount: docEntries.length,
    indexBytes: Buffer.byteLength(indexStr, "utf8"),
    configSha256: sha256(configBuf),
    indexSha256: sha256(Buffer.from(indexStr, "utf8")),
    contentFingerprint: sha256(Buffer.concat([configBuf, Buffer.from(indexStr, "utf8")])),
    coverage: {
      totalDiscoveredDocs: allRepoMds.length,
      eligibleDocsIndexed: PUBLIC_DOCS_ALLOWLIST.length,
      excludedDocsCount: excludedList.length,
      proceduralEntries,
      plannedEntries,
      byCategory
    },
    sourceInventory,
    validation: {
      passed: true,
      errorCount: 0,
      duplicateIds: 0,
      forbiddenMatches: 0
    }
  };
  const manifestStr = JSON.stringify(manifestPayload, null, 2) + "\n";
  const coverageStr = buildCoverageReportMarkdown(manifestPayload, excludedList);
  return { indexStr, manifestStr, coverageStr, manifestPayload };
}

function runOnce({ check = false } = {}) {
  const { indexStr, manifestStr, coverageStr, manifestPayload } = build();
  if (check) {
    const drift = [];
    if (!existsSync(OUT_INDEX) || readFileSync(OUT_INDEX, "utf8") !== indexStr) drift.push("knowledge-index.json");
    if (!existsSync(OUT_MANIFEST) || readFileSync(OUT_MANIFEST, "utf8") !== manifestStr) drift.push("knowledge-manifest.json");
    if (!existsSync(OUT_COVERAGE) || readFileSync(OUT_COVERAGE, "utf8") !== coverageStr) drift.push("DOCUMENTATION_COVERAGE_REPORT.md");
    if (drift.length) {
      console.error("Website knowledge check FAILED (drift):", drift.join(", "));
      process.exit(1);
    }
    console.log(
      `Website knowledge check PASSED: ${manifestPayload.entryCount} entries ` +
      `(${manifestPayload.curatedEntryCount} curated + ${manifestPayload.fixtureEntryCount} fixture + ${manifestPayload.docEntryCount} doc sections from ${manifestPayload.coverage.eligibleDocsIndexed} docs), ` +
      `${manifestPayload.indexBytes} bytes, fingerprint ${manifestPayload.contentFingerprint.slice(0, 16)}...`
    );
    return;
  }

  writeFileSync(OUT_INDEX, indexStr, "utf8");
  writeFileSync(OUT_MANIFEST, manifestStr, "utf8");
  writeFileSync(OUT_COVERAGE, coverageStr, "utf8");
  console.log(
    `Built WearCast website knowledge index: ${manifestPayload.entryCount} entries ` +
    `(${manifestPayload.curatedEntryCount} curated + ${manifestPayload.fixtureEntryCount} fixture + ${manifestPayload.docEntryCount} doc sections from ${manifestPayload.coverage.eligibleDocsIndexed}/${manifestPayload.coverage.totalDiscoveredDocs} docs), ` +
    `${manifestPayload.indexBytes} bytes, fingerprint ${manifestPayload.contentFingerprint.slice(0, 16)}...`
  );
}

const isCheck = process.argv.includes("--check");
const isWatch = process.argv.includes("--watch");

if (isWatch) {
  runOnce({ check: false });
  let timer = null;
  const schedule = () => {
    clearTimeout(timer);
    timer = setTimeout(() => {
      try { runOnce({ check: false }); }
      catch (err) { console.error("Rebuild failed:", err.message); }
    }, 300);
  };
  for (const target of [resolve(REPO_ROOT, "docs"), resolve(REPO_ROOT, "PRIVACY.md"), resolve(REPO_ROOT, "ROADMAP.md"), CURATED_FILE, CONFIG_FILE]) {
    if (existsSync(target)) {
      watch(target, { recursive: statSync(target).isDirectory() }, schedule);
    }
  }
  console.log("Watching WearCast public documentation for automatic website knowledge regeneration…");
} else {
  runOnce({ check: isCheck });
}
