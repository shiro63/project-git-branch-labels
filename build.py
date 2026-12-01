"""Build with the locally installed GoLand 2026.2 SDK. Run: python3 build.py"""
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile

root = Path(__file__).resolve().parent
ide = Path(os.environ.get("GOLAND_CONTENTS", "/Applications/GoLand.app/Contents"))
sdk = sorted((ide / "lib").glob("*.jar")) + sorted((ide / "plugins/vcs-git/lib").rglob("*.jar"))
javac = ide / "jbr/Contents/Home/bin/javac"
archive = root / "Project-Git-Branch-Labels-1.2.0.zip"
with tempfile.TemporaryDirectory() as temp:
    work = Path(temp)
    classes = work / "classes"
    classes.mkdir()
    subprocess.run([str(javac), "--release", "21", "-proc:none", "-encoding", "UTF-8",
                    "-classpath", os.pathsep.join(map(str, sdk)), "-d", str(classes),
                    *map(str, sorted((root / "src").rglob("*.java")))], check=True)
    jar = work / "project-git-branch-labels.jar"
    with ZipFile(jar, "w", ZIP_DEFLATED) as out:
        for base in (classes, root / "resources"):
            for file in sorted(base.rglob("*")):
                if file.is_file():
                    out.write(file, str(file.relative_to(base)))
    with ZipFile(work / "plugin.zip", "w", ZIP_DEFLATED) as out:
        out.write(jar, "project-git-branch-labels/lib/" + jar.name)
    archive.write_bytes((work / "plugin.zip").read_bytes())
print(archive)
