#!/usr/bin/env python3
"""
Extracts reusable assets from `original/` (local Android Studio distribution)
into the native Android project under `app/`.
Does not modify the `original/` folder.

Usage (from the repository root):
    python3 scripts/extract_original_assets.py
"""

import json
import shutil
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ORIGINAL = ROOT / "original"
ASSETS_OUT = ROOT / "app/src/main/assets/original"
DRAWABLE_OUT = ROOT / "app/src/main/res/drawable-nodpi"

if not ORIGINAL.is_dir():
    raise SystemExit(
        f"Folder 'original/' was not found at {ROOT}. "
        "Place the Android Studio distribution there to regenerate the assets."
    )

ASSETS_OUT.mkdir(parents=True, exist_ok=True)
DRAWABLE_OUT.mkdir(parents=True, exist_ok=True)


def extract_product_metadata() -> None:
    src = ORIGINAL / "product-info.json"
    with src.open("r", encoding="utf-8") as f:
        data = json.load(f)

    summary = {
        "name": data.get("name"),
        "version": data.get("version"),
        "buildNumber": data.get("buildNumber"),
        "productCode": data.get("productCode"),
        "dataDirectoryName": data.get("dataDirectoryName"),
        "productVendor": data.get("productVendor"),
        "minRequiredJavaVersion": data.get("minRequiredJavaVersion"),
        "bundledPluginsCount": len(data.get("bundledPlugins", [])),
        "bundledPlugins": data.get("bundledPlugins", []),
        "layoutItemsCount": len(data.get("layout", [])),
        "originalArch": "amd64 (Linux x86-64)",
        "portedAbis": ["arm64-v8a", "x86_64"],
    }

    out = ASSETS_OUT / "product_metadata.json"
    with out.open("w", encoding="utf-8") as f:
        json.dump(summary, f, indent=2, ensure_ascii=False)
    print(f"Wrote {out} ({summary['bundledPluginsCount']} plugins)")


def copy_studio_logo() -> None:
    src = ORIGINAL / "bin/studio.png"
    dst_asset = ASSETS_OUT / "studio.png"
    dst_res = DRAWABLE_OUT / "ic_studio_logo.png"
    shutil.copy2(src, dst_asset)
    shutil.copy2(src, dst_res)
    print(f"Copied {src} -> {dst_res}")


def extract_themes_and_logcat() -> None:
    ide_jar = ORIGINAL / "lib/intellij.platform.ide.impl.jar"
    with zipfile.ZipFile(ide_jar) as z:
        for arc_name, out_name in [
            ("themes/islands/ManyIslandsDark.theme.json", "theme_islands_dark.json"),
            ("themes/islands/ManyIslandsLight.theme.json", "theme_islands_light.json"),
        ]:
            raw = json.loads(z.read(arc_name).decode("utf-8", "replace"))
            out = ASSETS_OUT / out_name
            subset = {
                "name": raw.get("name"),
                "dark": raw.get("dark"),
                "editorScheme": raw.get("editorScheme"),
                "colors": raw.get("colors", {}),
            }
            with out.open("w", encoding="utf-8") as f:
                json.dump(subset, f, indent=2)
            print(f"Extracted {arc_name} -> {out}")

    android_jar = ORIGINAL / "plugins/android/lib/android.jar"
    with zipfile.ZipFile(android_jar) as z:
        raw_xml = z.read("colorSchemes/LogcatColorSchemeDarcula.xml")
        out = ASSETS_OUT / "logcat_darcula.xml"
        out.write_bytes(raw_xml)
        print(f"Extracted LogcatColorSchemeDarcula.xml -> {out}")


def extract_template_previews() -> None:
    jar_path = ORIGINAL / "plugins/android/lib/wizard-template.jar"
    mapping = {
        "empty-activity/template_empty_activity_dark.png": "tpl_empty_activity.png",
        "basic-activity-material3/template_basic_activity_material3_dark.png": "tpl_basic_material3.png",
        "bottom-navigation-activity/template_bottom_navigation_activity_dark.png": "tpl_bottom_nav.png",
        "navigation-drawer-activity/template_blank_activity_drawer_dark.png": "tpl_nav_drawer.png",
        "scrolling-activity/template_scroll_activity_dark.png": "tpl_scrolling.png",
        "settings-activity/template_settings_activity_dark.png": "tpl_settings.png",
    }
    with zipfile.ZipFile(jar_path) as z:
        for arc_name, out_name in mapping.items():
            out = DRAWABLE_OUT / out_name
            out.write_bytes(z.read(arc_name))
            print(f"Extracted {arc_name} -> {out}")


if __name__ == "__main__":
    extract_product_metadata()
    copy_studio_logo()
    extract_themes_and_logcat()
    extract_template_previews()
    print("Done extracting reusable Android Studio assets.")
