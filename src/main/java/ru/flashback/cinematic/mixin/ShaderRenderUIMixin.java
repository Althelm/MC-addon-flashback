package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.editor.ui.ReplayUI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.flashback.cinematic.ShaderRenderTools;

/** Draws the shader-loading status after Flashback's other replay windows. */
@Mixin(value = ReplayUI.class, remap = false)
public abstract class ShaderRenderUIMixin {
    @Inject(
            method = "drawOverlayInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Limgui/moulberry90/ImGui;render()V",
                    ordinal = 1
            ),
            remap = false
    )
    private static void flashbackCinematic$renderShaderStatus(CallbackInfo ci) {
        ShaderRenderTools.renderStatus();
    }
}
