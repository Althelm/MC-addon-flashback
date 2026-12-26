package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.exporting.ExportJob;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.flashback.cinematic.ShaderRenderTools;

/**
 * Covers all three Flashback export entry points, including assignments made in
 * asynchronous file-dialog lambdas (hence the wildcard method selector).
 */
@Mixin(targets = {
        "com.moulberry.flashback.editor.ui.windows.StartExportWindow",
        "com.moulberry.flashback.editor.ui.windows.ExportScreenshotWindow",
        "com.moulberry.flashback.editor.ui.windows.ExportQueueWindow"
}, remap = false)
public abstract class ExportJobStartMixin {
    @Redirect(
            method = "*",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/moulberry/flashback/Flashback;EXPORT_JOB:Lcom/moulberry/flashback/exporting/ExportJob;",
                    opcode = Opcodes.PUTFIELD
            ),
            remap = false
    )
    private static void flashbackCinematic$requestShaderExport(ExportJob job) {
        ShaderRenderTools.requestExport(job);
    }
}
