package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.visuals.CameraRotation;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.flashback.cinematic.ManualRollAccess;

/** Applies the addon's roll after Flashback's keyframed roll and camera shake. */
@Mixin(value = CameraRotation.class, remap = false)
public abstract class CameraRotationMixin {
    @Inject(method = "modifyViewQuaternion", at = @At("RETURN"), cancellable = true, remap = false)
    private static void flashbackCinematic$applyManualRoll(Quaternionf original,
                                                            CallbackInfoReturnable<Quaternionf> cir) {
        EditorState state = EditorStateManager.getCurrent();
        if (state == null || ReplayUI.isMovingCamera()
                || !(state.replayVisuals instanceof ManualRollAccess roll)) {
            return;
        }

        float offset = roll.flashbackCinematic$getRollOffset();
        if (!Float.isFinite(offset) || Math.abs(offset) < 0.0001f || cir.getReturnValue() == null) {
            return;
        }

        Quaternionf result = new Quaternionf(cir.getReturnValue());
        result.rotateZ((float) Math.toRadians(offset));
        cir.setReturnValue(result);
    }
}
