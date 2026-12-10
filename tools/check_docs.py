"""Check WearCast documentation paths, release references and the approved creator story."""

import hashlib
import html
from pathlib import Path
import re
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
STORY_START = "## Why I Created WearCast\n"
STORY_END = "## The Evolution of WearCast\n"
STORY_DIGEST = "5362f868770bfbc6abf47bf3b254b6bb28db262ee45c97c6bb566cfba7841516"
LINK = re.compile(r"!?\[[^]\n]+\]\((?:<([^>]+)>|([^)\s]+))(?:\s+[\"'][^)]*)?\)|\b(?:src|href)=[\"']([^\"']+)[\"']")
FENCE = re.compile(r"^\s*(" + chr(96) * 3 + r"|~~~).*?^\s*\1[^\n]*$", re.M | re.S)
HEADING = re.compile(r"^#{1,6}\s+(.+?)\s*#*$", re.M)


def anchors(path):
    text = FENCE.sub("", path.read_text(encoding="utf-8-sig"))
    seen = {}
    result = set()
    for heading in HEADING.findall(text):
        slug = re.sub(r"[^\w\- ]", "", html.unescape(heading).lower()).replace(" ", "-")
        count = seen.get(slug, 0)
        result.add(slug if count == 0 else f"{slug}-{count}")
        seen[slug] = count + 1
    return result


def main():
    sources = [*ROOT.glob("*.md"), *(ROOT / "docs").rglob("*.md"), *(ROOT / ".github").rglob("*.md")]
    errors = []
    checked = 0
    cached_anchors = {}
    for path in sorted(sources):
        body = FENCE.sub("", path.read_text(encoding="utf-8-sig"))
        for match in LINK.finditer(body):
            location = next(value for value in match.groups() if value is not None)
            link = urlsplit(location)
            if link.scheme or link.netloc:
                continue
            checked += 1
            target = (path.parent / unquote(link.path)).resolve() if link.path else path
            if not target.is_relative_to(ROOT) or not target.exists():
                errors.append(f"{path.relative_to(ROOT)}: missing {location}")
            elif link.fragment and target.suffix.lower() == ".md":
                if target not in cached_anchors:
                    cached_anchors[target] = anchors(target)
                if unquote(link.fragment) not in cached_anchors[target]:
                    errors.append(f"{path.relative_to(ROOT)}: missing heading {location}")

    readme = (ROOT / "README.md").read_text(encoding="utf-8-sig")
    if STORY_START not in readme or STORY_END not in readme:
        errors.append("README.md: creator story boundaries missing")
    else:
        story = readme.split(STORY_START, 1)[1].split(STORY_END, 1)[0]
        if hashlib.sha256(story.encode()).hexdigest() != STORY_DIGEST:
            errors.append("README.md: approved creator story changed")

    stable = re.search(r"\*\*WearCast v(\d+\.\d+\.\d+) —", readme)
    if stable:
        version = stable[1]
        required = {
            "README.md": [f"/releases/tag/v{version}", f"/releases/download/v{version}/WearCast-v{version}.apk"],
            "CHANGELOG.md": [f"## {version}", f"RELEASE_NOTES_{version}.md"],
            "docs/RELEASE_HISTORY.md": [f"/releases/tag/v{version}"],
            f"docs/RELEASE_NOTES_{version}.md": [f"WearCast v{version}"],
        }
        for filename, values in required.items():
            target = ROOT / filename
            if not target.is_file() or any(value not in target.read_text(encoding="utf-8-sig") for value in values):
                errors.append(f"{filename}: missing stable release reference {version}")
    else:
        errors.append("README.md: stable release heading missing")

    if errors:
        print("\n".join(errors))
        return 1
    print(f"Verified {checked} local references in {len(sources)} Markdown files, the stable release references and the creator story.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
