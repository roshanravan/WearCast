"use strict";
const get = id => document.getElementById(id);
const repo = "https://github.com/roshanravan/WearCast";
const slide = get("slides");
const viewer = get("viewer");
let visible = [];
let selected = 0;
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
function show(index) {
  selected = (index + visible.length) % visible.length;
  const shot = visible[selected];
  get("full").src = shot.preview;
  get("full").alt = shot.title;
  get("original").href = repo + "/blob/main/" + shot.original;
  get("caption").textContent = shot.title + " · " + shot.version;
  if (!viewer.open) viewer.showModal();
}
get("close").onclick = () => viewer.close();
get("view-prev").onclick = () => show(selected - 1);
get("view-next").onclick = () => show(selected + 1);
viewer.addEventListener("keydown", e => {
  if (e.key === "ArrowLeft") show(selected - 1);
  if (e.key === "ArrowRight") show(selected + 1);
});
const dark = () => matchMedia("(prefers-color-scheme: dark)").matches;
try { document.documentElement.dataset.theme = localStorage.getItem("wearcast-theme") || ""; } catch {}
get("theme").onclick = () => {
  const current = document.documentElement.dataset.theme || (dark() ? "dark" : "light");
  const next = current === "dark" ? "light" : "dark";
  document.documentElement.dataset.theme = next;
  try { localStorage.setItem("wearcast-theme", next); } catch {}
};
function renderGallery(shots, category) {
  visible = shots.filter(shot => category === "All" || shot.category === category);
  slide.replaceChildren(...visible.map((shot, index) => {
    const button = document.createElement("button");
    const image = new Image();
    image.src = shot.preview; image.alt = shot.title; image.loading = "lazy";
    const title = document.createElement("span"); title.textContent = shot.title;
    const version = document.createElement("small"); version.textContent = shot.version;
    button.append(image, title, version); button.onclick = () => show(index);
    return button;
  }));
  slide.scrollLeft = 0;
}
function renderFormulas(data) {
  const term = get("search").value.trim().toLowerCase();
  const slot = get("slot").value;
  get("formulas").replaceChildren(...data.filter(field => (field.name + " " + field.label).toLowerCase().includes(term)).map(field => {
    const li = document.createElement("li"), code = document.createElement("code"), copy = document.createElement("button");
    code.textContent = '$br(wearcast' + slot + ',' + field.name + ')$';
    copy.textContent = "Copy"; copy.setAttribute("aria-label", "Copy " + field.label);
    copy.onclick = async () => {
      try { await navigator.clipboard.writeText(code.textContent); get("copy-status").textContent = "Copied " + field.label + "."; }
      catch { get("copy-status").textContent = "Clipboard unavailable. Select and copy the formula."; }
    };
    const caption = document.createElement("span");
    caption.append(field.label, document.createElement("br"), code);
    li.append(caption, copy); return li;
  }));
}
const showcase = fetch("showcase.json").then(r => { if (!r.ok) throw Error(r.status); return r.json(); });
showcase.then(({shots, formulas}) => {
  for (const category of ["All", ...new Set(shots.map(shot => shot.category))]) {
    const button = document.createElement("button"); button.textContent = category;
    button.setAttribute("aria-pressed", String(category === "All"));
    button.onclick = () => {
      for (const other of get("filters").children) other.setAttribute("aria-pressed", String(other === button));
      renderGallery(shots, category);
    };
    get("filters").append(button);
  }
  renderGallery(shots, "All");
  get("search").oninput = () => renderFormulas(formulas); get("slot").onchange = () => renderFormulas(formulas);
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
