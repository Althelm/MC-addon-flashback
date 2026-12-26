package ru.flashback.cinematic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entrypoint for the unofficial Flashback cinematic addon. */
public final class FlashbackCinematic implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("flashback_cinematic");

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(ShaderRenderTools::tick);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> CinematicTools.tick(minecraft));
        if ("1".equals(System.getenv("FLASHBACK_CINEMATIC_SMOKE_TEST"))) {
            ExportMixinSmokeTest.run();
        }
        LOGGER.info("Flashback Cinematic Tools initialized");
    }
}
