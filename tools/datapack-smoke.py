"""Test the packaged mod and two real datapacks in a throwaway Fabric server."""
import json
from pathlib import Path
import queue
import shutil
import subprocess
import sys
import tempfile
import threading
import time

mod, api = [Path(arg).resolve(strict=True) for arg in sys.argv[1:]]
logfile = Path("build/packorigin-dedicated.log").resolve()
logfile.parent.mkdir(exist_ok=True)
launcher = "https://meta.fabricmc.net/v2/versions/loader/26.4/0.20.1/1.1.2/server/jar"

def recipe(root, name, count):
    pack = root / "world" / "datapacks" / name
    data = pack / "data" / "origincheck" / "recipe"
    data.mkdir(parents=True, exist_ok=True)
    (pack / "pack.mcmeta").write_text(json.dumps({"pack": {
        "description": "PackOrigin test fixture",
        "min_format": [129, 0],
        "max_format": [129, 0]
    }}))
    (data / "shared.json").write_text(json.dumps({
        "type": "minecraft:stonecutting",
        "ingredient": "minecraft:stone",
        "result": {"id": "minecraft:stone_slab", "count": count}
    }))

with tempfile.TemporaryDirectory(prefix="packorigin-test-") as directory:
    work = Path(directory)
    mods = work / "mods"
    mods.mkdir()
    for jar in (mod, api):
        shutil.copy2(jar, mods / jar.name)
    recipe(work, "10-low", 2)
    recipe(work, "20-high", 3)
    subprocess.run(["curl", "-fsSL", "--retry", "2", launcher, "-o", str(work / "fabric-server.jar")],
                   check=True, timeout=100)
    (work / "eula.txt").write_text("eula=true\n")
    (work / "server.properties").write_text(
        "server-ip=127.0.0.1\nserver-port=0\nenable-query=false\nenable-rcon=false\n"
        "view-distance=3\nsimulation-distance=3\n")
    process = subprocess.Popen(
        ["java", "-Xmx2G", "-jar", "fabric-server.jar", "nogui"], cwd=work,
        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        text=True, encoding="utf-8", errors="replace"
    )
    lines = queue.Queue()
    def relay():
        with logfile.open("w", encoding="utf-8") as log:
            for line in process.stdout:
                log.write(line)
                log.flush()
                lines.put(line)
        lines.put(None)

    thread = threading.Thread(target=relay, daemon=True)
    thread.start()

    def expect(predicate, timeout=20):
        until = time.monotonic() + timeout
        while time.monotonic() < until:
            try:
                line = lines.get(timeout=max(0.1, until - time.monotonic()))
            except queue.Empty:
                break
            if line is None:
                break
            if predicate(line):
                return line
        raise AssertionError("Server output missing; check retained log")

    def send(command):
        process.stdin.write(command + "\n")
        process.stdin.flush()

    def query(winner, shadowed, evidence, *, takes_time=False):
        until = time.monotonic() + (40 if takes_time else 1)
        while True:
            send("packorigin recipe origincheck:shared")
            result = expect(lambda row: "PackOrigin origincheck:shared | static winner:" in row)
            live = expect(lambda row: "PackOrigin live evidence:" in row)
            if (f"static winner: {winner} | shadowed (high to low): {shadowed}" in result
                    and f"live evidence: {evidence} | effective origin: unknown" in live):
                return
            if time.monotonic() >= until:
                raise AssertionError(f"Unexpected provenance: {result.strip()} / {live.strip()}")
            time.sleep(0.5)

    try:
        expect(lambda row: "Done (" in row and ")!" in row, timeout=180)
        # Both new packs may be auto-enabled on first startup; explicitly disable high for a deterministic baseline.
        send('datapack disable "file/20-high"')
        query("file/10-low", "none", "STATIC_MATCH", takes_time=True)
        send('datapack enable "file/20-high" last')
        query("file/20-high", "file/10-low", "STATIC_MATCH", takes_time=True)
        recipe(work, "20-high", 4)
        query("file/20-high", "file/10-low", "CHANGED_OR_INVALID")
        send("reload")
        query("file/20-high", "file/10-low", "STATIC_MATCH", takes_time=True)
        # A critical registry load error must not replace the live registry with a partial one.
        broken = work / "world/datapacks/20-high/data/origincheck/recipe/broken.json"
        broken.write_text("{ broken")
        send("reload")
        expect(lambda row: "Failed to execute reload" in row, timeout=40)
        query("file/20-high", "file/10-low", "STATIC_MATCH")
        send("packorigin recipe origincheck:broken")
        expect(lambda row: "PackOrigin origincheck:broken | static winner: file/20-high" in row)
        expect(lambda row: "live evidence: NO_LIVE_RECIPE | effective origin: unknown" in row)
        broken.unlink()
        send('datapack disable "file/20-high"')
        query("file/10-low", "none", "STATIC_MATCH", takes_time=True)
        send("packorigin recipe origincheck:absent")
        expect(lambda row: "PackOrigin origincheck:absent | static winner: unknown | shadowed (high to low): unknown" in row)
        expect(lambda row: "live evidence: NO_STATIC_RESOURCE | effective origin: unknown" in row)
        send("stop")
        expect(lambda row: "Stopping server" in row)
        assert process.wait(timeout=45) == 0
    finally:
        if process.poll() is None:
            process.kill()
            process.wait()
        thread.join(timeout=5)
print("Packaged dedicated server verified datapack precedence, changed-file unknown, reload, failed-reload retention, fallback and absence.")
