package ru.flashback.cinematic.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonSerializationContext;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.impl.TrackEntityKeyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Type;

/**
 * Flashback 0.50.0 can deserialize TrackEntity keyframes but its base Keyframe
 * serializer does not dispatch them. Entity-orbit keyframes therefore need this
 * small compatibility hook before editor-state autosave or export copying.
 */
@Mixin(value = Keyframe.TypeAdapter.class, remap = false)
public abstract class KeyframeTypeAdapterMixin {
    @Inject(method = "serialize", at = @At("HEAD"), cancellable = true, remap = false)
    private void flashbackCinematic$serializeTrackEntity(Keyframe src, Type typeOfSrc,
                                                          JsonSerializationContext context,
                                                          CallbackInfoReturnable<JsonElement> cir) {
        if (src instanceof TrackEntityKeyframe) {
            // Use the concrete adapter registered by FlashbackGson. Passing the
            // concrete class avoids recursively calling this base Keyframe adapter.
            cir.setReturnValue(context.serialize(src, TrackEntityKeyframe.class));
        }
    }
}
