# Flashback Cinematic Tools

Unofficial client-side Fabric addon for **Minecraft 26.3** and **Flashback 0.50.0**. It adds cinematography helpers to Flashback's existing **Visuals** window; it is not a copy or a fork of Flashback.

## Features

- **Automatic camera orbit:** set a radius and duration, then choose **Orbit from current camera**. The addon starts at the current replay camera and automatically places the orbit center one radius ahead of its view. It creates two native `camera_orbit` keyframes; no center, entity UUID, yaw, pitch, or distance setup is required.
- **Camera roll on the timeline:** **Q/E** adjusts Flashback's native camera roll by 1 degree, **Shift+Q/E** by 5 degrees, and holding repeats the adjustment. If a camera or orbit keyframe exists at the playhead, its native `roll` is updated too. The native keyframe editor also exposes **Roll** for orbit keyframes, so roll can be animated, interpolated, undone/redone, saved, and exported like position and rotation.
- **Weather:** clear, rain, thunder, snow, overcast, or restore the recording's weather (`NONE` override).
- **Reels / TikTok / Shorts guide:** enable a centered **9:16 crop guide** inside the current 16:9 viewport, with thirds, center, or both sets of lines. It is an editor-only composition aid and does not change export dimensions.
- **Shader-aware rendering:** when Iris or OptiFine is installed, **Export Video → Capture options** and **Export Screenshot** include **Рендер с шейдерами** (**Render with shaders**). The setting is saved with the replay and copied into each video, screenshot, and queued export. Starting a shader-enabled video, screenshot, or queued export enables the shader pack where the installed mod exposes a supported API, then waits ten seconds before handing the job to Flashback's actual renderer. During that wait the screen shows exactly **Производится включение шейдеров**. Video, screenshot, single-queue, and **Start All** paths are all gated; ordinary non-shader exports keep their existing behavior. Shaders are switched off automatically after a single shader export or after the last job in a queue, while remaining enabled between queued jobs.

Orbit and roll actions use Flashback's normal keyframe tracks and undo/redo history. If the requested orbit duration extends past the recording, the second keyframe is placed at the recording end.

Roll is stored in native camera/orbit keyframes, not in a separate addon camera offset. Flashback's native `ReplayVisuals.overrideRoll` is used only for immediate Q/E feedback; an exact keyframe at the playhead is updated as part of the same native timeline workflow.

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
build/libs/flashback-cinematic-1.3.4.jar
```

Minecraft 26.3 is unobfuscated, so the build uses Loom's native no-remap mode rather than intermediary mappings. CI runs the JUnit geometry tests, validates the produced jar and Java 25 bytecode, and launches the real client with that packaged jar under a virtual display to check addon initialization and mixin loading. The CI artifact includes the jars, JUnit XML reports, and client smoke-test log.

## Install and use

1. Back up your Flashback replay editor states.
2. Install Fabric API, Flashback, and this addon jar in the same Minecraft 26.3 client instance.
3. Open a replay and use **Visuals** for orbit, roll, weather, and the 9:16 guide.
4. Open **Export Video**. With Iris or OptiFine installed, enable **Рендер с шейдерами** under **Capture options** (**Параметры захвата**). The same option is available in **Export Screenshot**.
5. Set the playhead, choose **Orbit from current camera**, or use Q/E for native roll. Open a camera/orbit keyframe in **Timeline** to edit its roll directly.
6. For Reels, TikTok, or Shorts, enable **Show centered 9:16 crop guide** and choose **Thirds**, **Center**, or **Both**. The guide stays centered in the current 16:9 viewport and is not included in exports.

## Compatibility note

Version 1.3.2 moves **Рендер с шейдерами** from **Visuals → World** to **Export Video → Capture options** and **Export Screenshot**, so the control is next to the export settings it affects.

Version 1.3.3 handles shader-rendered **Start All** queues with one shader-loading delay at the start. Subsequent jobs drain natively without repeating that delay. Intermediate completion popups are suppressed while another queued job is running or waiting; the final job’s completion popup remains.

Version 1.3.4 automatically disables Iris or OptiFine shaders after a single shader-enabled export and after the final job of a queue. Shaders stay enabled between queued jobs so they are not repeatedly reloaded.

Flashback does not expose a stable public addon API for these internals. This addon uses mixins into the 0.50.0 camera, editor-state, keyframe, Visuals, replay-overlay, and export-window classes. The orbit mixins add roll to Flashback's existing native orbit keyframe/change and JSON adapter, preserving native interpolation, camera-path rendering, history, autosave, and export. A small compatibility hook also keeps native `track_entity` keyframes serializable. Shader-mod APIs are accessed reflectively and are optional; the addon does not bundle Iris or OptiFine.

## License

The addon source is available under the MIT license. Flashback, Minecraft, Fabric, and their dependencies remain under their respective licenses.
