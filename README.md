# Flashback Cinematic Tools

Unofficial client-side Fabric addon for **Minecraft 26.3** and **Flashback 0.50.0**. It adds cinematography helpers to Flashback's existing **Visuals** window; it is not a copy or a fork of Flashback.

## Features

- **Fixed-point orbit:** choose a radius, duration, and center, then create two native `camera_orbit` keyframes. **Use look point** fills the center in front of the current replay camera.
- **Entity orbit:** right-click an entity in the replay to fill its UUID, or paste a UUID manually. With an empty UUID field, the addon uses the current selection or a non-player camera target. It creates native `track_entity` keyframes using the entity ROOT anchor, so the orbit follows a moving entity.
- **Weather:** clear, rain, thunder, snow, overcast, or restore the recording's weather (`NONE` override).
- **Camera roll:** **Q/E** changes the manual roll by 1 degree, **Shift+Q/E** by 5 degrees, and holding repeats the adjustment. The Visuals window also has direct input, ±10 degree buttons, and reset.
- **Reels / TikTok / Shorts guide:** enable a centered **9:16 crop guide** inside the current 16:9 viewport, with thirds, center, or both sets of lines. It is an editor-only composition aid and does not change export dimensions.

Orbit actions use Flashback's normal keyframe tracks and undo/redo history. If the requested duration extends past the recording, the second keyframe is placed at the recording end.

The manual roll offset is stored in the replay's editor state and is applied after Flashback's native roll. It is included when Flashback copies the editor state for export. **It is a constant manual offset, not an animated roll keyframe on the timeline.** The orbit and weather settings are saved with the editor state.

## Requirements

- Java 25 or newer
- Fabric Loader 0.19.5 or newer
- Fabric API 0.170.0+26.3
- Flashback 0.50.0 for Minecraft 26.3

This version is intentionally pinned to Flashback 0.50.0 internals. Do not install this jar with another Minecraft or Flashback branch; the mixins target version-specific classes and UI layout.

## Build

With JDK 25 installed, run:

```bash
./gradlew build
```

The default compile dependency is the Modrinth artifact for Flashback 0.50.0 on MC 26.3:

```text
maven.modrinth:4das1Fjq:U1mfuj15
```

For an offline build, or to compile against the exact jar installed in your game, place the matching **primary client jar** at `libs/flashback.jar`. The build then uses that file instead of the Modrinth dependency. Do not commit or redistribute Flashback jars; Flashback has its own license.

The addon jar is written to:

```text
build/libs/flashback-cinematic-1.1.0.jar
```

Minecraft 26.3 is unobfuscated, so the build uses Loom's native no-remap mode rather than intermediary mappings. CI runs the JUnit geometry tests, validates the produced jar and Java 25 bytecode, and launches the real client with that packaged jar under a virtual display to check addon initialization and mixin loading. The CI artifact includes the jars, JUnit XML reports, and client smoke-test log.

## Install and use

1. Back up your Flashback replay editor states.
2. Install Fabric API, Flashback, and this addon jar in the same Minecraft 26.3 client instance.
3. Open a replay and open **Visuals**.
4. Find **Cinematic Tools (addon)** near the bottom of that window.
5. Set the playhead, choose an orbit or weather option, and use Q/E for roll.
6. For Reels, TikTok, or Shorts, enable **Show centered 9:16 crop guide** and choose **Thirds**, **Center**, or **Both**. The guide stays centered in the current 16:9 viewport and is not included in exports.

Entity UUIDs are filled from Flashback's right-click entity popup when possible. The text field remains available because that popup clears its transient selection when closed.

## Compatibility note

Flashback does not expose a stable public addon API for these internals. This addon uses mixins into the 0.50.0 camera, editor-state, keyframe, and Visuals classes. One small compatibility hook also handles Flashback 0.50.0's missing base-serializer dispatch for `track_entity` keyframes, preventing entity-orbit autosave/history failures.

## License

The addon source is available under the MIT license. Flashback, Minecraft, Fabric, and their dependencies remain under their respective licenses.
