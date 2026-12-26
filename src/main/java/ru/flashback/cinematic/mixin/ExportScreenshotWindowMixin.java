package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.exporting.ExportJob;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.flashback.cinematic.ShaderRenderTools;

/** Adds the shader capture option and gates screenshot exports. */
@Mixin(value = com.moulberry.flashback.editor.ui.windows.ExportScreenshotWindow.class, remap = false)
public abstract class ExportScreenshotWindowMixin {
    /** Adds the same capture setting to screenshot exports. */
    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Limgui/moulberry90/ImGui;checkbox(Ljava/lang/String;Z)Z",
                    ordinal = 2
            ),
            remap = false
    )
    private static void flashbackCinematic$renderShaderOption(CallbackInfo ci) {
        ShaderRenderTools.renderCheckbox();
    }

    @Redirect(
            method = "*",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/moulberry/flashback/Flashback;EXPORT_JOB:Lcom/moulberry/flashback/exporting/ExportJob;",
                    opcode = Opcodes.PUTSTATIC
            ),
            remap = false
    )
    private static void flashbackCinematic$requestShaderExport(ExportJob job) {
        ShaderRenderTools.requestExport(job);
    }
}
