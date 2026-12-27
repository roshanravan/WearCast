/**
 * WearCast Website AI Concierge — Lightweight, Accessible Floating Chat Widget.
 * Lazy-loads assistant-config.json & knowledge-index.json only when opened.
 * Never auto-opens; never interferes with existing website navigation or demos.
 */

import { WearCastWebsiteRag } from "./concierge-rag.mjs";
import { createConciergeAdapter } from "./concierge-adapter.mjs";

const BASE_URL = new URL("./", import.meta.url);
const MAX_SESSION_TURNS = 24;

function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (v === undefined || v === null || v === false) continue;
    if (k === "className") node.className = v;
    else if (k === "textContent") node.textContent = v;
    else if (k.startsWith("on") && typeof v === "function") node.addEventListener(k.slice(2).toLowerCase(), v);
    else node.setAttribute(k, String(v));
  }
  for (const child of Array.isArray(children) ? children : [children]) {
    if (child === undefined || child === null) continue;
    node.append(typeof child === "string" ? document.createTextNode(child) : child);
  }
  return node;
}

function buildIconSvg() {
  const ns = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(ns, "svg");
  svg.setAttribute("viewBox", "0 0 24 24");
  svg.setAttribute("fill", "none");
  svg.setAttribute("aria-hidden", "true");
  const p1 = document.createElementNS(ns, "path");
  p1.setAttribute("d", "M5 17.5V7a3 3 0 0 1 3-3h8a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3H9.2L5 19.5v-2Z");
  p1.setAttribute("stroke", "currentColor");
  p1.setAttribute("stroke-width", "1.8");
  p1.setAttribute("stroke-linecap", "round");
  p1.setAttribute("stroke-linejoin", "round");
  const p2 = document.createElementNS(ns, "path");
  p2.setAttribute("d", "M12 7.2l.85 2.05L14.9 10.1l-2.05.85L12 13l-.85-2.05-2.05-.85 2.05-.85L12 7.2Z");
  p2.setAttribute("stroke", "currentColor");
  p2.setAttribute("stroke-width", "1.5");
  p2.setAttribute("stroke-linecap", "round");
  p2.setAttribute("stroke-linejoin", "round");
  svg.append(p1, p2);
  return svg;
}

function detectCurrentSection() {
  if (location.hash && location.hash.length > 1) return location.hash.slice(1);
  const sections = [...document.querySelectorAll("main section[id]")];
  const midpoint = window.scrollY + window.innerHeight * 0.35;
  let current = "";
  for (const sec of sections) {
    if (sec.offsetTop <= midpoint) current = sec.id;
  }
  return current;
}

function initWearCastConcierge() {
  if (document.getElementById("wearcast-ai-toggle")) return;

  let loaded = null;
  let loadPromise = null;
  let busy = false;
  const turns = [];

  const statusLive = el("span", { className: "wc-ai-sr", role: "status", "aria-live": "polite" });

  const toggleBtn = el(
    "button",
    {
      id: "wearcast-ai-toggle",
      type: "button",
      "aria-expanded": "false",
      "aria-controls": "wearcast-ai-drawer",
      "aria-label": "Open WearCast AI website assistant"
    },
    [buildIconSvg(), el("span", { textContent: "WearCast AI" })]
  );

  const titleEl = el("h2", { id: "wearcast-ai-title", className: "wc-ai-title", textContent: "WearCast AI" });
  const modeBadgeEl = el("span", { className: "wc-ai-mode-badge", textContent: "Offline Verified" });
  const subtitleEl = el("p", { className: "wc-ai-subtitle" }, ["Website Product Specialist · ", modeBadgeEl]);
  const noticeEl = el("p", {
    className: "wc-ai-notice",
    textContent: "Offline-ready answers from verified WearCast guides · Does not access your personal weather or location."
  });

  const clearBtn = el("button", {
    type: "button",
    className: "wc-ai-icon-btn",
    textContent: "Clear",
    "aria-label": "Clear conversation",
    hidden: true,
    onClick: () => {
      turns.length = 0;
      renderMessages();
      announce("Conversation cleared.");
      inputEl.focus();
    }
  });

  const minimizeBtn = el("button", {
    type: "button",
    className: "wc-ai-icon-btn",
    textContent: "−",
    "aria-label": "Minimize WearCast AI",
    title: "Minimize",
    onClick: () => closeDrawer()
  });

  const closeBtn = el("button", {
    type: "button",
    className: "wc-ai-icon-btn",
    textContent: "✕",
    "aria-label": "Close WearCast AI",
    title: "Close",
    onClick: () => closeDrawer()
  });

  const headerEl = el("div", { className: "wc-ai-header" }, [
    el("div", { className: "wc-ai-brand" }, [
      el("span", { className: "wc-ai-avatar", "aria-hidden": "true" }, [
        el("img", { src: "assets/icon.svg", alt: "", width: 22, height: 22 })
      ]),
      el("div", {}, [titleEl, subtitleEl])
    ]),
    el("div", { className: "wc-ai-header-actions" }, [clearBtn, minimizeBtn, closeBtn])
  ]);

  const messagesEl = el("div", {
    className: "wc-ai-messages",
    role: "log",
    "aria-live": "polite",
    "aria-relevant": "additions"
  });

  const inputEl = el("input", {
    type: "text",
    className: "wc-ai-input",
    placeholder: "Ask about WearCast features, AQI, KWGT, install…",
    "aria-label": "Ask WearCast AI a question",
    maxlength: "320",
    autocomplete: "off"
  });

  const sendBtn = el("button", {
    type: "submit",
    className: "wc-ai-send",
    textContent: "Send"
  });

  const formEl = el(
    "form",
    {
      className: "wc-ai-form",
      onSubmit: e => {
        e.preventDefault();
        submitQuestion(inputEl.value);
      }
    },
    [inputEl, sendBtn]
  );

  const drawerEl = el(
    "section",
    {
      id: "wearcast-ai-drawer",
      role: "dialog",
      "aria-modal": "false",
      "aria-labelledby": "wearcast-ai-title",
      hidden: true
    },
    [headerEl, noticeEl, messagesEl, formEl, statusLive]
  );

  function announce(msg) {
    statusLive.textContent = "";
    requestAnimationFrame(() => {
      statusLive.textContent = msg;
    });
  }

  async function ensureLoaded() {
    if (loaded) return loaded;
    if (!loadPromise) {
      loadPromise = (async () => {
        const [cfgRes, idxRes] = await Promise.all([
          fetch(new URL("assistant-config.json", BASE_URL)),
          fetch(new URL("knowledge-index.json", BASE_URL))
        ]);
        if (!cfgRes.ok || !idxRes.ok) {
          throw new Error("Could not load WearCast AI knowledge assets.");
        }
        const [config, indexData] = await Promise.all([cfgRes.json(), idxRes.json()]);
        const rag = new WearCastWebsiteRag(config, indexData);
        const adapter = createConciergeAdapter({ config, rag });
        loaded = { config, rag, adapter };
        if (config.offlineNotice) noticeEl.textContent = config.offlineNotice;
        modeBadgeEl.textContent = adapter.isHostedEnabled() ? "Cloudflare AI · Grounded" : "Offline Verified";
        return loaded;
      })();
    }
    return loadPromise;
  }

  function renderMessages() {
    clearBtn.hidden = turns.length === 0;
    messagesEl.replaceChildren();

    if (!turns.length) {
      const cfg = loaded?.config;
      const greeting = cfg?.greeting || "Ask WearCast AI about WearCast for Android, verified demos, KWGT formulas, privacy, or downloads.";
      const starters = cfg?.starterQuestions || [
        "What is WearCast and how does it work?",
        "How do I install WearCast and verify the SHA-256?",
        "How do Lifestyle & Environmental Intelligence and AQI work?",
        "How do native widgets and KWGT Studio work?"
      ];
      const welcome = el("div", { className: "wc-ai-welcome" }, [
        el("p", { textContent: greeting }),
        el(
          "div",
          { className: "wc-ai-starters" },
          starters.slice(0, 4).map(q =>
            el("button", {
              type: "button",
              className: "wc-ai-starter-btn",
              textContent: q,
              onClick: () => submitQuestion(q)
            })
          )
        )
      ]);
      messagesEl.append(welcome);
      return;
    }

    for (const turn of turns) {
      if (turn.role === "user") {
        messagesEl.append(
          el("div", { className: "wc-ai-turn" }, [
            el("div", { className: "wc-ai-turn-user", textContent: turn.text })
          ])
        );
        continue;
      }

      const resp = turn.response || {};
      const card = el("div", { className: "wc-ai-turn wc-ai-turn-assistant" });
      card.append(el("p", { textContent: turn.text }));

      if (resp.fallbackNote) {
        card.append(el("p", { className: "wc-ai-meta", textContent: resp.fallbackNote }));
      }

      const hasSteps = Array.isArray(resp.steps) && resp.steps.length > 0;
      if (resp.details || hasSteps) {
        const detailsBox = el("div", { className: "wc-ai-details", hidden: true });
        if (resp.details) {
          for (const para of String(resp.details).split(/\n\n+/)) {
            if (para.trim()) detailsBox.append(el("p", { textContent: para.trim() }));
          }
        }
        if (hasSteps) {
          detailsBox.append(
            el(
              "ol",
              { className: "wc-ai-steps" },
              resp.steps.map(step => el("li", { textContent: step }))
            )
          );
        }
        const toggleLabel = hasSteps && !resp.details ? "Show steps" : "Show details";
        const hideLabel = hasSteps && !resp.details ? "Hide steps" : "Hide details";
        const toggleDetails = el("button", {
          type: "button",
          className: "wc-ai-tool-btn",
          textContent: toggleLabel,
          "aria-expanded": "false",
          onClick: () => {
            const nextHidden = !detailsBox.hidden;
            detailsBox.hidden = nextHidden;
            toggleDetails.textContent = nextHidden ? toggleLabel : hideLabel;
            toggleDetails.setAttribute("aria-expanded", String(!nextHidden));
          }
        });
        card.append(el("div", { className: "wc-ai-tools" }, [toggleDetails]), detailsBox);
      }

      if (Array.isArray(resp.links) && resp.links.length) {
        card.append(
          el(
            "div",
            { className: "wc-ai-links" },
            resp.links.map(link => {
              const isExternal = link.href.startsWith("https://");
              return el("a", {
                className: "wc-ai-link",
                href: link.href,
                textContent: link.label,
                target: isExternal ? "_blank" : undefined,
                rel: isExternal ? "noopener noreferrer" : undefined,
                onClick: e => {
                  if (link.href.startsWith("#")) {
                    const target = document.querySelector(link.href);
                    if (target) {
                      e.preventDefault();
                      target.scrollIntoView({ behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth" });
                      history.replaceState(null, "", link.href);
                      if (window.innerWidth <= 600) closeDrawer();
                    }
                  }
                }
              });
            })
          )
        );
      }

      const copyBtn = el("button", {
        type: "button",
        className: "wc-ai-tool-btn",
        textContent: "Copy answer",
        onClick: async () => {
          try {
            await navigator.clipboard.writeText(turn.text);
            copyBtn.textContent = "Copied";
            announce("Answer copied to clipboard.");
            setTimeout(() => { copyBtn.textContent = "Copy answer"; }, 1800);
          } catch {
            announce("Clipboard unavailable.");
          }
        }
      });

      const metaLine = resp.source ? `Source: ${resp.source}` : "";
      card.append(
        el("div", { className: "wc-ai-tools" }, [
          copyBtn,
          metaLine ? el("span", { className: "wc-ai-meta", textContent: metaLine }) : null
        ])
      );

      if (Array.isArray(resp.followUps) && resp.followUps.length) {
        card.append(
          el(
            "div",
            { className: "wc-ai-followups" },
            resp.followUps.slice(0, 3).map(q =>
              el("button", {
                type: "button",
                className: "wc-ai-chip",
                textContent: q,
                onClick: () => submitQuestion(q)
              })
            )
          )
        );
      }

      messagesEl.append(card);
    }

    if (busy) {
      messagesEl.append(
        el("div", { className: "wc-ai-typing", role: "status" }, [
          el("span", { className: "wc-ai-dot" }),
          el("span", { className: "wc-ai-dot" }),
          el("span", { className: "wc-ai-dot" }),
          el("span", { textContent: "Checking verified WearCast knowledge…" })
        ])
      );
    }

    messagesEl.scrollTop = messagesEl.scrollHeight;
  }

  async function submitQuestion(raw) {
    const q = String(raw || "").trim();
    if (!q || busy) return;
    busy = true;
    sendBtn.disabled = true;
    inputEl.value = "";

    const lastAssistant = [...turns].reverse().find(t => t.role === "assistant")?.response || null;
    const historySnapshot = turns.slice(-6).map(t => ({ role: t.role, text: t.text }));
    turns.push({ role: "user", text: q });
    if (turns.length > MAX_SESSION_TURNS * 2) turns.splice(0, turns.length - MAX_SESSION_TURNS * 2);
    renderMessages();

    try {
      const { adapter } = await ensureLoaded();
      const response = await adapter.ask(q, {
        currentSection: detectCurrentSection(),
        lastResponse: lastAssistant,
        history: historySnapshot
      });
      turns.push({ role: "assistant", text: response.answer, response });
    } catch {
      turns.push({
        role: "assistant",
        text: "WearCast AI couldn't load its local knowledge index right now. You can still browse Documentation and FAQ directly on this page.",
        response: {
          confidence: "low",
          source: "WearCast Website",
          links: [
            { label: "Documentation", href: "#docs" },
            { label: "FAQ", href: "#help" }
          ]
        }
      });
    } finally {
      busy = false;
      sendBtn.disabled = false;
      renderMessages();
      inputEl.focus();
    }
  }

  async function openDrawer() {
    drawerEl.hidden = false;
    toggleBtn.setAttribute("aria-expanded", "true");
    toggleBtn.setAttribute("aria-label", "Close WearCast AI website assistant");
    try {
      await ensureLoaded();
    } catch {
      // Render fallback welcome even if fetch fails
    }
    renderMessages();
    inputEl.focus();
  }

  function closeDrawer() {
    if (drawerEl.hidden) return;
    drawerEl.hidden = true;
    toggleBtn.setAttribute("aria-expanded", "false");
    toggleBtn.setAttribute("aria-label", "Open WearCast AI website assistant");
    toggleBtn.focus();
  }

  toggleBtn.addEventListener("click", () => {
    if (drawerEl.hidden) openDrawer();
    else closeDrawer();
  });

  // Keyboard accessibility: Escape dismissal and Tab focus management inside the open drawer
  drawerEl.addEventListener("keydown", e => {
    if (e.key === "Escape") {
      e.preventDefault();
      closeDrawer();
      return;
    }
    if (e.key === "Tab") {
      const focusable = [...drawerEl.querySelectorAll('button:not([disabled]):not([hidden]), a[href], input:not([disabled])')]
        .filter(el => el.offsetParent !== null);
      if (!focusable.length) return;
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault();
        last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first.focus();
      }
    }
  });

  document.body.append(toggleBtn, drawerEl);
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", initWearCastConcierge, { once: true });
} else {
  initWearCastConcierge();
}
