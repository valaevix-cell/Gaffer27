#!/usr/bin/env bash
# Builds the browser version of Grove Tycoon.
#
# The shared Java game core (app/src/main/java/.../core) plus the small browser layer in web/src is
# compiled to JavaScript by TeaVM (through Maven), then inlined into one self-contained page:
#
#   play/index.html     the playable page (open it locally, or serve it with GitHub Pages)
#   web/build/page.html the same page without <html>/<head>, for hosts that add their own
#
# Needs: Java 11+, Maven, Python 3, ImageMagick (only to refresh the page icons).
set -euo pipefail
cd "$(dirname "$0")"

echo "1/3 compile to JavaScript (TeaVM)"
mvn -B -q -f web/pom.xml package

echo "2/3 icons"
mkdir -p play web/build
if command -v convert >/dev/null; then
  convert store/icon-512.png -resize 192x192 play/icon-192.png
  convert store/icon-512.png -resize 180x180 play/apple-touch-icon.png
  convert store/icon-512.png -resize 48x48 play/favicon.png
  cp store/icon-512.png play/icon-512.png
  convert store/feature-graphic.png -resize 1200x -gravity center -background '#7cc35b' -extent 1200x630 \
    -quality 88 play/thumb.jpg
fi

echo "3/3 bundle"
python3 - <<'PY'
import json, pathlib
root = pathlib.Path(".")
js = (root / "web/target/js/grove.js").read_text(encoding="utf-8")
js = js.replace("</script", "<\\/script")
shell = (root / "web/shell.html").read_text(encoding="utf-8")
assert "<!--GROVE_JS-->" in shell
page = shell.replace("<!--GROVE_JS-->", js)
(root / "web/build/page.html").write_text(page, encoding="utf-8")

site = "https://valaevix-cell.github.io/Gaffer27/grove-tycoon/"
head = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="description" content="Plant trees, harvest coins and grow a magical grove. A relaxing idle tycoon game that runs in your browser.">
<meta name="theme-color" content="#48a6ee">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-title" content="Grove Tycoon">
<meta property="og:title" content="Grove Tycoon">
<meta property="og:description" content="Plant trees, harvest coins and grow a magical grove.">
<meta property="og:image" content="{site}play/thumb.jpg">
<link rel="icon" type="image/png" href="favicon.png">
<link rel="apple-touch-icon" href="apple-touch-icon.png">
<link rel="manifest" href="manifest.webmanifest">
<style>:root{{box-sizing:border-box;padding:env(safe-area-inset-top,0px) 0 env(safe-area-inset-bottom,0px)}}</style>
</head>
<body>
"""
(root / "play/index.html").write_text(head + page + "\n</body>\n</html>\n", encoding="utf-8")
manifest = {
    "name": "Grove Tycoon", "short_name": "Grove Tycoon", "start_url": ".", "display": "standalone",
    "orientation": "portrait", "background_color": "#48a6ee", "theme_color": "#48a6ee",
    "icons": [{"src": "icon-192.png", "sizes": "192x192", "type": "image/png"},
              {"src": "icon-512.png", "sizes": "512x512", "type": "image/png"}],
}
(root / "play/manifest.webmanifest").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
print(f"play/index.html {len(page) // 1024} KB")
PY
