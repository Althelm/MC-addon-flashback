package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.editor.ui.windows.ExportDoneWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.flashback.cinematic.ShaderRenderTools;

/** Discards intermediate queue results before they can open a modal window. */
@Mixin(value = ExportDoneWindow.class, remap = false)
public abstract class ExportDoneWindowMixin {
    @Shadow
    private static void clear() {
        throw new AssertionError();
    }

    @Inject(method = "addFinishedExportEntry", at = @At("RETURN"), remap = false)
    private static void flashbackCinematic$discardIntermediateResult(CallbackInfo ci) {
        if (ShaderRenderTools.shouldSuppressExportDoneWindow()) {
            // clear() also closes the thumbnail owned by the finished entry.
            clear();
        }
    }
}
