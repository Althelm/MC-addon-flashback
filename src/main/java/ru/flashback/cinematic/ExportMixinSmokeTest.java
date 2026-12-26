package ru.flashback.cinematic;

/**
 * Test-only client harness for export mixin targets. It is enabled by the
 * smoke-test script through FLASHBACK_CINEMATIC_SMOKE_TEST and does nothing in
 * a normal game launch.
 */
public final class ExportMixinSmokeTest {
    private static final String[] TARGETS = {
            "com.moulberry.flashback.exporting.ExportJob",
            "com.moulberry.flashback.editor.ui.windows.StartExportWindow",
            "com.moulberry.flashback.editor.ui.windows.ExportDoneWindow",
            "com.moulberry.flashback.editor.ui.windows.ExportQueueWindow",
            "com.moulberry.flashback.editor.ui.windows.ExportScreenshotWindow"
    };

    private ExportMixinSmokeTest() {
    }

    public static void run() {
        ClassLoader loader = ExportMixinSmokeTest.class.getClassLoader();
        for (String target : TARGETS) {
            try {
                // Loading without initialization still runs Fabric's class
                // transformation, including every required mixin injector.
                Class.forName(target, false, loader);
            } catch (Throwable throwable) {
                throw new AssertionError("Could not load export mixin target " + target, throwable);
            }
        }
        FlashbackCinematic.LOGGER.info("Flashback Cinematic Tools export mixin targets loaded");
    }
}
