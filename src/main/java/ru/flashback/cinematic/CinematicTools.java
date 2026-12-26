package ru.flashback.cinematic;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.combo_options.TrackingBodyPart;
import com.moulberry.flashback.combo_options.WeatherOverride;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.impl.CameraOrbitKeyframe;
import com.moulberry.flashback.keyframe.impl.TrackEntityKeyframe;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import com.moulberry.flashback.keyframe.types.CameraOrbitKeyframeType;
import com.moulberry.flashback.keyframe.types.TrackEntityKeyframeType;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiIO;
import imgui.moulberry90.type.ImString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLScancode;

import java.nio.ByteBuffer;
import java.util.UUID;

/** UI and input handling for the addon. All scene changes use Flashback's own types. */
public final class CinematicTools {
    private static final float[] orbitRadius = {8.0f};
    private static final int[] orbitDuration = {100};
    private static final float[] fixedCenter = {0.0f, 0.0f, 0.0f};
    private static final ImString entityUuid = new ImString();

    private static UUID centerReplay;
    private static UUID lastSelectedEntity;
    private static int lastRollDirection;
    private static long nextRollRepeatNanos;

    private CinematicTools() {
    }

    /** Called from the client tick event; Q/E are intentionally editor-only. */
    public static void tick(Minecraft minecraft) {
        if (ReplayUI.isActive()) {
            captureSelectedEntity();
        }
        if (!ReplayUI.isActive() || Flashback.isExporting() || ReplayUI.hasAnyPopupOpen || minecraft.gui.screen() != null) {
            resetRollInput();
            return;
        }

        EditorState state = EditorStateManager.getCurrent();
        if (state == null || !(state.replayVisuals instanceof ManualRollAccess)) {
            resetRollInput();
            return;
        }

        ImGuiIO io = ReplayUI.getIO();
        if (io == null || io.getWantTextInput()) {
            resetRollInput();
            return;
        }

        ByteBuffer keyboardState = SDLKeyboard.SDL_GetKeyboardState();
        if (keyboardState == null) {
            resetRollInput();
            return;
        }
        boolean qDown = keyboardState.get(SDLScancode.SDL_SCANCODE_Q) != 0;
        boolean eDown = keyboardState.get(SDLScancode.SDL_SCANCODE_E) != 0;
        int direction = qDown == eDown ? 0 : (qDown ? -1 : 1);
        if (direction == 0) {
            resetRollInput();
            return;
        }

        boolean shiftDown = keyboardState.get(SDLScancode.SDL_SCANCODE_LSHIFT) != 0
                || keyboardState.get(SDLScancode.SDL_SCANCODE_RSHIFT) != 0;
        long now = System.nanoTime();
        boolean newPress = direction != lastRollDirection;
        if (newPress || now >= nextRollRepeatNanos) {
            float step = shiftDown ? 5.0f : 1.0f;
            adjustRoll(state, direction * step);
            // Delay repeats briefly so a tap is precise, then allow held-key adjustment.
            nextRollRepeatNanos = now + (newPress ? 250_000_000L : 45_000_000L);
        }
        lastRollDirection = direction;
    }

    /** Called inside Flashback's Visuals ImGui window, before its Other section. */
    public static void render() {
        ReplayServer server = Flashback.getReplayServer();
        if (server == null) {
            return;
        }

        EditorState state = server.getEditorState();
        if (state == null || !(state.replayVisuals instanceof ManualRollAccess rollAccess)
                || !(state.replayVisuals instanceof VerticalFrameGuideAccess guideAccess)) {
            return;
        }

        ensureLookCenter(server);
        captureSelectedEntity();

        ImGuiHelper.separatorWithText(I18n.get("flashback_cinematic.title"));
        ImGui.textWrapped(I18n.get("flashback_cinematic.hotkeys"));

        ImGuiHelper.separatorWithText(I18n.get("flashback_cinematic.orbit"));
        ImGuiHelper.inputFloat(I18n.get("flashback_cinematic.radius"), orbitRadius);
        ImGuiHelper.inputInt(I18n.get("flashback_cinematic.duration"), orbitDuration);
        ImGuiHelper.inputFloat(I18n.get("flashback_cinematic.center"), fixedCenter);

        int fixedAction = ImGuiHelper.buttons(
                I18n.get("flashback_cinematic.use_look_point"),
                I18n.get("flashback_cinematic.orbit_point")
        );
        if (fixedAction == 0) {
            runAction(() -> {
                if (!updateLookCenter(Minecraft.getInstance())) {
                    notify("flashback_cinematic.no_camera");
                }
            });
        } else if (fixedAction == 1) {
            runAction(() -> addFixedOrbit(state, server));
        }

        ImGui.inputText(I18n.get("flashback_cinematic.entity_uuid"), entityUuid);
        if (ImGuiHelper.buttons(I18n.get("flashback_cinematic.orbit_entity")) == 0) {
            runAction(() -> addEntityOrbit(state, server));
        }
        ImGui.textWrapped(I18n.get("flashback_cinematic.entity_hint"));

        ImGuiHelper.separatorWithText(I18n.get("flashback_cinematic.weather"));
        int weatherAction = ImGuiHelper.buttons(
                I18n.get("flashback_cinematic.weather_clear"),
                I18n.get("flashback_cinematic.weather_rain"),
                I18n.get("flashback_cinematic.weather_thunder")
        );
        if (weatherAction == 0) {
            runAction(() -> setWeather(state, WeatherOverride.CLEAR));
        } else if (weatherAction == 1) {
            runAction(() -> setWeather(state, WeatherOverride.RAINING));
        } else if (weatherAction == 2) {
            runAction(() -> setWeather(state, WeatherOverride.THUNDERING));
        }

        weatherAction = ImGuiHelper.buttons(
                I18n.get("flashback_cinematic.weather_snow"),
                I18n.get("flashback_cinematic.weather_overcast"),
                I18n.get("flashback_cinematic.weather_recorded")
        );
        if (weatherAction == 0) {
            runAction(() -> setWeather(state, WeatherOverride.SNOWING));
        } else if (weatherAction == 1) {
            runAction(() -> setWeather(state, WeatherOverride.OVERCAST));
        } else if (weatherAction == 2) {
            runAction(() -> setWeather(state, WeatherOverride.NONE));
        }

        ImGuiHelper.separatorWithText(I18n.get("flashback_cinematic.roll"));
        float[] rollValue = {rollAccess.flashbackCinematic$getRollOffset()};
        if (ImGuiHelper.inputFloat(I18n.get("flashback_cinematic.roll_offset"), rollValue)) {
            setRoll(state, rollValue[0]);
        }

        int rollAction = ImGuiHelper.buttons(
                I18n.get("flashback_cinematic.roll_minus"),
                I18n.get("flashback_cinematic.roll_plus"),
                I18n.get("flashback_cinematic.roll_reset")
        );
        if (rollAction == 0) {
            runAction(() -> adjustRoll(state, -10.0f));
        } else if (rollAction == 1) {
            runAction(() -> adjustRoll(state, 10.0f));
        } else if (rollAction == 2) {
            runAction(() -> {
                setRoll(state, 0.0f);
                notify("flashback_cinematic.roll_reset_done");
            });
        }

        ImGuiHelper.separatorWithText(I18n.get("flashback_cinematic.vertical_guide"));
        boolean verticalGuideEnabled = guideAccess.flashbackCinematic$getVerticalGuideEnabled();
        if (ImGui.checkbox(I18n.get("flashback_cinematic.vertical_guide_enable"), verticalGuideEnabled)) {
            guideAccess.flashbackCinematic$setVerticalGuideEnabled(!verticalGuideEnabled);
            state.markDirty();
        }

        int verticalGuideMode = ImGuiHelper.buttons(
                I18n.get("flashback_cinematic.vertical_guide_thirds"),
                I18n.get("flashback_cinematic.vertical_guide_center"),
                I18n.get("flashback_cinematic.vertical_guide_both")
        );
        if (verticalGuideMode >= 0
                && verticalGuideMode != guideAccess.flashbackCinematic$getVerticalGuideMode()) {
            guideAccess.flashbackCinematic$setVerticalGuideMode(verticalGuideMode);
            state.markDirty();
        }
        ImGui.textWrapped(I18n.get("flashback_cinematic.vertical_guide_hint"));
    }

    private static void ensureLookCenter(ReplayServer server) {
        UUID replayId = server.getMetadata().replayIdentifier;
        if (centerReplay == null || !centerReplay.equals(replayId)) {
            centerReplay = replayId;
            updateLookCenter(Minecraft.getInstance());
        }
    }

    private static void captureSelectedEntity() {
        UUID selected = ReplayUI.getSelectedEntity();
        if (selected != null && !selected.equals(lastSelectedEntity)) {
            entityUuid.set(selected.toString());
            lastSelectedEntity = selected;
        } else if (selected == null) {
            lastSelectedEntity = null;
        }
    }

    private static boolean updateLookCenter(Minecraft minecraft) {
        Entity camera = cameraEntity(minecraft);
        if (camera == null) {
            return false;
        }
        Vec3 look = camera.getLookAngle();
        if (look.lengthSqr() < 1.0E-8) {
            return false;
        }
        float radius = validRadiusOrDefault();
        Vec3 center = camera.getEyePosition().add(look.normalize().scale(radius));
        fixedCenter[0] = (float) center.x;
        fixedCenter[1] = (float) center.y;
        fixedCenter[2] = (float) center.z;
        return true;
    }

    private static void addFixedOrbit(EditorState state, ReplayServer server) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity camera = cameraEntity(minecraft);
        if (camera == null) {
            notify("flashback_cinematic.no_camera");
            return;
        }
        if (!validRadius()) {
            notify("flashback_cinematic.invalid_radius");
            return;
        }
        if (!Float.isFinite(fixedCenter[0]) || !Float.isFinite(fixedCenter[1]) || !Float.isFinite(fixedCenter[2])) {
            notify("flashback_cinematic.invalid_center");
            return;
        }

        Vec3 eye = camera.getEyePosition();
        Vec3 center = new Vec3(fixedCenter[0], fixedCenter[1], fixedCenter[2]);
        Vec3 look = center.subtract(eye);
        if (look.lengthSqr() < 1.0E-8) {
            notify("flashback_cinematic.invalid_center");
            return;
        }
        look = look.normalize();
        float[] angles = anglesFromLook(look);
        float radius = orbitRadius[0];
        Vector3d centerVector = new Vector3d(center.x, center.y, center.z);

        CameraOrbitKeyframe first = new CameraOrbitKeyframe(
                centerVector, radius, angles[0], angles[1], InterpolationType.LINEAR);
        CameraOrbitKeyframe second = new CameraOrbitKeyframe(
                new Vector3d(centerVector), radius, angles[0] + 360.0f, angles[1], InterpolationType.LINEAR);

        int start = server.getReplayTick();
        int end = CinematicKeyframes.insertPair(
                state, server, CameraOrbitKeyframeType.INSTANCE, first, second, orbitDuration[0]);
        notifyOrbitResult(start, end);
    }

    private static void addEntityOrbit(EditorState state, ReplayServer server) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity camera = cameraEntity(minecraft);
        if (camera == null) {
            notify("flashback_cinematic.no_camera");
            return;
        }
        Entity target = findTargetEntity(minecraft);
        if (target == null) {
            notify("flashback_cinematic.no_entity");
            return;
        }
        if (!validRadius()) {
            notify("flashback_cinematic.invalid_radius");
            return;
        }

        Vec3 targetPosition = target.getPosition(1.0f);
        Vec3 look = targetPosition.subtract(camera.getEyePosition());
        if (look.lengthSqr() < 1.0E-8) {
            notify("flashback_cinematic.invalid_center");
            return;
        }
        look = look.normalize();
        float[] angles = anglesFromLook(look);
        float radius = orbitRadius[0];
        float nativeRoll = state.replayVisuals.overrideRoll
                ? state.replayVisuals.overrideRollAmount : 0.0f;

        // ROOT is a stable world-space pivot. A Z view offset with ROOT produces
        // a spherical orbit while the native handler keeps looking at the target.
        TrackEntityKeyframe first = new TrackEntityKeyframe(
                target.getUUID(), TrackingBodyPart.ROOT, angles[0], angles[1],
                new Vector3d(), new Vector3d(0.0, 0.0, radius), nativeRoll, InterpolationType.LINEAR);
        TrackEntityKeyframe second = new TrackEntityKeyframe(
                target.getUUID(), TrackingBodyPart.ROOT, angles[0] + 360.0f, angles[1],
                new Vector3d(), new Vector3d(0.0, 0.0, radius), nativeRoll, InterpolationType.LINEAR);

        int start = server.getReplayTick();
        int end = CinematicKeyframes.insertPair(
                state, server, TrackEntityKeyframeType.INSTANCE, first, second, orbitDuration[0]);
        notifyOrbitResult(start, end);
    }

    private static Entity cameraEntity(Minecraft minecraft) {
        Entity camera = minecraft.getCameraEntity();
        return camera != null ? camera : minecraft.player;
    }

    private static Entity findTargetEntity(Minecraft minecraft) {
        if (minecraft.level == null) {
            return null;
        }

        String uuidText = ImGuiHelper.getString(entityUuid).trim();
        if (!uuidText.isEmpty()) {
            try {
                UUID uuid = UUID.fromString(uuidText);
                Entity entity = minecraft.level.getEntity(uuid);
                return entity != null && entity != minecraft.player ? entity : null;
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }

        // The selection popup clears its UUID when closed, so the text field above
        // is the persistent way to choose an entity. These fallbacks cover the
        // currently open popup and an already spectating non-player camera.
        UUID selected = ReplayUI.getSelectedEntity();
        if (selected != null) {
            Entity entity = minecraft.level.getEntity(selected);
            if (entity != null && entity != minecraft.player) {
                return entity;
            }
        }

        Entity camera = minecraft.getCameraEntity();
        return camera != null && camera != minecraft.player ? camera : null;
    }

    private static float[] anglesFromLook(Vec3 look) {
        double horizontal = Math.sqrt(look.x * look.x + look.z * look.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) Math.toDegrees(Math.atan2(-look.y, horizontal));
        return new float[]{yaw, pitch};
    }

    private static void notifyOrbitResult(int start, int end) {
        if (end < 0) {
            notify("flashback_cinematic.invalid_duration");
        } else {
            notify("flashback_cinematic.orbit_added", start, end);
        }
    }

    private static void setWeather(EditorState state, WeatherOverride weather) {
        // Flashback 0.43.6 reads visual overrides during rendering. Its old
        // LevelRenderer.needsUpdate() invalidation is no longer required here.
        state.replayVisuals.overrideWeatherMode = weather;
        state.markDirty();
        notify("flashback_cinematic.weather_changed", weather.text());
    }

    private static void adjustRoll(EditorState state, float delta) {
        if (!(state.replayVisuals instanceof ManualRollAccess roll)) {
            return;
        }
        float current = roll.flashbackCinematic$getRollOffset();
        setRoll(state, current + delta);
    }

    private static void setRoll(EditorState state, float value) {
        if (!(state.replayVisuals instanceof ManualRollAccess roll)) {
            return;
        }
        float clamped = clampRoll(value);
        if (Float.compare(roll.flashbackCinematic$getRollOffset(), clamped) == 0) {
            return;
        }
        roll.flashbackCinematic$setRollOffset(clamped);
        state.markDirty();
    }

    private static float clampRoll(float value) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        return Math.max(-180.0f, Math.min(180.0f, value));
    }

    private static boolean validRadius() {
        return Float.isFinite(orbitRadius[0]) && orbitRadius[0] > 0.0f;
    }

    private static float validRadiusOrDefault() {
        return validRadius() ? orbitRadius[0] : 8.0f;
    }

    private static void runAction(Runnable action) {
        try {
            action.run();
        } catch (Exception exception) {
            FlashbackCinematic.LOGGER.error("Cinematic action failed", exception);
            String message = exception.getMessage() == null
                    ? exception.getClass().getSimpleName() : exception.getMessage();
            notify("flashback_cinematic.action_failed", message);
        }
    }

    private static void notify(String key, Object... args) {
        ReplayUI.setInfoOverlayShort(I18n.get(key, args));
    }

    private static void resetRollInput() {
        lastRollDirection = 0;
        nextRollRepeatNanos = 0L;
    }
}
