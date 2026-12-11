"""Fail the hosted build if product tests or the release artifact are missing."""
import json
from pathlib import Path
import sys
import xml.etree.ElementTree as ET
import zipfile

product = [case for case in ET.parse("build/gametest.xml").getroot().iter("testcase")
           if case.attrib.get("name", "").startswith("packorigin-test:")]
assert len(product) == 3, [case.attrib for case in product]
assert not any(case.find(tag) is not None for case in product for tag in ("error", "failure", "skipped"))
with zipfile.ZipFile(Path(sys.argv[1])) as jar:
    names = set(jar.namelist())
    meta = json.loads(jar.read("fabric.mod.json"))
    assert meta["id"] == "packorigin" and meta["version"] == "0.1.0-alpha.1"
    assert meta["depends"]["minecraft"] == "26.4" and meta["environment"] == "server"
    for entry in ("LICENSE", meta["icon"], "assets/packorigin/lang/en_us.json",
                  "assets/packorigin/lang/ru_ru.json", "io/github/beykusy/packorigin/PackOrigin.class"):
        assert entry in names, entry
    assert not any(n.startswith(("net/minecraft/", "com/mojang/")) or "PackOriginTests" in n for n in names)
print("Three PackOrigin server GameTests and the product JAR verified.")
