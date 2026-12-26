package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.exporting.ExportJob;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.flashback.cinematic.ShaderRenderTools;

/** Gates immediate video exports, including the file-dialog callback lambda. */
@Mixin(value = com.moulberry.flashback.editor.ui.windows.StartExportWindow.class, remap = false)
public abstract class StartExportWindowMixin {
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
