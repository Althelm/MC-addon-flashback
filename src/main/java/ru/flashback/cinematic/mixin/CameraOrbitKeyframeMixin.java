package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.impl.CameraOrbitKeyframe;
import com.moulberry.flashback.spline.CatmullRom;
import com.moulberry.flashback.spline.Hermite;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.flashback.cinematic.CinematicOrbitRoll;
import ru.flashback.cinematic.CinematicOrbitRollAccess;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Adds native-timeline roll storage to Flashback's camera-orbit keyframe. */
@Mixin(value = CameraOrbitKeyframe.class, remap = false)
public abstract class CameraOrbitKeyframeMixin implements CinematicOrbitRollAccess {
    @Unique
    public float flashbackCinematicRoll;

    @Override
    public float flashbackCinematic$getRoll() {
        return this.flashbackCinematicRoll;
    }

    @Override
    public void flashbackCinematic$setRoll(float degrees) {
        this.flashbackCinematicRoll = degrees;
    }

    @Inject(method = "copy", at = @At("RETURN"))
    private void flashbackCinematic$copyRoll(CallbackInfoReturnable<Keyframe> cir) {
        CinematicOrbitRoll.set(cir.getReturnValue(), this.flashbackCinematicRoll);
    }

    @Inject(method = "createChange", at = @At("RETURN"))
    private void flashbackCinematic$createChangeWithRoll(CallbackInfoReturnable<KeyframeChange> cir) {
        CinematicOrbitRoll.set(cir.getReturnValue(), this.flashbackCinematicRoll);
    }

    @Inject(method = "createSmoothInterpolatedChange", at = @At("RETURN"))
    private void flashbackCinematic$smoothRoll(Keyframe p1, Keyframe p2, Keyframe p3,
                                                float t0, float t1, float t2, float t3, float amount,
                                                CallbackInfoReturnable<KeyframeChange> cir) {
        float roll = CatmullRom.degrees(
                this.flashbackCinematicRoll,
                CinematicOrbitRoll.get(p1), CinematicOrbitRoll.get(p2), CinematicOrbitRoll.get(p3),
                t1 - t0, t2 - t0, t3 - t0, amount);
        CinematicOrbitRoll.set(cir.getReturnValue(), roll);
    }

    @Inject(method = "createHermiteInterpolatedChange", at = @At("RETURN"))
    private void flashbackCinematic$hermiteRoll(Map<Float, Keyframe> keyframes, float amount,
                                                 CallbackInfoReturnable<KeyframeChange> cir) {
        Map<Float, Double> rolls = new LinkedHashMap<>();
        for (Map.Entry<Float, Keyframe> entry : keyframes.entrySet()) {
            rolls.put(entry.getKey(), (double) CinematicOrbitRoll.get(entry.getValue()));
        }
        CinematicOrbitRoll.set(cir.getReturnValue(), (float) Hermite.degrees(rolls, amount));
    }

    @Inject(method = "renderEditKeyframe", at = @At("RETURN"))
    private void flashbackCinematic$renderRoll(Consumer<Consumer<Keyframe>> update, CallbackInfo ci) {
        float[] input = {this.flashbackCinematicRoll};
        if (ImGuiHelper.inputFloat(I18n.get("flashback.roll"), input)) {
            update.accept(keyframe -> CinematicOrbitRoll.set(keyframe, input[0]));
        }
    }
}
