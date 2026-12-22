#!/usr/bin/env python3
"""
Servidor local de compilación APK para AndStudMobile.
Usa Android SDK (aapt2, d8, zipalign, apksigner, android.jar), javac y kotlinc
para compilar proyectos Android reales (Java/Kotlin + XML) en ~3-5 segundos,
o ./gradlew assembleDebug si el proyecto trae wrapper Gradle (Compose/dependencias).

Uso:
  python3 /home/kenny/AndStudMobile/scripts/build_server.py --port 8787
Con USB conectado:
  adb reverse tcp:8787 tcp:8787
"""

import argparse
import base64
import glob
import io
import json
import os
import shutil
import subprocess
import tempfile
import time
import zipfile
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

ANDROID_SDK = Path(os.environ.get("ANDROID_HOME", "/home/kenny/Android/Sdk"))
JAVA_HOME = Path(os.environ.get("JAVA_HOME", "/home/kenny/android-studio/jbr"))
KOTLINC_DIR = Path("/home/kenny/android-studio/plugins/Kotlin/kotlinc")
KEYSTORE_PATH = Path("/home/kenny/AndStudMobile/scripts/debug.keystore")


def find_latest_subdir(parent: Path) -> Path | None:
    if not parent.exists():
        return None
    dirs = sorted([d for d in parent.iterdir() if d.is_dir()], reverse=True)
    return dirs[0] if dirs else None


BUILD_TOOLS = find_latest_subdir(ANDROID_SDK / "build-tools")
PLATFORM = find_latest_subdir(ANDROID_SDK / "platforms")
ANDROID_JAR = (PLATFORM / "android.jar") if PLATFORM else None
AAPT2 = (BUILD_TOOLS / "aapt2") if BUILD_TOOLS else None
D8 = (BUILD_TOOLS / "d8") if BUILD_TOOLS else None
ZIPALIGN = (BUILD_TOOLS / "zipalign") if BUILD_TOOLS else None
APKSIGNER = (BUILD_TOOLS / "apksigner") if BUILD_TOOLS else None
JAVAC = JAVA_HOME / "bin" / "javac"
KEYTOOL = JAVA_HOME / "bin" / "keytool"
KOTLINC = KOTLINC_DIR / "bin" / "kotlinc"
KOTLIN_STDLIB = KOTLINC_DIR / "lib" / "kotlin-stdlib.jar"
KOTLIN_STDLIB_DEX = Path("/home/kenny/AndStudMobile/scripts/kotlin-stdlib-classes.dex")


def ensure_kotlin_stdlib_dex(logs: list[str]) -> Path:
    if KOTLIN_STDLIB_DEX.exists():
        return KOTLIN_STDLIB_DEX
    with tempfile.TemporaryDirectory(prefix="kt_dex_") as tmp:
        out_dir = Path(tmp)
        run_cmd(
            [str(D8), "--min-api", "24", "--output", str(out_dir), str(KOTLIN_STDLIB)],
            out_dir, logs, "Pre-dexing kotlin-stdlib (solo una vez)",
        )
        shutil.copy2(out_dir / "classes.dex", KOTLIN_STDLIB_DEX)
    return KOTLIN_STDLIB_DEX


def ensure_debug_keystore(logs: list[str]) -> Path:
    if KEYSTORE_PATH.exists():
        return KEYSTORE_PATH
    KEYSTORE_PATH.parent.mkdir(parents=True, exist_ok=True)
    cmd = [
        str(KEYTOOL), "-genkeypair", "-v",
        "-keystore", str(KEYSTORE_PATH),
        "-storepass", "android",
        "-alias", "androiddebugkey",
        "-keypass", "android",
        "-keyalg", "RSA",
        "-keysize", "2048",
        "-validity", "10000",
        "-dname", "CN=Android Debug,O=AndStudMobile,C=US",
    ]
    run_cmd(cmd, KEYSTORE_PATH.parent, logs, "Generando debug.keystore")
    return KEYSTORE_PATH


def run_cmd(cmd: list[str], cwd: Path, logs: list[str], step: str) -> None:
    logs.append(f"\n==> {step}")
    env = os.environ.copy()
    env["JAVA_HOME"] = str(JAVA_HOME)
    env["ANDROID_HOME"] = str(ANDROID_SDK)
    env["PATH"] = f"{JAVA_HOME / 'bin'}:{env.get('PATH', '')}"
    proc = subprocess.run(
        cmd,
        cwd=str(cwd),
        env=env,
        capture_output=True,
        text=True,
        timeout=240,
    )
    if proc.stdout.strip():
        logs.append(proc.stdout.strip()[-4000:])
    if proc.stderr.strip():
        logs.append(proc.stderr.strip()[-4000:])
    if proc.returncode != 0:
        raise RuntimeError(f"Falló '{step}' (exit {proc.returncode})")


def extract_package_name(manifest: Path) -> str:
    import xml.etree.ElementTree as ET
    try:
        tree = ET.parse(manifest)
        root = tree.getroot()
        pkg = root.attrib.get("package", "")
        if pkg:
            return pkg
    except Exception:
        pass
    # Fallback: search build.gradle.kts for applicationId / namespace
    for gradle in manifest.parents:
        cand = gradle / "build.gradle.kts"
        if cand.exists():
            txt = cand.read_text(encoding="utf-8", errors="ignore")
            for key in ("namespace", "applicationId"):
                import re
                m = re.search(rf'{key}\s*=\s*"([^"]+)"', txt)
                if m:
                    return m.group(1)
    return "com.example.app"


def ensure_manifest_package(manifest: Path, pkg: str) -> None:
    text = manifest.read_text(encoding="utf-8")
    if 'package="' not in text:
        text = text.replace("<manifest ", f'<manifest package="{pkg}" ', 1)
        manifest.write_text(text, encoding="utf-8")


def compile_direct_sdk(project_dir: Path, logs: list[str]) -> Path:
    """Compila proyectos Android (Java/Kotlin + XML) directamente con aapt2/kotlinc/javac/d8/apksigner."""
    app_main = project_dir / "app" / "src" / "main"
    manifest = app_main / "AndroidManifest.xml"
    if not manifest.exists():
        raise RuntimeError("No se encontró app/src/main/AndroidManifest.xml")

    res_dir = app_main / "res"
    java_dir = app_main / "java"
    kotlin_dir = app_main / "kotlin"

    build_dir = project_dir / ".andstud_build"
    if build_dir.exists():
        shutil.rmtree(build_dir)
    compiled_res = build_dir / "compiled_res"
    gen_dir = build_dir / "gen"
    classes_dir = build_dir / "classes"
    dex_dir = build_dir / "dex"
    for d in (compiled_res, gen_dir, classes_dir, dex_dir):
        d.mkdir(parents=True, exist_ok=True)

    pkg = extract_package_name(manifest)
    ensure_manifest_package(manifest, pkg)
    logs.append(f"Package detectado: {pkg}")

    # Warn cleanly if Compose dependencies are present (requires Gradle)
    src_files = []
    for base in (java_dir, kotlin_dir):
        if base.exists():
            src_files.extend(list(base.rglob("*.java")) + list(base.rglob("*.kt")))
    uses_compose = any(
        "androidx.compose" in f.read_text(encoding="utf-8", errors="ignore")
        for f in src_files
    )
    if uses_compose:
        raise RuntimeError(
            "Este proyecto usa Jetpack Compose/AndroidX sin gradlew. "
            "Usa la plantilla 'Basic Views / Java+XML' o incluye gradlew para compilar Compose con Gradle."
        )

    # 1. Compile resources with aapt2
    res_zip = build_dir / "res.zip"
    if res_dir.exists():
        run_cmd(
            [str(AAPT2), "compile", "--dir", str(res_dir), "-o", str(res_zip)],
            project_dir, logs, "aapt2 compile",
        )

    # 2. Link resources & generate R.java
    unsigned_apk = build_dir / "unsigned.apk"
    link_cmd = [
        str(AAPT2), "link",
        "-I", str(ANDROID_JAR),
        "--manifest", str(manifest),
        "--java", str(gen_dir),
        "--min-sdk-version", "24",
        "--target-sdk-version", "35",
        "--auto-add-overlay",
        "-o", str(unsigned_apk),
    ]
    if res_zip.exists():
        link_cmd.append(str(res_zip))
    run_cmd(link_cmd, project_dir, logs, "aapt2 link")

    # 3. Compile Java & Kotlin sources
    java_sources = [str(p) for p in gen_dir.rglob("*.java")]
    kt_sources = []
    for base in (java_dir, kotlin_dir):
        if base.exists():
            java_sources.extend(str(p) for p in base.rglob("*.java"))
            kt_sources.extend(str(p) for p in base.rglob("*.kt"))

    if not java_sources and not kt_sources:
        raise RuntimeError("No se encontraron archivos fuente .kt o .java en app/src/main/java")

    if kt_sources:
        if not KOTLINC.exists():
            raise RuntimeError("kotlinc no disponible en este servidor.")
        kt_cmd = [
            str(KOTLINC),
            "-classpath", str(ANDROID_JAR),
            "-d", str(classes_dir),
            "-jvm-target", "11",
            *kt_sources,
            *java_sources,
        ]
        run_cmd(kt_cmd, project_dir, logs, f"kotlinc ({len(kt_sources)} .kt, {len(java_sources)} .java)")

    if java_sources:
        cp_parts = [str(ANDROID_JAR), str(classes_dir)]
        if kt_sources and KOTLIN_STDLIB.exists():
            cp_parts.append(str(KOTLIN_STDLIB))
        javac_cmd = [
            str(JAVAC),
            "-source", "11",
            "-target", "11",
            "-encoding", "UTF-8",
            "-cp", ":".join(cp_parts),
            "-d", str(classes_dir),
            *java_sources,
        ]
        run_cmd(javac_cmd, project_dir, logs, f"javac ({len(java_sources)} .java)")

    # 4. Dex app classes with d8 (kotlin-stdlib pre-dexed separately for speed!)
    class_files = [str(p) for p in classes_dir.rglob("*.class")]
    d8_cmd = [
        str(D8),
        "--lib", str(ANDROID_JAR),
        "--min-api", "24",
        "--output", str(dex_dir),
        *class_files,
    ]
    run_cmd(d8_cmd, project_dir, logs, f"d8 ({len(class_files)} clases)")

    # 5. Add classes.dex (and cached classes2.dex for kotlin-stdlib) into APK
    dex_file = dex_dir / "classes.dex"
    with zipfile.ZipFile(unsigned_apk, "a", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.write(dex_file, "classes.dex")
        if kt_sources and KOTLIN_STDLIB.exists():
            kt_dex = ensure_kotlin_stdlib_dex(logs)
            zf.write(kt_dex, "classes2.dex")
    logs.append("\n==> Empaquetado classes.dex dentro del APK")

    # 6. Zipalign
    aligned_apk = build_dir / "aligned.apk"
    run_cmd(
        [str(ZIPALIGN), "-f", "-p", "4", str(unsigned_apk), str(aligned_apk)],
        project_dir, logs, "zipalign",
    )

    # 7. Sign with debug keystore
    keystore = ensure_debug_keystore(logs)
    final_apk = build_dir / f"{project_dir.name}-debug.apk"
    run_cmd(
        [
            str(APKSIGNER), "sign",
            "--ks", str(keystore),
            "--ks-pass", "pass:android",
            "--key-pass", "pass:android",
            "--ks-key-alias", "androiddebugkey",
            "--out", str(final_apk),
            str(aligned_apk),
        ],
        project_dir, logs, "apksigner sign",
    )
    return final_apk


def build_project_from_zip(zip_bytes: bytes) -> dict:
    start = time.time()
    logs: list[str] = []
    with tempfile.TemporaryDirectory(prefix="andstud_build_") as tmp:
        tmp_path = Path(tmp)
        with zipfile.ZipFile(io.BytesIO(zip_bytes)) as zf:
            zf.extractall(tmp_path)

        # Find project root (either tmp_path or single top-level directory)
        subdirs = [d for d in tmp_path.iterdir() if d.is_dir()]
        project_dir = subdirs[0] if len(subdirs) == 1 and not (tmp_path / "app").exists() else tmp_path
        logs.append(f"Proyecto recibido: {project_dir.name}")

        gradlew = project_dir / "gradlew"
        if gradlew.exists():
            os.chmod(gradlew, 0o755)
            run_cmd([str(gradlew), "assembleDebug", "--no-daemon"], project_dir, logs, "gradlew assembleDebug")
            apks = list((project_dir / "app" / "build" / "outputs" / "apk" / "debug").glob("*.apk"))
            if not apks:
                raise RuntimeError("Gradle terminó pero no se encontró el APK debug.")
            final_apk = apks[0]
        else:
            final_apk = compile_direct_sdk(project_dir, logs)

        apk_bytes = final_apk.read_bytes()
        duration_ms = int((time.time() - start) * 1000)
        logs.append(f"\nBUILD SUCCESSFUL en {duration_ms}ms — APK: {len(apk_bytes) // 1024} KB")
        return {
            "ok": True,
            "apkFileName": f"{project_dir.name}-debug.apk",
            "apkSizeBytes": len(apk_bytes),
            "durationMs": duration_ms,
            "log": "\n".join(logs),
            "apkBase64": base64.b64encode(apk_bytes).decode("ascii"),
        }


class BuildHandler(BaseHTTPRequestHandler):
    def _send_json(self, status: int, payload: dict) -> None:
        raw = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self) -> None:
        if self.path == "/health":
            self._send_json(200, {
                "ok": True,
                "sdk": str(ANDROID_SDK),
                "buildTools": BUILD_TOOLS.name if BUILD_TOOLS else None,
                "platform": PLATFORM.name if PLATFORM else None,
                "hasKotlinc": KOTLINC.exists(),
                "hasJavac": JAVAC.exists(),
                "hasAapt2": bool(AAPT2 and AAPT2.exists()),
                "hasD8": bool(D8 and D8.exists()),
                "hasApksigner": bool(APKSIGNER and APKSIGNER.exists()),
            })
        else:
            self._send_json(404, {"ok": False, "error": "Ruta no encontrada"})

    def do_POST(self) -> None:
        if self.path != "/build":
            self._send_json(404, {"ok": False, "error": "Ruta no encontrada"})
            return
        length = int(self.headers.get("Content-Length", "0"))
        if length <= 0 or length > 50 * 1024 * 1024:
            self._send_json(400, {"ok": False, "error": "ZIP inválido o vacío"})
            return
        zip_bytes = self.rfile.read(length)
        try:
            result = build_project_from_zip(zip_bytes)
            self._send_json(200, result)
        except Exception as exc:
            self._send_json(500, {
                "ok": False,
                "log": f"ERROR DE COMPILACIÓN:\n{exc}",
                "durationMs": 0,
            })

    def log_message(self, fmt: str, *args) -> None:
        print(f"[BuildServer] {self.address_string()} - {fmt % args}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Servidor APK para AndStudMobile")
    parser.add_argument("--host", default="0.0.0.0")
    parser.add_argument("--port", type=int, default=8787)
    args = parser.parse_args()

    print(f"Android SDK: {ANDROID_SDK}")
    print(f"Build-Tools: {BUILD_TOOLS}")
    print(f"Platform:    {PLATFORM}")
    print(f"kotlinc:     {KOTLINC} ({'OK' if KOTLINC.exists() else 'MISSING'})")
    print(f"Escuchando en http://{args.host}:{args.port} ...")
    server = ThreadingHTTPServer((args.host, args.port), BuildHandler)
    server.serve_forever()


if __name__ == "__main__":
    main()
