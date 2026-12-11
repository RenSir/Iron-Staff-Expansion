# Third-party notices

## Goety

The GUI background at `src/main/resources/assets/iron_staff_expansion/textures/gui/wand.png`
originates from Goety's `assets/goety/textures/gui/container/wand.png`.
Copyright (c) 2023 Polarice3. Licensed under MIT; the full notice is retained in
[licenses/Goety-MIT.txt](licenses/Goety-MIT.txt). The screen masks unused decoration.
Goety is optional. HUD compatibility reads methods and configuration fields from
an installed copy; signatures were checked against Goety 2.5.60.6.

## Iron's Spells 'n Spellbooks

Iron's Spells 'n Spellbooks by Iron431 and Lab3 is an external required dependency,
targeting Minecraft 1.20.1 Forge release `1.20.1-3.16.4`.
The addon calls its casting and tooltip APIs and references installed spell-icon
and HUD textures at runtime. The dependency JAR and its Java implementations are
not bundled in this project.

The `scroll_slot.png` empty-slot hint is the 16x16 image supplied and hand-edited
by the project owner, based on a scroll silhouette and selected interior pixel
positions. It replaced the runtime outline generator in 0.1.0.5 and is used as supplied.

Source study used a 3.16.3 reference tree, not represented as exact 3.16.4 release
source. API signatures, compilation and tests described in [TESTING.md](TESTING.md)
use the 3.16.4 release JAR.

## Gradle wrapper

The included standard Gradle wrapper is licensed under Apache License 2.0.
Its full license is embedded in `gradle-wrapper.jar` and also supplied separately
in [licenses/Gradle-Wrapper-Apache-2.0.txt](licenses/Gradle-Wrapper-Apache-2.0.txt).
