package ru.flashback.cinematic;

import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.change.KeyframeChange;

/** Typed access to the roll field added to Flashback's native orbit objects. */
public final class CinematicOrbitRoll {
    private CinematicOrbitRoll() {
    }

    public static float get(Keyframe keyframe) {
        return access(keyframe).flashbackCinematic$getRoll();
    }

    public static void set(Keyframe keyframe, float degrees) {
        access(keyframe).flashbackCinematic$setRoll(degrees);
    }

    public static float get(KeyframeChange change) {
        return access(change).flashbackCinematic$getRoll();
    }

    public static void set(KeyframeChange change, float degrees) {
        access(change).flashbackCinematic$setRoll(degrees);
    }

    private static CinematicOrbitRollAccess access(Object target) {
        if (target instanceof CinematicOrbitRollAccess rollAccess) {
            return rollAccess;
        }
        throw new IllegalStateException("Flashback orbit roll mixin is not applied to "
                + (target == null ? "null" : target.getClass().getName()));
    }
}
