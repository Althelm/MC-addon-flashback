package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.editor.ui.windows.VisualsWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.flashback.cinematic.CinematicTools;
import ru.flashback.cinematic.ShaderRenderTools;

/** Adds the addon controls inside Flashback's existing Visuals window. */
@Mixin(value = VisualsWindow.class, remap = false)
public abstract class VisualsWindowMixin {
    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;separatorWithText(Ljava/lang/String;)V",
                    ordinal = 3
            ),
            remap = false
    )
    private static void flashbackCinematic$renderTools(CallbackInfo ci) {
        CinematicTools.render();
    }

    /** Adds the shader option to World, before Flashback's Overrides section. */
    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;separatorWithText(Ljava/lang/String;)V",
                    ordinal = 2
            ),
            remap = false
    )
    private static void flashbackCinematic$renderShaderOption(CallbackInfo ci) {
        ShaderRenderTools.renderCheckbox();
    }
}
