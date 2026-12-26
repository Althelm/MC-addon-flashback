package ru.flashback.cinematic.mixin;

import com.moulberry.flashback.visuals.ReplayVisuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import ru.flashback.cinematic.ShaderRenderAccess;
import ru.flashback.cinematic.VerticalFrameGuideAccess;

/**
 * Adds small, non-transient fields to Flashback's editor-state visuals object.
 * Flashback's Gson serializer includes ordinary instance fields, so these settings
 * are saved with the replay's editor state instead of becoming global settings.
 */
@Mixin(value = ReplayVisuals.class, remap = false)
public abstract class ReplayVisualsMixin implements VerticalFrameGuideAccess, ShaderRenderAccess {
    // Keep these as normal, publicly visible fields: Gson must see the same
    // stable fields when Flashback saves and copies EditorState.
    @Unique
    public boolean flashbackCinematicVerticalGuideEnabled;

    @Unique
    public int flashbackCinematicVerticalGuideMode;

    @Unique
    public boolean flashbackCinematicShaderRenderingEnabled;

    @Override
    public boolean flashbackCinematic$getVerticalGuideEnabled() {
        return this.flashbackCinematicVerticalGuideEnabled;
    }

    @Override
    public void flashbackCinematic$setVerticalGuideEnabled(boolean enabled) {
        this.flashbackCinematicVerticalGuideEnabled = enabled;
    }

    @Override
    public int flashbackCinematic$getVerticalGuideMode() {
        return this.flashbackCinematicVerticalGuideMode;
    }

    @Override
    public void flashbackCinematic$setVerticalGuideMode(int mode) {
        this.flashbackCinematicVerticalGuideMode = mode >= MODE_THIRDS && mode <= MODE_BOTH
                ? mode : MODE_THIRDS;
    }

    @Override
    public boolean flashbackCinematic$isShaderRenderingEnabled() {
        return this.flashbackCinematicShaderRenderingEnabled;
    }

    @Override
    public void flashbackCinematic$setShaderRenderingEnabled(boolean enabled) {
        this.flashbackCinematicShaderRenderingEnabled = enabled;
    }
}
