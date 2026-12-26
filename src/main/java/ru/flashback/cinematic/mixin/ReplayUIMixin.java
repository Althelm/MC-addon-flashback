package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.editor.ui.ReplayUI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.flashback.cinematic.VerticalFrameGuide;

/** Adds the social-video guide to Flashback's replay overlay. */
@Mixin(value = ReplayUI.class, remap = false)
public abstract class ReplayUIMixin {
    @Inject(
            method = "drawOverlayInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/moulberry/flashback/editor/ui/windows/VisualsWindow;render()V"
            ),
            remap = false
    )
    private static void flashbackCinematic$renderVerticalGuide(CallbackInfo ci) {
        VerticalFrameGuide.render();
    }
}
