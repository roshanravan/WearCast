"""Chrome acceptance for the WearCast device showcase."""
import argparse
import json
from pathlib import Path
from urllib.parse import urlsplit

from playwright.sync_api import sync_playwright


def verify(context, url, output, local):
    if local:
        def serve(route):
            relative = urlsplit(route.request.url).path.lstrip("/") or "index.html"
            route.fulfill(path=local / relative)
        context.route("https://wearcast-preview.test/**", serve)

    page = context.new_page()
    errors = []
    page.on("pageerror", lambda error: errors.append(str(error)))
    requests = []
    page.on("request", lambda request: requests.append(request.url))
    page.goto(url, wait_until="load")
    page.locator("#hero-toggle").wait_for()
    assert not any("raw.githubusercontent.com" in item for item in requests)
    timing = page.evaluate("""() => {
        const nav = performance.getEntriesByType('navigation')[0];
        return {load: nav.loadEventEnd, firstPaint: performance.getEntriesByName('first-contentful-paint')[0]?.startTime};
    }""")
    manifest = page.evaluate("fetch('showcase.json').then(response => response.json())")
    assert len(manifest["hero"]) == 6

    for width in (360, 390, 768, 1024, 1440, 1920):
        page.set_viewport_size({"width": width, "height": 950})
        assert page.evaluate("document.documentElement.scrollWidth <= innerWidth")
        assert page.locator(".hero-frame:visible").count() == (1 if width <= 620 else 3)
        if width > 620:
            left, center, right = [page.locator(f'[data-slot="{slot}"] .hero-frame').bounding_box()
                                   for slot in ("left", "center", "right")]
            assert center["width"] > left["width"] and center["width"] > right["width"]
            assert left["x"] + left["width"] > center["x"]
            assert center["x"] + center["width"] > right["x"]
        else:
            page.locator('[data-hero-slot="left"]').click()
            assert page.locator('[data-slot="left"] .hero-frame').is_visible()
            page.locator('[data-hero-slot="center"]').click()
        if width in (390, 1440):
            page.evaluate("window.scrollTo(0, 0)")
            page.screenshot(path=output / f"after-{width}.png", animations="disabled")

    page.emulate_media(reduced_motion="reduce")
    assert page.locator("#hero-toggle").inner_text() == "Resume showcase"
    assert page.locator(".hero-screen img").first.evaluate("(img) => getComputedStyle(img).transitionDuration") == "0s"
    for index, group in enumerate(manifest["hero"]):
        page.wait_for_function("(title) => document.querySelector('#hero-group').textContent.startsWith(title)", arg=group["title"])
        assert page.locator(".hero-phone strong").all_text_contents() == [shot["title"] for shot in group["screens"]]
        for n, shot in enumerate(group["screens"]):
            assert page.locator(".hero-screen .hero-visible").nth(n).get_attribute("src") == shot["preview"]
        page.locator("#hero-next").click()
    page.wait_for_function("document.querySelector('#hero-group').textContent.startsWith('Core Intelligence')")
    page.locator("#hero-prev").click()
    page.wait_for_function("document.querySelector('#hero-group').textContent.startsWith('Widgets')")
    frame = page.locator('[data-slot="center"] .hero-frame')
    frame.focus()
    page.keyboard.press("Enter")
    assert page.locator("#viewer").evaluate("(viewer) => viewer.open")
    assert "KWGT Formula Builder" in page.locator("#caption").inner_text()
    assert "v1.6.0" in page.locator("#caption").inner_text()
    page.wait_for_function("document.querySelector('#full').naturalWidth > 540")
    page.keyboard.press("ArrowRight")
    assert "Appearance and typography" in page.locator("#caption").inner_text()
    page.keyboard.press("Escape")
    assert frame.evaluate("(element) => document.activeElement === element")
    for theme in ("light", "dark", "amoled", ""):
        page.locator("#theme").select_option(theme)
        assert page.locator("html").get_attribute("data-theme") == theme
    page.locator("#hero-toggle").click()
    page.locator("#hero-toggle").evaluate("(button) => button.blur()")
    title = page.locator("#hero-group").inner_text()
    page.wait_for_function("(title) => document.querySelector('#hero-group').innerText !== title", arg=title, timeout=9500)
    page.locator("#hero-toggle").click()
    paused_title = page.locator("#hero-group").inner_text()
    page.wait_for_timeout(7350)
    assert page.locator("#hero-group").inner_text() == paused_title
    assert not errors, errors
    return timing


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("url")
    parser.add_argument("output", type=Path)
    parser.add_argument("--local", type=Path)
    parser.add_argument("--reference", action="store_true")
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(channel="chrome")
        if args.reference:
            for width in (390, 1440):
                page = browser.new_page(viewport={"width": width, "height": 950}, reduced_motion="reduce")
                for title, url in [("reference", "https://roshanravan.omg.lol/MineralAtlas/"),
                                   ("before", "https://roshanravan.omg.lol/WearCast/")]:
                    assert page.goto(url, wait_until="load").status == 200
                    page.screenshot(path=args.output / f"{title}-{width}.png", animations="disabled")
                page.close()
        result = verify(browser.new_context(reduced_motion="reduce"), args.url, args.output, args.local)
        browser.close()
    print(json.dumps(result))


if __name__ == "__main__":
    main()
