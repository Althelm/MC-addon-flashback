package ru.flashback.cinematic;

/** Access to the addon's shader-rendering setting stored in ReplayVisuals. */
public interface ShaderRenderAccess {
    boolean flashbackCinematic$isShaderRenderingEnabled();

    void flashbackCinematic$setShaderRenderingEnabled(boolean enabled);
}
