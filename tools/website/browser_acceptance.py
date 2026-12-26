import argparse
import json
import statistics
from pathlib import Path
from urllib.parse import urljoin, urlsplit

from playwright.sync_api import sync_playwright


def audit(browser, url, output, phase, local_dir=None):
    observations = []
    for width in (360, 390, 768, 1024, 1440, 1920):
        context = browser.new_context(viewport={"width": width, "height": 900},
                                      permissions=["clipboard-read", "clipboard-write"], reduced_motion="reduce")
        if local_dir:
            def serve(route):
                relative = urlsplit(route.request.url).path.lstrip("/") or "index.html"
                path = local_dir / relative
                if path.is_file():
                    route.fulfill(path=path)
                else:
                    route.fulfill(status=404, body="Missing generated asset")
            context.route("https://wearcast-preview.test/**", serve)
            context.route("https://api.github.com/**", lambda route: route.abort())
        page = context.new_page()
        errors = []
        page.on("pageerror", lambda error: errors.append(str(error)))
        response = page.goto(url, wait_until="load")
        assert response.status == 200
        page.locator("#slides button").first.wait_for()
        assert page.evaluate("document.documentElement.scrollWidth <= innerWidth"), width
        assert page.locator("h1").count() == 1
        assert not page.locator("img:not([alt])").count()
        assert page.evaluate("""() => {
          const anchors = [...document.querySelectorAll('[id]')].map(node => node.id);
          return new Set(anchors).size === anchors.length &&
            [...document.querySelectorAll('a[href^="#"]')].every(link => document.querySelector(link.hash));
        }""")
        timing = page.evaluate("""() => {
          const nav = performance.getEntriesByType('navigation')[0];
          const paint = performance.getEntriesByName('first-contentful-paint')[0];
          const sizes = performance.getEntriesByType('resource')
            .filter(r => ['script', 'link', 'css', 'img'].includes(r.initiatorType))
            .reduce((sum, r) => sum + r.transferSize, nav.transferSize);
          return {fcpMs: paint?.startTime ?? null, loadMs: nav.loadEventEnd, transferredBytes: sizes};
        }""")
        if phase != "before":
            page.wait_for_function("document.querySelectorAll('#lifestyle-example option').length === 10")
            assert page.locator("header nav a").evaluate_all("(nodes) => nodes.every(a => a.getBoundingClientRect().height >= 44)")
            for theme in ("dark", "amoled", "light", ""):
                page.locator("#theme").select_option(theme)
                assert page.locator("html").get_attribute("data-theme") == theme
                assert page.evaluate("document.documentElement.scrollWidth <= innerWidth")
            assert page.locator("#apk").get_attribute("href").endswith("/v1.7.0/WearCast-v1.7.0.apk")
            assert page.locator("#checksum").get_attribute("href").endswith("/v1.7.0/SHA256SUMS.txt")
            assert page.locator("#environment-example option").count() == 12
            page.locator("#environment-scheme").select_option("European")
            assert page.locator("#environment-example option").count() == 1
            page.locator("#environment-scheme").select_option("")
            assert page.locator("#slides button").count() >= 11
            page.get_by_role("button", name="Historical releases", exact=True).click()
            assert page.locator("#slides button").count() == 43
            page.get_by_role("button", name="Latest release", exact=True).click()
            first = page.locator("#slides button").first
            first.focus()
            page.keyboard.press("Enter")
            assert page.locator("#viewer").evaluate("(node) => node.open")
            caption = page.locator("#caption").inner_text()
            page.keyboard.press("ArrowRight")
            assert page.locator("#caption").inner_text() != caption
            page.keyboard.press("Escape")
            assert not page.locator("#viewer").evaluate("(node) => node.open")
            assert first.evaluate("(node) => node === document.activeElement")
            page.locator("#lifestyle-example").select_option(label="Mostly driving")
            assert "Carry or pack" in page.locator("#lifestyle-output").inner_text()
            page.locator("#environment-example").select_option(label="Verified PM2.5")
            assert "NIOSH-approved N95" in page.locator("#environment-output").inner_text()
            page.locator("#environment-example").select_option(label="Ozone")
            assert "do NOT filter gases" in page.locator("#environment-output").inner_text()
            page.locator("#environment-example").select_option(label="European AQI")
            assert "EU AQI 72" in page.locator("#environment-output").inner_text()
            page.locator("#example-search").fill("goth")
            assert page.locator("#example-library details").count() >= 1
            page.locator("#example-search").fill("")
            page.locator("#slot").select_option("3")
            page.locator("#search").fill("env_aqi_scheme")
            assert page.locator("#formulas li").count() == 1
            page.locator("#formulas button").click()
            assert page.evaluate("navigator.clipboard.readText()") == "$br(wearcast3,env_aqi_scheme)$"
            assert page.locator("#formula-template option").count() >= 33
            page.locator("#slot").select_option("1")
            page.locator("#search").fill("")
        assert not errors, errors
        observations.append({"width": width, **timing})
        if width in (390, 1440):
            page.evaluate("window.scrollTo(0, 0)")
            page.screenshot(path=output / f"{phase}-{width}.png", animations="disabled")
            if phase != "before":
                page.locator("#demos").scroll_into_view_if_needed()
                page.screenshot(path=output / f"{phase}-demos-{width}.png", animations="disabled")
        context.close()
    if phase != "before":
        manifest = (json.loads((local_dir / "showcase.json").read_text(encoding="utf-8")) if local_dir
                    else browser.new_context().request.get(urljoin(url, "showcase.json")).json())
        assert len(manifest["shots"]) >= 54
        assert len(manifest["formulas"]) == 404
        assert len(manifest["templates"]) == 33
        assert len(manifest["widgets"]) == 19
    return observations


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("url")
    parser.add_argument("output", type=Path)
    parser.add_argument("phase")
    parser.add_argument("--local-dir", type=Path)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(channel="chrome")
        observations = audit(browser, args.url, args.output, args.phase, args.local_dir)
        browser.close()
    payload = {"url": args.url, "phase": args.phase, "observations": observations,
               "medianLoadMs": statistics.median(row["loadMs"] for row in observations)}
    (args.output / f"{args.phase}.json").write_text(json.dumps(payload, indent=2), encoding="utf-8")
    print(json.dumps(payload))


if __name__ == "__main__":
    main()
