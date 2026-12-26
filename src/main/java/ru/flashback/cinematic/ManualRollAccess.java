package ru.flashback.cinematic;

/**
 * Implemented on Flashback's {@code ReplayVisuals} by {@code ReplayVisualsMixin}.
 * The offset is deliberately separate from Flashback's own roll override: camera
 * keyframes can change that override while playback or export is running.
 */
public interface ManualRollAccess {
    float flashbackCinematic$getRollOffset();

    void flashbackCinematic$setRollOffset(float degrees);
}
