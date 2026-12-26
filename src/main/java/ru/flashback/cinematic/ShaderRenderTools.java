package ru.flashback.cinematic;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.exporting.ExportJob;
import com.moulberry.flashback.exporting.ExportJobQueue;
import com.moulberry.flashback.exporting.ExportSettings;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiCond;
import imgui.moulberry90.flag.ImGuiWindowFlags;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

import java.lang.reflect.Method;
import java.util.ArrayDeque;

/**
 * Shader-aware export scheduling for Flashback 0.50.0.
 *
 * <p>ExportJob.run() deliberately blocks the client thread while it renders and
 * encodes a video. A sleep in that method would therefore also block the status
 * message. Instead, an export which requested shaders stays outside
 * Flashback.EXPORT_JOB for ten seconds. Normal client frames and the replay
 * overlay continue to run, and only then is the job handed back to Flashback.</p>
 */
public final class ShaderRenderTools {
    private static final long SHADER_LOAD_DELAY_NANOS = 10_000_000_000L;
    private static final String SHADER_LOAD_STATUS = "Производится включение шейдеров";

    private static final ArrayDeque<PendingExport> pendingExports = new ArrayDeque<>();
    private static PendingExport delayingExport;
    private static long delayStartedNanos;
    private static boolean queueSessionActive;
    private static boolean queueShaderDelayHandled;
    private static boolean shaderRenderSessionActive;

    private ShaderRenderTools() {
    }

    private record PendingExport(ExportJob job, boolean delay, boolean queueJob) {
    }

    /** The checkbox is available only with one of the requested shader mods. */
    public static boolean isShaderModInstalled() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("iris") || loader.isModLoaded("optifine");
    }

    /** Called from the video and screenshot export windows' capture options. */
    public static void renderCheckbox() {
        if (!isShaderModInstalled()) {
            return;
        }

        EditorState state = EditorStateManager.getCurrent();
        if (state == null || !(state.replayVisuals instanceof ShaderRenderAccess access)) {
            return;
        }

        boolean enabled = access.flashbackCinematic$isShaderRenderingEnabled();
        if (ImGui.checkbox(I18n.get("flashback_cinematic.render_with_shaders"), enabled)) {
            access.flashbackCinematic$setShaderRenderingEnabled(!enabled);
            state.markDirty();
        }
        ImGuiHelper.tooltip(I18n.get("flashback_cinematic.render_with_shaders_hint"));
    }

    /** Returns whether this particular export captured the shader option. */
    public static boolean shouldDelay(ExportSettings settings) {
        if (settings == null || settings.editorState() == null || !isShaderModInstalled()) {
            return false;
        }
        return settings.editorState().replayVisuals instanceof ShaderRenderAccess access
                && access.flashbackCinematic$isShaderRenderingEnabled();
    }

    /**
     * Redirects Flashback.EXPORT_JOB writes from the video, screenshot and queue
     * windows. Non-shader exports retain the original immediate behaviour.
     */
    public static void requestExport(ExportJob job) {
        requestExport(job, false);
    }

    private static void requestExport(ExportJob job, boolean queueJob) {
        if (job == null) {
            return;
        }

        boolean delay = shouldDelay(job.getSettings());
        boolean busy = Flashback.EXPORT_JOB != null || delayingExport != null || !pendingExports.isEmpty();
        if (!delay && !busy) {
            Flashback.EXPORT_JOB = job;
            if (queueJob) {
                ExportJobQueue.drainingQueue = true;
            }
            return;
        }

        PendingExport pending = new PendingExport(job, delay, queueJob);
        if (!busy && delay) {
            beginDelay(pending);
        } else {
            // Do not overwrite an active/pending job if another export is started
            // while the shader-loading overlay is visible.
            pendingExports.addLast(pending);
        }
    }

    /**
     * Intercepts Start All before Flashback's queue-draining code constructs its
     * first job. The remaining jobs stay in ExportJobQueue and resume afterwards.
     */
    public static void interceptQueuedExport() {
        resetQueueSessionIfIdle();
        if (!ExportJobQueue.drainingQueue
                || Flashback.EXPORT_JOB != null
                || ExportJobQueue.queuedJobs.isEmpty()) {
            return;
        }

        if (!queueSessionActive) {
            // A queue is special only when at least one of its jobs uses shaders.
            // Looking ahead also covers a shader job queued after ordinary jobs.
            boolean shaderQueue = false;
            for (ExportSettings queuedSettings : ExportJobQueue.queuedJobs) {
                if (shouldDelay(queuedSettings)) {
                    shaderQueue = true;
                    break;
                }
            }
            if (!shaderQueue) {
                return;
            }
            queueSessionActive = true;
            queueShaderDelayHandled = false;
        }
        if (queueShaderDelayHandled) {
            // The first shader job already paid the one-time queue delay.
            // Let Flashback's native queue drain the remaining jobs.
            return;
        }

        ExportSettings settings = ExportJobQueue.queuedJobs.get(0);
        if (!shouldDelay(settings)) {
            // Ordinary jobs before the first shader job keep their native path.
            return;
        }

        ExportJob job = new ExportJob(settings);
        ExportJobQueue.queuedJobs.remove(0);
        ExportJobQueue.drainingQueue = false;
        queueShaderDelayHandled = true;
        requestExport(job, true);
    }

    /** Called at the start of each client tick, before Flashback's runTick mixin. */
    public static void tick(Minecraft minecraft) {
        resetQueueSessionIfIdle();
        if (Flashback.EXPORT_JOB != null) {
            return;
        }

        if (delayingExport != null) {
            if (System.nanoTime() - delayStartedNanos >= SHADER_LOAD_DELAY_NANOS) {
                PendingExport completed = delayingExport;
                delayingExport = null;
                // This is the only point at which a delayed job becomes visible
                // to Flashback's actual export runner.
                Flashback.EXPORT_JOB = completed.job;
                if (completed.queueJob) {
                    // Hand the rest of this queue back to Flashback now. Its next
                    // runTick will start the following job without another delay.
                    ExportJobQueue.drainingQueue = true;
                }
            }
            return;
        }

        if (!pendingExports.isEmpty()) {
            PendingExport next = pendingExports.removeFirst();
            if (next.delay) {
                beginDelay(next);
            } else {
                Flashback.EXPORT_JOB = next.job;
                if (next.queueJob) {
                    ExportJobQueue.drainingQueue = true;
                }
            }
            return;
        }
    }

    private static void resetQueueSessionIfIdle() {
        if (Flashback.EXPORT_JOB != null || delayingExport != null || !pendingExports.isEmpty()) {
            return;
        }
        if (ExportJobQueue.queuedJobs.isEmpty() || !ExportJobQueue.drainingQueue) {
            queueSessionActive = false;
            queueShaderDelayHandled = false;
        }
    }

    /** Suppresses only intermediate result popups while a shader queue continues. */
    public static boolean shouldSuppressExportDoneWindow() {
        resetQueueSessionIfIdle();
        return queueSessionActive && ExportJobQueue.drainingQueue
                && (!ExportJobQueue.queuedJobs.isEmpty() || delayingExport != null || !pendingExports.isEmpty());
    }

    /**
     * Called after ExportJob.run() and its cleanup have finished. Keep shaders
     * enabled between jobs in an active queue, but turn them off after the last
     * job or after a single shader-enabled export.
     */
    public static void onExportFinished(ExportJob job) {
        boolean shaderExport = shaderRenderSessionActive || (job != null && shouldDelay(job.getSettings()));
        boolean anotherExportPending = delayingExport != null
                || !pendingExports.isEmpty()
                || (ExportJobQueue.drainingQueue && !ExportJobQueue.queuedJobs.isEmpty());
        if (!shaderExport || anotherExportPending) {
            return;
        }

        shaderRenderSessionActive = false;
        queueSessionActive = false;
        queueShaderDelayHandled = false;
        disableShaders();
    }

    private static void beginDelay(PendingExport pending) {
        delayingExport = pending;
        shaderRenderSessionActive = true;
        enableShaders();
        // Iris and OptiFine reload synchronously. Start the visible grace period
        // after that call so a slow shader compile cannot consume the whole wait.
        delayStartedNanos = System.nanoTime();
    }

    /** Drawn immediately before Flashback's final ImGui.render() call. */
    public static void renderStatus() {
        if (delayingExport == null || Flashback.EXPORT_JOB != null) {
            return;
        }

        float centerX = ImGui.getMainViewport().getCenterX();
        float centerY = ImGui.getMainViewport().getCenterY();
        ImGui.setNextWindowPos(centerX, centerY, ImGuiCond.Always, 0.5f, 0.5f);
        int flags = ImGuiWindowFlags.NoTitleBar
                | ImGuiWindowFlags.NoResize
                | ImGuiWindowFlags.AlwaysAutoResize
                | ImGuiWindowFlags.NoSavedSettings
                | ImGuiWindowFlags.NoFocusOnAppearing
                | ImGuiWindowFlags.NoDocking;
        if (ImGui.begin("##flashback_cinematic_shader_loading", flags)) {
            // Keep this literal: it is the exact status requested by the user,
            // independently of the client's selected language.
            ImGui.textUnformatted(SHADER_LOAD_STATUS);
        }
        ImGui.end();
    }

    /**
     * Uses optional shader-mod APIs reflectively so this addon still starts when
     * neither mod is installed. Iris' public API is preferred. OptiFine has
     * version-specific internals; supported versions are handled when present.
     */
    private static void enableShaders() {
        try {
            FabricLoader loader = FabricLoader.getInstance();
            if (loader.isModLoaded("iris")) {
                enableIris();
            } else if (loader.isModLoaded("optifine")) {
                enableOptiFine();
            }
        } catch (Exception | LinkageError throwable) {
            // A shader mod must not make an otherwise valid export unstartable.
            // The ten-second gate still applies, and the error is visible in the
            // client log for diagnosis.
            FlashbackCinematic.LOGGER.error("Unable to enable shader rendering automatically", throwable);
        }
    }

    private static void disableShaders() {
        try {
            FabricLoader loader = FabricLoader.getInstance();
            if (loader.isModLoaded("iris")) {
                disableIris();
            } else if (loader.isModLoaded("optifine")) {
                disableOptiFine();
            }
        } catch (Exception | LinkageError throwable) {
            FlashbackCinematic.LOGGER.error("Unable to disable shader rendering automatically", throwable);
        }
    }

    private static void enableIris() throws Exception {
        Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        Object api = apiClass.getMethod("getInstance").invoke(null);
        Object config = apiClass.getMethod("getConfig").invoke(api);
        Class<?> configApi = Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig");
        Method apply = configApi.getMethod("setShadersEnabledAndApply", boolean.class);
        apply.invoke(config, true);
    }

    private static void disableIris() throws Exception {
        Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        Object api = apiClass.getMethod("getInstance").invoke(null);
        Object config = apiClass.getMethod("getConfig").invoke(api);
        Class<?> configApi = Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig");
        Method apply = configApi.getMethod("setShadersEnabledAndApply", boolean.class);
        apply.invoke(config, false);
    }

    private static void enableOptiFine() throws Exception {
        // OptiFine does not have one stable public API across releases. Newer
        // builds commonly expose Shaders.setShaderPack(String), while some
        // expose Config.setShadersEnabled(boolean) instead.
        try {
            Class<?> shaders = Class.forName("net.optifine.shaders.Shaders");
            Method getName = shaders.getMethod("getShaderPackName");
            String packName = (String) getName.invoke(null);
            if (!isUsableShaderPack(packName)) {
                packName = firstAvailableShaderPack(shaders);
            }
            if (packName != null) {
                Method setPack = shaders.getMethod("setShaderPack", String.class);
                setPack.invoke(null, packName);
                return;
            }
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            // Try the other OptiFine API below.
        }

        Class<?> config = Class.forName("net.optifine.Config");
        Method setEnabled = config.getMethod("setShadersEnabled", boolean.class);
        setEnabled.invoke(null, true);
    }

    private static void disableOptiFine() throws Exception {
        try {
            Class<?> shaders = Class.forName("net.optifine.shaders.Shaders");
            Method setPack = shaders.getMethod("setShaderPack", String.class);
            // OptiFine's getShaderPack(String) recognizes the uppercase OFF
            // sentinel case-sensitively after trimming the supplied name.
            setPack.invoke(null, "OFF");
            return;
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            // Fall back to the configuration API used by some OptiFine builds.
        }

        Class<?> config = Class.forName("net.optifine.Config");
        Method setEnabled = config.getMethod("setShadersEnabled", boolean.class);
        setEnabled.invoke(null, false);
    }

    private static boolean isUsableShaderPack(String packName) {
        if (packName == null || packName.isBlank()) {
            return false;
        }
        return !packName.equalsIgnoreCase("off")
                && !packName.equalsIgnoreCase("(off)")
                && !packName.equalsIgnoreCase("debug");
    }

    private static String firstAvailableShaderPack(Class<?> shaders) throws Exception {
        Method listMethod = shaders.getMethod("listOfShaders");
        Object listed = listMethod.invoke(null);
        if (listed instanceof Iterable<?> packs) {
            for (Object pack : packs) {
                if (pack instanceof String name && isUsableShaderPack(name)
                        && !name.equalsIgnoreCase("(internal)")) {
                    return name;
                }
            }
        }
        return null;
    }
}
