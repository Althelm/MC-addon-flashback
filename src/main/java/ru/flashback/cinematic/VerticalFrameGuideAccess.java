package ru.flashback.cinematic;

/** Persisted editor-state settings for the centered 9:16 social-video guide. */
public interface VerticalFrameGuideAccess {
    int MODE_THIRDS = 0;
    int MODE_CENTER = 1;
    int MODE_BOTH = 2;

    boolean flashbackCinematic$getVerticalGuideEnabled();

    void flashbackCinematic$setVerticalGuideEnabled(boolean enabled);

    int flashbackCinematic$getVerticalGuideMode();

    void flashbackCinematic$setVerticalGuideMode(int mode);
}
