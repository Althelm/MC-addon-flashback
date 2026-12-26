package ru.flashback.cinematic;

import com.moulberry.flashback.FlashbackGson;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import com.moulberry.flashback.keyframe.impl.CameraOrbitKeyframe;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import net.minecraft.client.Minecraft;
import org.joml.Vector3d;

/** Temporary client-side validation harness; removed after the smoke-test run. */
public final class CinematicOrbitRollSmokeTest {
    private CinematicOrbitRollSmokeTest() {
    }

    public static void run() {
        CameraOrbitKeyframe first = new CameraOrbitKeyframe(
                new Vector3d(1.0, 2.0, 3.0), 8.0f, 10.0f, 20.0f, InterpolationType.LINEAR);
        CameraOrbitKeyframe second = new CameraOrbitKeyframe(
                new Vector3d(1.0, 2.0, 3.0), 8.0f, 370.0f, 20.0f, InterpolationType.LINEAR);
        CinematicOrbitRoll.set(first, 25.0f);
        CinematicOrbitRoll.set(second, 65.0f);

        CameraOrbitKeyframe copy = (CameraOrbitKeyframe) first.copy();
        require(CinematicOrbitRoll.get(copy) == 25.0f, "copy lost roll");

        KeyframeChange firstChange = first.createChange();
        KeyframeChange secondChange = second.createChange();
        require(CinematicOrbitRoll.get(firstChange) == 25.0f, "createChange lost roll");
        KeyframeChange halfway = firstChange.interpolate(secondChange, 0.5);
        require(Math.abs(CinematicOrbitRoll.get(halfway) - 45.0f) < 0.001f, "interpolation lost roll");

        String json = FlashbackGson.COMPRESSED.toJson(first, Keyframe.class);
        require(json.contains("\"roll\":25.0"), "JSON did not contain roll: " + json);
        Keyframe decoded = FlashbackGson.COMPRESSED.fromJson(json, Keyframe.class);
        require(CinematicOrbitRoll.get(decoded) == 25.0f, "JSON round trip lost roll");

        if (Minecraft.getInstance() != null) {
            double[] appliedRoll = {Float.NaN};
            KeyframeHandler handler = new KeyframeHandler() {
                @Override
                public boolean supportsKeyframeChange(Class<? extends KeyframeChange> clazz) {
                    return true;
                }

                @Override
                public void applyCameraPosition(Vector3d position, double yaw, double pitch, double roll) {
                    appliedRoll[0] = roll;
                }
            };
            firstChange.apply(handler);
            require(appliedRoll[0] == 25.0, "native apply lost roll: " + appliedRoll[0]);
        }

        FlashbackCinematic.LOGGER.info("Flashback Cinematic Tools orbit roll self-test passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
