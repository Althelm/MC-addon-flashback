package ru.flashback.cinematic;

import com.moulberry.flashback.FlashbackGson;
import com.moulberry.flashback.visuals.ReplayVisuals;

/** Temporary client smoke harness; removed before the 1.3.0 release. */
public final class ShaderRenderSmokeTest {
    private ShaderRenderSmokeTest() {
    }

    public static void run() {
        ReplayVisuals visuals = new ReplayVisuals();
        require(visuals instanceof ShaderRenderAccess, "ReplayVisuals mixin interface is missing");
        ((ShaderRenderAccess) visuals).flashbackCinematic$setShaderRenderingEnabled(true);
        String json = FlashbackGson.COMPRESSED.toJson(visuals, ReplayVisuals.class);
        require(json.contains("flashbackCinematicShaderRenderingEnabled"), "shader setting was not serialized: " + json);
        ReplayVisuals decoded = FlashbackGson.COMPRESSED.fromJson(json, ReplayVisuals.class);
        require(decoded instanceof ShaderRenderAccess, "decoded ReplayVisuals mixin interface is missing");
        require(((ShaderRenderAccess) decoded).flashbackCinematic$isShaderRenderingEnabled(), "shader setting was not restored");
        FlashbackCinematic.LOGGER.info("Flashback Cinematic Tools shader persistence self-test passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
