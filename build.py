"""Build one client-only Minefy JAR. Requires Python 3.9+ and JDK 25."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
import json
import os
from pathlib import Path
import shutil
import subprocess
from tempfile import TemporaryDirectory
from urllib.request import urlopen
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "src"
BUILD = ROOT / "build"
RESOURCES = SRC / "main/resources"
PROFILES = {
    # Compile target: (private namespace, screen/resource access, GUI callbacks)
    "26.1": ("mc261", "26.1", "26.1-26.3"),
    "26.2": ("mc262", "26.2", "26.1-26.3"),
    "26.3": ("mc263", "26.3+", "26.1-26.3"),
    "26.4.1": ("mc264", "26.3+", "26.4"),
}


def digest(path):
    return sha256(path.read_bytes()).hexdigest()


def fetch(cache, offline, entry):
    dest = cache / entry["file"]
    if dest.is_file() and digest(dest) == entry["sha256"]:
        return dest
    if offline:
        raise ValueError(f"Dependency missing or invalid: {dest}")
    url = entry["url"]
    if not url.startswith(("https://piston-data.mojang.com/", "https://libraries.minecraft.net/",
                           "https://maven.fabricmc.net/")):
        raise ValueError(url)
    dest.parent.mkdir(parents=True, exist_ok=True)
    temp = dest.with_suffix(".part")
    print("Downloading", dest.name)
    with urlopen(url, timeout=90) as src, temp.open("wb") as out:
        shutil.copyfileobj(src, out)
    if digest(temp) != entry["sha256"]:
        raise ValueError(f"Checksum mismatch: {url}")
    temp.replace(dest)
    return dest


def java(name):
    if "JAVA_HOME" in os.environ:
        exe = name + (".exe" if os.name == "nt" else "")
        return str(Path(os.environ["JAVA_HOME"]) / "bin" / exe)
    return name


def compile_java(source, output, cp):
    files = sorted(str(path) for path in source.rglob("*.java"))
    subprocess.run([java("javac"), "-proc:none", "--release", "25", "-encoding", "UTF-8",
                    "-cp", cp, "-d", str(output), *files], check=True)


def specialize(roots, output, namespace):
    """Keep game-specific bytecode separate. Only package and import declarations change."""
    for root in roots:
        for path in root.rglob("*.java"):
            dest = output / path.relative_to(root)
            dest.parent.mkdir(parents=True, exist_ok=True)
            lines = path.read_text(encoding="utf-8").splitlines(keepends=True)
            with dest.open("w", encoding="utf-8", newline="\n") as out:
                for line in lines:
                    if line.startswith("package dev.minefy.mixin;"):
                        line = f"package dev.minefy.mixin.{namespace};\n"
                    elif line.startswith(("package ", "import ")):
                        line = line.replace("dev.minefy", "dev.minefy." + namespace, 1)
                    out.write(line)


def build(args):
    BUILD.mkdir(exist_ok=True)
    lock = json.loads((ROOT / "dependencies.json").read_text(encoding="utf-8"))
    metadata = json.loads((RESOURCES / "fabric.mod.json").read_text(encoding="utf-8"))
    result = BUILD / ("minefy-" + metadata["version"] + ".jar")
    with TemporaryDirectory(dir=BUILD) as tmp, ThreadPoolExecutor(max_workers=6) as pool:
        classes = Path(tmp) / "classes"
        for version, (namespace, access, gui) in PROFILES.items():
            print("Compiling for Minecraft", version, flush=True)
            cache = args.cache.resolve() / version
            files = pool.map(lambda item: fetch(cache, args.offline, item), lock[version])
            cp = os.pathsep.join(map(str, files))
            if not classes.exists():
                compile_java(SRC / "bootstrap/java", classes, cp)
            generated = Path(tmp) / namespace
            specialize([SRC / "main/java", SRC / "gui" / gui, SRC / "access" / access],
                       generated / "main", namespace)
            compile_java(generated / "main", classes, cp)
            tests = generated / "test-classes"
            specialize([SRC / "test/java"], generated / "test", namespace)
            cp = str(classes) + os.pathsep + cp
            compile_java(generated / "test", tests, cp)
            subprocess.run([java("java"), "-cp", str(tests) + os.pathsep + cp,
                            f"dev.minefy.{namespace}.Checks"], check=True)
        with ZipFile(result, "w") as jar:
            for root in (classes, RESOURCES, ROOT):
                paths = [ROOT / "LICENSE"] if root == ROOT else sorted(root.rglob("*"))
                for file in paths:
                    if file.is_file():
                        entry = ZipInfo(file.relative_to(root).as_posix())
                        jar.writestr(entry, file.read_bytes(), compress_type=ZIP_DEFLATED)
        print(result, digest(result))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path, default=BUILD / "dependencies")
    parser.add_argument("--offline", action="store_true")
    build(parser.parse_args())
