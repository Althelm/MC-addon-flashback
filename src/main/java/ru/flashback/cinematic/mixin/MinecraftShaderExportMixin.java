package ru.flashback.cinematic.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.flashback.cinematic.ShaderRenderTools;

/** Keeps Start All from bypassing the shader-loading gate. */
@Mixin(value = Minecraft.class, remap = false)
public abstract class MinecraftShaderExportMixin {
    @Inject(method = "runTick", at = @At("HEAD"), remap = false)
    private void flashbackCinematic$interceptQueuedExport(CallbackInfo ci) {
        ShaderRenderTools.interceptQueuedExport();
    }
}
