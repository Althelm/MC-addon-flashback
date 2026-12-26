package ru.flashback.cinematic.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.moulberry.flashback.exporting.ExportJob;
import org.spongepowered.asm.mixin.Mixin;
import ru.flashback.cinematic.ShaderRenderTools;

/** Runs shader cleanup after every export job, including failed or cancelled runs. */
@Mixin(value = ExportJob.class, remap = false)
public abstract class ExportJobShaderMixin {
    @WrapMethod(method = "run", remap = false)
    private void flashbackCinematic$onExportFinished(Operation<Void> original) {
        ExportJob job = (ExportJob) (Object) this;
        try {
            original.call();
        } finally {
            ShaderRenderTools.onExportFinished(job);
        }
    }
}
