package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.exporting.ExportJob;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.flashback.cinematic.ShaderRenderTools;

/** Adds the shader capture option and gates immediate video exports. */
@Mixin(value = com.moulberry.flashback.editor.ui.windows.StartExportWindow.class, remap = false)
public abstract class StartExportWindowMixin {
    /** Places shader rendering with the other capture options, before video codecs. */
    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;separatorWithText(Ljava/lang/String;)V",
                    ordinal = 1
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
