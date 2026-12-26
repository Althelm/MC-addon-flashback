package ru.flashback.cinematic;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.combo_options.WeatherOverride;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.impl.CameraOrbitKeyframe;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import com.moulberry.flashback.keyframe.types.CameraOrbitKeyframeType;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorState;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLScancode;

import java.nio.ByteBuffer;

/** UI and input handling for the addon. All scene changes use Flashback's own types. */
public final class CinematicTools {
    private static final float[] orbitRadius = {8.0f};
    private static final int[] orbitDuration = {100};

    private static int lastRollDirection;
    private static long nextRollRepeatNanos;

    private CinematicTools() {
    }

    /** Called from the client tick event; Q/E are intentionally editor-only. */
    public static void tick(Minecraft minecraft) {
        if (!ReplayUI.isActive() || Flashback.isExporting() || ReplayUI.hasAnyPopupOpen || minecraft.gui.screen() != null) {
            resetRollInput();
            return;
        }

        ReplayServer server = Flashback.getReplayServer();
        EditorState state = server == null ? null : server.getEditorState();
        if (state == null) {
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
            adjustRoll(state, server, direction * step);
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
        if (state == null || !(state.replayVisuals instanceof VerticalFrameGuideAccess guideAccess)) {
            return;
        }

        ImGuiHelper.separatorWithText(I18n.get("flashback_cinematic.title"));
        ImGui.textWrapped(I18n.get("flashback_cinematic.hotkeys"));

        ImGuiHelper.separatorWithText(I18n.get("flashback_cinematic.orbit"));
        ImGui.textWrapped(I18n.get("flashback_cinematic.orbit_hint"));
        ImGuiHelper.inputFloat(I18n.get("flashback_cinematic.radius"), orbitRadius);
        ImGuiHelper.inputInt(I18n.get("flashback_cinematic.duration"), orbitDuration);
        if (ImGuiHelper.buttons(I18n.get("flashback_cinematic.orbit_from_camera")) == 0) {
            runAction(() -> addOrbit(state, server));
        }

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
        ImGui.textWrapped(I18n.get("flashback_cinematic.roll_hint"));
        float[] rollValue = {currentRoll(state)};
        if (ImGuiHelper.inputFloat(I18n.get("flashback_cinematic.roll_keyframe"), rollValue)) {
            runAction(() -> setRoll(state, server, rollValue[0]));
        }

        int rollAction = ImGuiHelper.buttons(
                I18n.get("flashback_cinematic.roll_minus"),
                I18n.get("flashback_cinematic.roll_plus"),
                I18n.get("flashback_cinematic.roll_reset")
        );
        if (rollAction == 0) {
            runAction(() -> adjustRoll(state, server, -10.0f));
        } else if (rollAction == 1) {
            runAction(() -> adjustRoll(state, server, 10.0f));
        } else if (rollAction == 2) {
            runAction(() -> {
                setRoll(state, server, 0.0f);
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

    /** Creates a native orbit around the point in front of the current camera. */
    private static void addOrbit(EditorState state, ReplayServer server) {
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

        Vec3 eye = camera.getEyePosition();
        Vec3 look = camera.getLookAngle();
        if (look.lengthSqr() < 1.0E-8) {
            notify("flashback_cinematic.no_camera");
            return;
        }
        look = look.normalize();
        float radius = orbitRadius[0];
        // The current eye is one radius behind the look point. Thus the first
        // native orbit keyframe starts at the selected camera, with no manual
        // center, distance, yaw, or pitch setup required by the user.
        Vec3 center = eye.add(look.scale(radius));
        float[] angles = anglesFromLook(look);
        float roll = currentRoll(state);
        Vector3d centerVector = new Vector3d(center.x, center.y, center.z);

        CameraOrbitKeyframe first = new CameraOrbitKeyframe(
                centerVector, radius, angles[0], angles[1], InterpolationType.LINEAR);
        CameraOrbitKeyframe second = new CameraOrbitKeyframe(
                new Vector3d(centerVector), radius, angles[0] + 360.0f, angles[1], InterpolationType.LINEAR);
        CinematicOrbitRoll.set(first, roll);
        CinematicOrbitRoll.set(second, roll);

        int start = server.getReplayTick();
        int end = CinematicKeyframes.insertPair(
                state, server, CameraOrbitKeyframeType.INSTANCE, first, second, orbitDuration[0]);
        notifyOrbitResult(start, end);
    }

    private static Entity cameraEntity(Minecraft minecraft) {
        Entity camera = minecraft.getCameraEntity();
        return camera != null ? camera : minecraft.player;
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
        // Flashback 0.50.0 reads visual overrides during rendering. Its old
        // LevelRenderer.needsUpdate() invalidation is no longer required here.
        state.replayVisuals.overrideWeatherMode = weather;
        state.markDirty();
        notify("flashback_cinematic.weather_changed", weather.text());
    }

    private static float currentRoll(EditorState state) {
        return state.replayVisuals.overrideRoll ? state.replayVisuals.overrideRollAmount : 0.0f;
    }

    private static void adjustRoll(EditorState state, ReplayServer server, float delta) {
        setRoll(state, server, currentRoll(state) + delta);
    }

    private static void setRoll(EditorState state, ReplayServer server, float value) {
        float clamped = clampRoll(value);
        // Use Flashback's native roll override for immediate feedback. If a
        // camera/orbit keyframe exists at the playhead, update that keyframe too,
        // so the value is saved, interpolated, and undoable like other parameters.
        state.replayVisuals.overrideRoll = true;
        state.replayVisuals.overrideRollAmount = clamped;
        CinematicKeyframes.setRollAtPlayhead(state, server, clamped);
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
