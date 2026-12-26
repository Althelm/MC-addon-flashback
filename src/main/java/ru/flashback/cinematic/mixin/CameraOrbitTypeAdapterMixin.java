package ru.flashback.cinematic.mixin;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.moulberry.flashback.keyframe.impl.CameraOrbitKeyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.flashback.cinematic.CinematicOrbitRoll;

import java.lang.reflect.Type;

/** Adds roll to the same JSON used by Flashback autosave, history and export. */
@Mixin(value = CameraOrbitKeyframe.TypeAdapter.class, remap = false)
public abstract class CameraOrbitTypeAdapterMixin {
    @Inject(method = "serialize", at = @At("RETURN"))
    private void flashbackCinematic$serializeRoll(CameraOrbitKeyframe src, Type typeOfSrc,
                                                   JsonSerializationContext context,
                                                   CallbackInfoReturnable<JsonElement> cir) {
        if (cir.getReturnValue() instanceof JsonObject object) {
            object.addProperty("roll", CinematicOrbitRoll.get(src));
        }
    }

    @Inject(method = "deserialize", at = @At("RETURN"))
    private void flashbackCinematic$deserializeRoll(JsonElement json, Type typeOfT,
                                                     JsonDeserializationContext context,
                                                     CallbackInfoReturnable<CameraOrbitKeyframe> cir) {
        if (json instanceof JsonObject object && object.has("roll")) {
            CinematicOrbitRoll.set(cir.getReturnValue(), object.get("roll").getAsFloat());
        }
    }
}
