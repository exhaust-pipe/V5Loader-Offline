"""Stage only complete Minecraft artifacts for the selected platforms."""

import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import zipfile


windows_only = os.environ["WINDOWS_ONLY"] == "true"
platforms = {"windows": "dll"}
if not windows_only:
    platforms.update(linux="so", android="so", macos="dylib")
natives = {
    f"assets/v5/natives/{os_name}/{arch}/V5PathJNI.{ext}"
    for os_name, ext in platforms.items()
    for arch in ("x86_64", "arm64")
}

ref = os.getenv("GITHUB_HEAD_REF") or os.environ["GITHUB_REF_NAME"]
mod_version = ref if os.environ["GITHUB_REF_TYPE"] == "tag" else re.search(
    r"(?m)^mod_version\s*=\s*(\S+)", Path("gradle.properties").read_text(encoding="utf-8")
).group(1)
prefix = "V5-Offline-" + re.sub(r"[^a-zA-Z0-9._+-]", "-", ref)
if windows_only:
    prefix += "-Windows"

stage = Path("staged")
stage.mkdir(exist_ok=True)
for version in ("26.2", "26.3"):
    libs = Path("versions") / version / "build/libs"
    jar = libs / f"V5-Offline-{mod_version}-{version}.jar"
    with zipfile.ZipFile(jar) as archive:
        files = {entry.filename for entry in archive.infolist() if not entry.is_dir()}
        actual = {name for name in files if name.startswith("assets/v5/natives/")}
        if actual != natives:
            raise SystemExit(f"{jar}: missing {natives - actual}, unexpected {actual - natives}")
        for name in natives:
            data = archive.read(name)
            if not data or data != (Path("src/main/resources") / name).read_bytes():
                raise SystemExit(f"{jar}: missing or stale {name}")
            if name.endswith(".dll"):
                offset = int.from_bytes(data[60:64], "little")
                machine = b"\x64\x86" if "/x86_64/" in name else b"\x64\xaa"
                if data[:2] != b"MZ" or data[offset:offset + 6] != b"PE\0\0" + machine:
                    raise SystemExit(f"{jar}: invalid Windows architecture for {name}")

        meta = json.loads(archive.read("fabric.mod.json"))
        if meta["depends"]["minecraft"] != f"={version}":
            raise SystemExit(f"{jar}: unexpected Minecraft target")
        if meta["version"] != mod_version:
            raise SystemExit(f"{jar}: mod version differs from {mod_version}")
        for dependency in meta["jars"]:
            path = dependency["file"]
            if path not in files or re.search("nanovg|elementa|universalcraft|vigilance|skija|skiko", path, re.I):
                raise SystemExit(f"{jar}: invalid embedded dependency {path}")
        for ext in ("vsh", "fsh"):
            shader = archive.read(f"assets/v5/shaders/core/shape.{ext}").decode()
            if "void main()" not in shader or ("layout(location" in shader) != (version == "26.3"):
                raise SystemExit(f"{jar}: wrong shader variant for shape.{ext}")
    destination = stage / f"{prefix}-{version}.jar"
    shutil.copyfile(jar, destination)
    print(hashlib.sha256(destination.read_bytes()).hexdigest(), destination)

with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
    print(f"prefix={prefix}", file=output)
