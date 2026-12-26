package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.Interpolation;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.change.KeyframeChangeCameraPositionOrbit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.flashback.cinematic.CinematicOrbitRoll;
import ru.flashback.cinematic.CinematicOrbitRollAccess;

/** Carries orbit roll through Flashback's native camera-position handler. */
@Mixin(value = KeyframeChangeCameraPositionOrbit.class, remap = false)
public abstract class CameraOrbitChangeMixin implements CinematicOrbitRollAccess {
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

    @ModifyArg(
            method = "apply",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/moulberry/flashback/keyframe/handler/KeyframeHandler;applyCameraPosition(Lorg/joml/Vector3d;DDD)V"
            ),
            index = 3
    )
    private double flashbackCinematic$applyRoll(double original) {
        return this.flashbackCinematicRoll;
    }

    @Inject(method = "interpolate", at = @At("RETURN"))
    private void flashbackCinematic$interpolateRoll(KeyframeChange to, double amount,
                                                     CallbackInfoReturnable<KeyframeChange> cir) {
        float roll = (float) Interpolation.linearAngle(
                this.flashbackCinematicRoll, CinematicOrbitRoll.get(to), amount);
        CinematicOrbitRoll.set(cir.getReturnValue(), roll);
    }
}
