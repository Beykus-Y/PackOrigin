# Alpha.2 listing kit

Draft material only. No listing or Rewards enrollment has been submitted or
approved. This kit is pinned to the existing GitHub prerelease rather than
assuming unreleased `main` changes also ship.

- [EN/RU listing copy](PACKORIGIN.md)
- [400×400 listing avatar](packorigin-avatar-400.png) (separate from the mod)
- [GitHub prerelease v0.1.0-alpha.2](https://github.com/Beykus-Y/PackOrigin/releases/tag/v0.1.0-alpha.2),
  [packorigin-0.1.0-alpha.2.jar](https://github.com/Beykus-Y/PackOrigin/releases/download/v0.1.0-alpha.2/packorigin-0.1.0-alpha.2.jar),
  [SHA256SUMS.txt](https://github.com/Beykus-Y/PackOrigin/releases/download/v0.1.0-alpha.2/SHA256SUMS.txt)

For a future CurseForge submission subject to moderation, upload the exact
verified JAR as **Alpha**, tag Fabric / Minecraft Java 26.4, require Fabric
API, select MIT, and use the EN-first copy. Keep external download links
out of the CurseForge description. Do not mark the file Release just to
enable app discovery. See [CurseForge moderation](https://support.curseforge.com/support/solutions/articles/9000197279-moderation-policies)
and [submission guide](https://support.curseforge.com/support/solutions/articles/9000197241-creating-and-submitting-a-project).
If a gallery image is added, use an unaltered capture of the actual mod;
the project avatar is not a showcase screenshot.

## Evidence

Alpha.2 resolves to commit `cde54fc3e7d22b87e1345b4765f165a94ed9d0ee`.
Its [hosted push CI](https://github.com/Beykus-Y/PackOrigin/actions/runs/48894685335)
ran three server GameTests, validated the packaged artifact and tested
datapack precedence, valid reload, failed-reload retention, fallback and
absence in a dedicated server. The example uses verbatim message bodies
with the timestamp and logger prefix removed from `build/packorigin-dedicated.log`
in the [diagnostic artifact](https://github.com/Beykus-Y/PackOrigin/actions/runs/48894685335/artifacts/16579013772).
Russian stock-client fallback was checked via the vanilla system-chat codec;
this is not evidence from two separate live clients. Other Minecraft
versions, modpacks, and serializers are not claimed tested.

## Avatar source

Derived only from the [64×64 project icon](../../src/main/resources/assets/packorigin/icon.png)
(Git blob `fb7e89f14e07afe23aa24edc7893a7a8c7aa7284`), credited in the
[project NOTICE](../../NOTICE.md) and [MIT LICENSE](../../LICENSE).
Scale 6× using nearest-neighbor and center on an opaque neutral `#161c27`
400×400 square, with 8 pixels of placement margin. The original drawing's
transparent margin is preserved. No outside graphics, textures, logos or
showcase claims were added.

Reproduce from the repository root with Pillow:

```python
from PIL import Image

source = Image.open("src/main/resources/assets/packorigin/icon.png").convert("RGBA")
assert source.size == (64, 64)
canvas = Image.new("RGBA", (400, 400), "#161c27")
canvas.alpha_composite(source.resize((384, 384), Image.Resampling.NEAREST), (8, 8))
canvas.convert("RGB").save("docs/listing/packorigin-avatar-400.png", optimize=True)
```
