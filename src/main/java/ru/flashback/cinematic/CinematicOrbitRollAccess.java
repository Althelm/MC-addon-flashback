package ru.flashback.cinematic;

/**
 * Implemented on Flashback's native camera-orbit keyframe and orbit change by
 * the addon mixins. Roll remains part of the native keyframe/change pipeline.
 */
public interface CinematicOrbitRollAccess {
    float flashbackCinematic$getRoll();

    void flashbackCinematic$setRoll(float degrees);
}
