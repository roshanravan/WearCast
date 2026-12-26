"use strict";
const get = id => document.getElementById(id);
const repo = "https://github.com/roshanravan/WearCast";
const slide = get("slides");
const viewer = get("viewer");
let visible = [];
let selected = 0;
let viewerShots = [];
let restoreViewerFocus;
const fullImage = shot => "https://raw.githubusercontent.com/roshanravan/WearCast/main/" + shot.original;
const label = value => value.replaceAll("_", " ");
function move(step) {
  const card = slide.querySelector("button");
  if (card) slide.scrollBy({ left: step * (card.offsetWidth + 16) });
}
get("prev").onclick = () => move(-1);
get("next").onclick = () => move(1);
slide.addEventListener("keydown", e => {
  if (e.key === "ArrowLeft" || e.key === "ArrowRight") {
    e.preventDefault();
    move(e.key === "ArrowRight" ? 1 : -1);
  }
});
function show(index, shots = viewerShots, opener) {
  viewerShots = shots;
  selected = (index + shots.length) % shots.length;
  const shot = shots[selected];
  get("full").classList.remove("zoomed");
  get("zoom").setAttribute("aria-pressed", "false");
  get("full").src = shot.description ? fullImage(shot) : shot.preview;
  get("full").alt = shot.title;
  get("original").href = repo + "/blob/main/" + shot.original;
  get("caption").textContent = [shot.title, shot.description, shot.version, shot.description && "Original Android capture"].filter(Boolean).join(" · ");
  if (!viewer.open) {
    restoreViewerFocus = opener;
    viewer.showModal();
    viewer.dispatchEvent(new Event("viewer-open"));
  }
}
get("close").onclick = () => viewer.close();
viewer.addEventListener("close", () => restoreViewerFocus?.focus());
get("zoom").onclick = () => {
  const image = get("full");
  const zoomed = image.classList.toggle("zoomed");
  get("zoom").setAttribute("aria-pressed", String(zoomed));
  image.src = zoomed ? fullImage(viewerShots[selected]) : viewerShots[selected].description ? fullImage(viewerShots[selected]) : viewerShots[selected].preview;
};
get("view-prev").onclick = () => show(selected - 1);
get("view-next").onclick = () => show(selected + 1);
viewer.addEventListener("keydown", e => {
  if (e.key === "ArrowLeft") show(selected - 1);
  if (e.key === "ArrowRight") show(selected + 1);
});
const theme = get("theme");
try { theme.value = localStorage.getItem("wearcast-theme") || ""; } catch {}
document.documentElement.dataset.theme = theme.value;
theme.onchange = () => {
  document.documentElement.dataset.theme = theme.value;
  try { localStorage.setItem("wearcast-theme", theme.value); } catch {}
};
function renderGallery(shots, category) {
  visible = shots.filter(shot => category === "All" || (category === "Latest release" ? shot.latest : category === "Historical releases" ? !shot.latest : shot.category === category));
  slide.replaceChildren(...visible.map((shot, index) => {
    const button = document.createElement("button");
    const image = new Image();
    image.src = shot.preview; image.alt = shot.title; image.loading = "lazy";
    const title = document.createElement("span"); title.textContent = shot.title;
    const version = document.createElement("small"); version.textContent = shot.version;
    button.append(image, title, version); button.onclick = () => show(index, visible, button);
    return button;
  }));
  slide.scrollLeft = 0;
}
function group(field) {
  if (/^(base|middle|outer|lower|footwear|socks|accessories|weather_protection|outfit|equipment|rain_protection|uv_protection)$/.test(field)) return "Clothing";
  if (/^(activity|duration_minutes|precautions|advice_mode|advice_epoch|carry|weather_precautions|clothing_timeline)$/.test(field)) return "Planning";
  return "Weather";
}
function renderFormulas(data) {
  const term = get("search").value.trim().toLowerCase();
  const slot = get("slot").value;
  get("formulas").replaceChildren(...data.filter(field => (field.name + " " + field.label).toLowerCase().includes(term) && (!get("formula-category").value || (field.category || group(field.name)) === get("formula-category").value)).map(field => {
    const li = document.createElement("li"), code = document.createElement("code"), copy = document.createElement("button");
    code.textContent = '$br(wearcast' + slot + ',' + field.name + ')$';
    copy.textContent = "Copy"; copy.setAttribute("aria-label", "Copy " + field.label);
    copy.onclick = async () => {
      try { await navigator.clipboard.writeText(code.textContent); get("copy-status").textContent = "Copied " + field.label + "."; }
      catch { get("copy-status").textContent = "Clipboard unavailable. Select and copy the formula."; }
    };
    const caption = document.createElement("span");
    const example = formulaExamples[field.name];
    caption.append(field.label + (field.unit ? " · " + field.unit : ""), document.createElement("br"), code);
    if (example) {
      const sample = document.createElement("small");
      sample.className = "formula-example";
      sample.textContent = "Example output: " + example;
      caption.append(sample);
    }
    li.append(caption, copy); return li;
  }));
}
const showcase = fetch("showcase.json", {cache: "no-cache"}).then(r => { if (!r.ok) throw Error(r.status); return r.json(); });
showcase.then(({shots, formulas, templates = [], unitPairs = {}, weather, activities, ai, widgets, guides, stats, examples, hero}) => {
  setupHero(hero);
  for (const category of ["Latest release", "Historical releases", "All", ...new Set(shots.map(shot => shot.category))]) {
    const button = document.createElement("button"); button.textContent = category;
    button.setAttribute("aria-pressed", String(category === "Latest release"));
    button.onclick = () => {
      for (const other of get("filters").children) other.setAttribute("aria-pressed", String(other === button));
      renderGallery(shots, category);
    };
    get("filters").append(button);
  }
  renderGallery(shots, "Latest release");
  renderVerifiedExamples(examples, stats);
  const categorySelect = get("formula-category");
  const categoryNames = [...new Set(formulas.map(field => field.category || group(field.name)))];
  for (const name of categoryNames) if (![...categorySelect.options].some(option => option.value === name)) {
    const option = document.createElement("option"); option.textContent = name; categorySelect.append(option);
  }
  get("search").oninput = () => renderFormulas(formulas);
  get("formula-category").onchange = () => renderFormulas(formulas);
  get("slot").onchange = () => { renderFormulas(formulas); updateBuilder(); };
  renderFeatures(weather, activities, ai, widgets, guides);
  setupBuilder(formulas, templates, unitPairs); updateBuilder();
  renderFormulas(formulas);
}).catch(() => { slide.textContent = "The gallery could not load. See the screenshot archive on GitHub."; });
fetch("https://api.github.com/repos/roshanravan/WearCast/releases/latest").then(r => r.ok ? r.json() : null).then(release => {
  if (!release || release.draft || release.prerelease || !/^v\d+\.\d+\.\d+$/.test(release.tag_name)) return;
  const base = repo + "/releases/download/" + release.tag_name + "/";
  const apk = release.assets.find(a => a.browser_download_url === base + "WearCast-" + release.tag_name + ".apk");
  const sum = release.assets.find(a => a.browser_download_url === base + "SHA256SUMS.txt");
  get("version").textContent = release.tag_name + " · " + new Date(release.published_at).toLocaleDateString();
  if (apk) get("apk").href = apk.browser_download_url;
  if (sum) {
    get("checksum").href = sum.browser_download_url;
    showcase.then(({digests}) => {
      const digest = digests[release.tag_name];
      if (!digest) return;
      const target = get("release-digest");
      target.querySelector("code").textContent = digest;
      target.hidden = false;
    }).catch(() => {});
  }
  get("notes").href = repo + "/releases/tag/" + release.tag_name;
}).catch(() => {});

function addRows(id, rows) {
  const list = document.createElement("ul");
  list.className = "registry-list";
  for (const [label, detail] of rows) {
    const li = document.createElement("li");
    const strong = document.createElement("strong");
    strong.textContent = label;
    li.append(strong);
    if (detail) li.append(" · " + detail);
    list.append(li);
  }
  get(id).append(list);
}

const activityNotes = {
  Everyday:"Check upcoming changes and carry a removable layer.",
  Walking:"Review breathable layers and footwear for rain or cold.",
  Cycling:"Review wind exposure, helmet, visibility and gloves.",
  Hiking:"Plan for wind exposure, changing layers and terrain-appropriate footwear.",
  Running:"Account for exertion and check winds, moisture and visibility.",
  Camping:"Compare daytime activity with lower movement and overnight conditions.",
  Fishing:"Review shore or boat exposure, wind and wet-weather preparation.",
  "Winter sports":"Compare insulation, snow protection and activity gear.",
  Golf:"Check wind and rain across a full round and between walking and cart use.",
  "Outdoor work":"Match layering to exertion and review rain, wind and visibility.",
  Photography:"Plan additional comfort layers for stationary or night work.",
  "Outdoor leisure":"Check lower-movement warmth for picnics or spectating.",
  Motorcycling:"Review riding exposure, protective gear, layers and luggage."
};
const formulaExamples = {
  temp_c:"12 (°C)", temp_f:"54 (°F)", feels_c:"9 (°C)", wind_kmh:"14 (km/h)",
  wind_mph:"9 (mph)", rain_chance:"80 (%)", city:"Oslo", base:"Long-sleeve shirt",
  equipment:"Cycling helmet", duration_minutes:"60 (minutes)", activity:"Cycling"
};

function renderFeatures(weather, activities, ai, widgets, guides) {
  addRows("providers", weather);
  addRows("activity-list", activities.map(([name, ...variants]) => [name, variants.join(", ") + ". " + (activityNotes[name] || "")]));
  addRows("widget-list", widgets);
  const modes = {"OpenRouter":"Free-only eligible routes or paid allowed", "Local network HTTPS":"Local only"};
  addRows("ai-providers", ai.map(name => [name, modes[name] || "Paid-allowed routing; provider fees and access vary"]));
  const list = get("guide-list");
  function render() {
    const query = get("guide-search").value.toLowerCase().trim();
    list.replaceChildren();
    for (const [title, route] of guides) {
      if (!(title + " " + route).toLowerCase().includes(query)) continue;
      const item = document.createElement("li");
      const link = document.createElement("a");
      link.textContent = title;
      link.href = repo + "/blob/main/docs/" + route;
      item.append(link);
      list.append(item);
    }
  }
  get("guide-search").oninput = render;
  render();
}

const builderPresets = {
  weather:["city","temp_c","weather_condition"],
  layers:["base","middle","outer","carry"]
};

let allUnitPairs = {};
const fixedTemplateFields = {};
function setupBuilder(formulas, templates, unitPairs) {
  allUnitPairs = unitPairs;
  for (const [index, template] of templates.entries()) {
    const key = "wearcast-" + index;
    builderPresets[key] = template.keys;
    if (template.fixedFields) fixedTemplateFields[key] = template.fixedFields;
    const option = document.createElement("option"); option.value = key;
    option.textContent = template.name + " · " + template.size;
    get("formula-template").append(option);
  }
  for (const field of formulas) {
    const label = document.createElement("label");
    const input = document.createElement("input");
    input.type = "checkbox";
    input.value = field.name;
    input.checked = builderPresets.weather.includes(field.name);
    label.dataset.search = (field.name + " " + field.label + " " + (field.category || group(field.name))).toLowerCase();
    label.append(input, field.label + (field.unit ? " (" + field.unit + ")" : ""));
    get("builder-fields").append(label);
  }
  get("builder-search").oninput = () => {
    const term = get("builder-search").value.trim().toLowerCase();
    for (const label of get("builder-fields").querySelectorAll("label")) label.hidden = !label.dataset.search.includes(term);
  };
  get("builder-fields").onchange = () => { get("formula-template").value = "custom"; updateBuilder(); };
  get("formula-unit").onchange = updateBuilder;
  get("formula-template").onchange = () => {
    const preset = builderPresets[get("formula-template").value];
    if (!preset) return;
    for (const input of get("builder-fields").querySelectorAll("input")) input.checked = preset.includes(input.value);
    updateBuilder();
  };
  get("builder-copy").onclick = () => copyText(get("builder-output").textContent, "copy-status");
}

function updateBuilder() {
  const slot = get("slot").value;
  const unit = get("formula-unit").value;
  const keys = [...get("builder-fields").querySelectorAll("input:checked")].map(input => input.value);
  const fixed = fixedTemplateFields[get("formula-template").value];
  if (fixed) {
    get("builder-output").textContent = fixed.map(field => {
      const namespace = field.namespace || "wearcast" + field.slot;
      const key = unit === "f" ? allUnitPairs[field.key] || field.key : field.key;
      return "$br(" + namespace + "," + key + ")$";
    }).join("\n");
    get("builder-copy").disabled = false;
    return;
  }
  const fields = [...new Set(keys.map(key => {
    if (unit === "f") return allUnitPairs[key] || key.replace(/^([hd][0-9]{2}_(?:temp|high|low))_c$/, "$1_f");
    const metric = Object.keys(allUnitPairs).find(name => allUnitPairs[name] === key);
    return metric || key.replace(/^([hd][0-9]{2}_(?:temp|high|low))_f$/, "$1_c");
  }))];
  get("builder-output").textContent = fields.map(key => "$br(wearcast" + slot + "," + key + ")$").join("\n");
  get("builder-copy").disabled = fields.length === 0;
}

async function copyText(text, status) {
  if (!text) return;
  try { await navigator.clipboard.writeText(text); get(status).textContent = "Copied."; }
  catch { get(status).textContent = "Clipboard unavailable. Select and copy the text."; }
}
get("share").onclick = () => copyText("https://roshanravan.omg.lol/WearCast/", "share-status");

function layers(temp, comfort) {
  const adjusted = temp + (comfort === "Feel Cold" ? -4 : comfort === "Feel Warm" ? 4 : 0);
  return adjusted <= 5 ? "Thermal top · fleece · insulated coat" :
    adjusted <= 17 ? "Long-sleeve top · light midlayer" : "Breathable shirt · light trousers";
}

function renderDemo() {
  const t = Number(get("demo-temp").value);
  const comfort = get("demo-comfort").value, weather = get("demo-weather").value, activity = get("demo-activity").value;
  const carry = {Rain:"Waterproof shell",Wind:"Wind-resistant layer",Snow:"Insulated waterproof footwear",Clear:"Water and sun protection"}[weather];
  const gear = {Cycling:" · helmet and visibility gear",Hiking:" · trail footwear",Walking:" · walking shoes"}[activity] || "";
  const outfit = layers(t, comfort);
  const owned = get("demo-owned").checked;
  get("demo-outfit").textContent = (owned ? "Sample wardrobe: " + outfit.replace("fleece","green fleece").replace("Breathable shirt","cotton tee").replace("Long-sleeve top","navy long sleeve") : outfit) + " · " + carry + gear;
  get("demo-compare").replaceChildren(...["Feel Cold","Normal","Feel Warm"].map(level => {
    const li = document.createElement("li"); li.textContent = level + " — " + layers(t, level); return li;
  }));
  const mode = get("demo-alert").value;
  get("demo-custom").hidden = mode !== "Custom";
  get("demo-notice").textContent = "WearCast Live · " + t + " °C · " + weather +
    (mode === "Minimal" ? "" : "\n" + outfit) +
    ((mode === "Detailed" || (mode === "Custom" && get("demo-carry").checked)) ? "\nCarry: " + carry + gear : "");
  const phone = get("demo-phone"), dashboard = get("demo-dashboard").value;
  phone.dataset.look = get("demo-look").value.toLowerCase();
  const headline = document.createElement("strong");
  headline.textContent = "Home · " + t + " °C · " + weather;
  const body = document.createElement("p");
  body.textContent = "What to Wear Now · " + outfit;
  const nav = document.createElement("div");
  nav.className = "demo-nav " + get("demo-nav").value.toLowerCase();
  nav.textContent = get("demo-nav").value === "Three-dot" ? "⋮ Menu" : "Home · Activities · Wardrobe · Travel";
  phone.replaceChildren(headline, body);
  if (dashboard !== "Minimal") phone.append("Plan Your Day · carry " + carry.toLowerCase());
  if (dashboard === "Comprehensive") phone.append(document.createElement("br"), "Upcoming Forecast · hourly outlook and metrics");
  phone.append(nav);
}
get("playground").addEventListener("input", renderDemo);
renderDemo();

function renderVerifiedExamples(examples, stats) {
  const headings = ["Wear now", "Remove indoors or in cabin", "Add outside or carry", "Environmental advisory and gear"];
  const guideRoot = repo + "/blob/main/docs/";
  function exampleBody(example) {
    const body = document.createElement("div");
    const list = document.createElement("dl");
    const labels = example.format === "comparison" ? ["Fixture", "Actual recommendations"] : example.release === "1.7.0" ? headings : ["Weather", "Actual recommendations"];
    example.cells.slice(1).forEach((value, index) => {
      const term = document.createElement("dt");
      const description = document.createElement("dd");
      term.textContent = labels[index];
      description.textContent = value;
      list.append(term, description);
    });
    const link = document.createElement("a");
    link.href = guideRoot + example.guide;
    link.textContent = "Engine fixture and explanation";
    body.append(list, link);
    return body;
  }

  function mount(selectId, targetId, items, format) {
    const select = get(selectId);
    const target = get(targetId);
    select.replaceChildren();
    for (const [index, example] of items.entries()) {
      const option = document.createElement("option");
      option.value = index;
      option.textContent = example.title;
      select.append(option);
    }
    const render = () => {
      const example = items[Number(select.value)];
      target.replaceChildren(...format(example));
    };
    select.onchange = render;
    render();
  }
  function paragraphs(values) {
    return values.filter(Boolean).map(value => {
      const paragraph = document.createElement("p");
      paragraph.textContent = value;
      return paragraph;
    });
  }
  fetch("verified-fixtures.json", {cache: "no-cache"}).then(response => {
    if (!response.ok) throw Error(response.status);
    return response.json();
  }).then(fixtures => {
    if (fixtures.version !== stats.version) throw Error("Fixture version mismatch");
    mount("lifestyle-example", "lifestyle-output", fixtures.lifestyle, example => {
      const context = example.context;
      const groups = Object.entries(example.groups).map(([placement, clothes]) =>
        placement + ": " + (clothes.join(", ") || "No additional items"));
      return paragraphs([fixtures.weather, example.summary,
        "Exposure: " + label(context.exposure || "unspecified").toLowerCase() +
        " · Indoor climate: " + label(context.indoorClimate || "unspecified").toLowerCase() +
        " · Vehicle climate: " + label(context.vehicleClimate || "unspecified").toLowerCase() +
        " · Prefer removable layers: " + (context.preferRemovable ? "yes" : "no"),
        ...groups, ...example.notes]);
    });
    examples.push(...fixtures.practical);
    filterLibrary();
    const filter = get("environment-scheme");
    const renderEnvironment = () => mount("environment-example", "environment-output",
      fixtures.environment.filter(example => example.scheme.startsWith(filter.value)), example => {
        const lines = paragraphs([
          example.headline, example.scheme + " · " + example.value + " · " + example.category, example.freshness,
          "Dominant pollutant: " + label(example.pollutant), ...example.actions, ...example.limitations,
          example.gear.length ? "Equipment: " + example.gear.join(", ") : "No equipment suggested in this fixture."
        ]);
        if (/^[a-f0-9]{6}$/.test(example.color)) {
          lines[1].style.borderInlineStart = "6px solid #" + example.color;
          lines[1].style.paddingInlineStart = ".65rem";
        }
        return lines;
      });
    filter.onchange = renderEnvironment;
    renderEnvironment();
  }).catch(() => {
    for (const id of ["lifestyle-output", "environment-output"]) {
      get(id).textContent = "Interactive examples are unavailable. See the linked practical examples.";
    }
  });
  const library = get("example-library");
  function filterLibrary() {
    const query = get("example-search").value.trim().toLowerCase();
    const matches = examples.filter(example => example.cells.join(" ").toLowerCase().includes(query));
    library.replaceChildren(...matches.map(example => {
      const details = document.createElement("details");
      const summary = document.createElement("summary");
      summary.textContent = example.cells[0];
      details.append(summary, exampleBody(example));
      return details;
    }));
    if (!matches.length) library.textContent = "No examples match that search.";
  }
  get("example-search").oninput = filterLibrary;
  filterLibrary();
  const statistics = [
    [stats.catalog, "catalog types"], [stats.families, "clothing families"], [stats.fabrics, "fabric references"],
    [stats.aesthetics, "aesthetics"], [stats.moods, "moods"], [stats.palettes, "palettes"],
    [stats.lifestyles, "lifestyle presets"], [stats.sources, "weather choices"], [stats.activities, "activities"],
    [stats.widgets, "native widgets"], [stats.variables, "KWGT variables"], [stats.templates, "KWGT templates"]
  ];
  get("registry-summary").replaceChildren(...statistics.map(([value, name]) => {
    const item = document.createElement("li");
    item.textContent = value + " " + name;
    return item;
  }));
}

// Two-layer frame transitions and single-phone mobile selection follow the
// MineralAtlas hero architecture. WearCast changes all three frames as one group.
function setupHero(groups) {
  const root = get("hero-showcase");
  const phones = [...root.querySelectorAll(".hero-phone")];
  const motion = matchMedia("(prefers-reduced-motion: reduce)");
  const interval = 7000;
  const cache = new Map();
  let paused = motion.matches;
  let current = 0;
  let requested = 0;
  let activeLayer = 0;
  let timer;
  let revision = 0;

  function preload(index) {
    return Promise.all(groups[index].screens.map(({preview}) => {
      if (!cache.has(preview)) {
        const image = new Image();
        image.src = preview;
        cache.set(preview, image.decode().catch(error => {
          cache.delete(preview);
          throw error;
        }));
      }
      return cache.get(preview);
    }));
  }

  function schedule() {
    clearTimeout(timer);
    const stopped = paused || document.hidden || viewer.open || root.querySelector(".hero-frame:focus-visible");
    root.classList.toggle("hero-paused", Boolean(stopped));
    if (!stopped) timer = setTimeout(() => change(1, false), interval);
  }

  async function change(delta, manual) {
    clearTimeout(timer);
    requested = (requested + delta + groups.length) % groups.length;
    const sequence = ++revision;
    try {
      await preload(requested);
      if (sequence !== revision) return;
      if (viewer.open || (!manual && (paused || document.hidden || root.querySelector(".hero-frame:focus-visible")))) {
        requested = current;
        schedule();
        return;
      }
      const group = groups[requested];
      const nextLayer = 1 - activeLayer;
      phones.forEach((phone, index) => {
        const shot = group.screens[index];
        const layers = phone.querySelectorAll(".hero-screen img");
        const frame = phone.querySelector(".hero-frame");
        layers[nextLayer].src = shot.preview;
        layers[nextLayer].classList.add("hero-visible");
        layers[activeLayer].classList.remove("hero-visible");
        frame.href = repo + "/blob/main/" + shot.original;
        frame.setAttribute("aria-label", "Enlarge " + shot.title);
        phone.querySelector("strong").textContent = shot.title;
        phone.querySelector("figcaption span").textContent = shot.description;
      });
      current = requested;
      activeLayer = nextLayer;
      const indicator = document.createElement("span");
      indicator.textContent = (current + 1) + " / " + groups.length;
      get("hero-group").replaceChildren(group.title + " ", indicator);
      if (manual) get("hero-status").textContent = group.title + ", group " + (current + 1) + " of " + groups.length;
      preload((current + 1) % groups.length).catch(() => {});
    } catch {
      if (sequence !== revision) return;
      requested = current;
      if (manual) get("hero-status").textContent = "That screenshot group could not load.";
    }
    schedule();
  }

  phones.forEach((phone, index) => {
    const frame = phone.querySelector(".hero-frame");
    frame.querySelector("img").classList.add("hero-visible");
    frame.addEventListener("click", event => {
      event.preventDefault();
      show(index, groups[current].screens, frame);
    });
  });
  const slotButtons = [...root.querySelectorAll("[data-hero-slot]")];
  slotButtons.forEach(button => button.addEventListener("click", () => {
    root.dataset.phone = button.dataset.heroSlot;
    slotButtons.forEach(slot => slot.setAttribute("aria-pressed", String(slot === button)));
  }));
  function updatePause() {
    get("hero-toggle").textContent = paused ? "Resume showcase" : "Pause showcase";
    schedule();
  }
  get("hero-toggle").onclick = () => { paused = !paused; updatePause(); };
  get("hero-prev").onclick = () => change(-1, true);
  get("hero-next").onclick = () => change(1, true);
  root.addEventListener("focusin", schedule);
  root.addEventListener("focusout", () => queueMicrotask(schedule));
  viewer.addEventListener("viewer-open", schedule);
  viewer.addEventListener("close", schedule);
  document.addEventListener("visibilitychange", schedule);
  motion.addEventListener("change", event => { paused = event.matches; updatePause(); });
  get("hero-controls").hidden = false;
  const prime = () => { if (!paused && !document.hidden) setTimeout(() => preload(1).catch(() => {}), 800); };
  if (document.readyState === "complete") prime();
  else window.addEventListener("load", prime, {once: true});
  updatePause();
}
