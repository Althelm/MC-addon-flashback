package ru.flashback.cinematic;

import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.impl.CameraKeyframe;
import com.moulberry.flashback.keyframe.impl.CameraOrbitKeyframe;
import com.moulberry.flashback.keyframe.impl.TrackEntityKeyframe;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorSceneHistoryAction;
import com.moulberry.flashback.state.EditorSceneHistoryEntry;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.KeyframeTrack;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Writes ordinary Flashback keyframes, including undo/redo history. */
public final class CinematicKeyframes {
    private CinematicKeyframes() {
    }

    /**
     * Inserts a pair of keyframes on the current scene. The returned value is the
     * end tick, or -1 when the playhead is at the end of the recording.
     */
    public static int insertPair(EditorState state, ReplayServer server, KeyframeType<?> type,
                                 Keyframe first, Keyframe second, int requestedDurationTicks) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");

        int start = server.getReplayTick();
        int total = server.getTotalReplayTicks();
        if (start < 0 || total <= start || requestedDurationTicks <= 0) {
            return -1;
        }

        long requestedEnd = (long) start + requestedDurationTicks;
        int end = (int) Math.min((long) total, requestedEnd);
        if (end <= start) {
            return -1;
        }

        long stamp = state.acquireWrite();
        try {
            EditorScene scene = state.getCurrentScene(stamp);
            int trackIndex = findTrack(scene, type, true);
            if (trackIndex < 0) {
                // Match Flashback's VisualsWindow behavior: prefer an enabled
                // track, but reuse an existing disabled track rather than
                // creating a duplicate keyframe type.
                trackIndex = findTrack(scene, type, false);
            }

            String description = I18n.get("flashback_cinematic.keyframes_added", start, end);
            if (trackIndex < 0) {
                // Create the track and both keyframes as one undoable operation.
                int newTrackIndex = scene.keyframeTracks.size();
                scene.push(new EditorSceneHistoryEntry(
                        List.<EditorSceneHistoryAction>of(
                                new EditorSceneHistoryAction.RemoveTrack(type, newTrackIndex)),
                        List.<EditorSceneHistoryAction>of(
                                new EditorSceneHistoryAction.AddTrack(type, newTrackIndex),
                                new EditorSceneHistoryAction.SetKeyframe(type, newTrackIndex, start, first),
                                new EditorSceneHistoryAction.SetKeyframe(type, newTrackIndex, end, second)),
                        description
                ));
            } else {
                KeyframeTrack track = scene.keyframeTracks.get(trackIndex);

                List<EditorSceneHistoryAction> undo = new ArrayList<>();
                List<EditorSceneHistoryAction> redo = new ArrayList<>();
                addUndoAction(undo, type, trackIndex, start, track.keyframesByTick.get(start));
                redo.add(new EditorSceneHistoryAction.SetKeyframe(type, trackIndex, start, first));
                addUndoAction(undo, type, trackIndex, end, track.keyframesByTick.get(end));
                redo.add(new EditorSceneHistoryAction.SetKeyframe(type, trackIndex, end, second));
                scene.push(new EditorSceneHistoryEntry(undo, redo, description));
            }

            state.markDirty();
            return end;
        } finally {
            state.release(stamp);
        }
    }

    /**
     * Updates the native roll of the camera-related keyframe at the playhead.
     * Returns true when a keyframe was changed; false means there is no exact
     * keyframe to edit, leaving Flashback's native temporary roll in control.
     */
    public static boolean setRollAtPlayhead(EditorState state, ReplayServer server, float roll) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(server, "server");

        int tick = server.getReplayTick();
        long stamp = state.acquireWrite();
        try {
            EditorScene scene = state.getCurrentScene(stamp);
            for (int trackIndex = 0; trackIndex < scene.keyframeTracks.size(); trackIndex++) {
                KeyframeTrack track = scene.keyframeTracks.get(trackIndex);
                if (!track.enabled) {
                    continue;
                }
                Keyframe old = track.keyframesByTick.get(tick);
                Float oldRoll = cameraRoll(old);
                if (oldRoll == null || Float.compare(oldRoll, roll) == 0) {
                    continue;
                }

                Keyframe changed = old.copy();
                setCameraRoll(changed, roll);
                KeyframeType<?> type = track.keyframeType;
                scene.push(new EditorSceneHistoryEntry(
                        List.of(new EditorSceneHistoryAction.SetKeyframe(type, trackIndex, tick, old.copy())),
                        List.of(new EditorSceneHistoryAction.SetKeyframe(type, trackIndex, tick, changed)),
                        I18n.get("flashback_cinematic.roll_keyframe_changed")
                ));
                state.markDirty();
                return true;
            }
            return false;
        } finally {
            state.release(stamp);
        }
    }

    private static Float cameraRoll(Keyframe keyframe) {
        if (keyframe instanceof CameraKeyframe camera) {
            return camera.roll;
        }
        if (keyframe instanceof CameraOrbitKeyframe) {
            return CinematicOrbitRoll.get(keyframe);
        }
        if (keyframe instanceof TrackEntityKeyframe entity) {
            return entity.roll;
        }
        return null;
    }

    private static void setCameraRoll(Keyframe keyframe, float roll) {
        if (keyframe instanceof CameraKeyframe camera) {
            camera.roll = roll;
        } else if (keyframe instanceof CameraOrbitKeyframe) {
            CinematicOrbitRoll.set(keyframe, roll);
        } else if (keyframe instanceof TrackEntityKeyframe entity) {
            entity.roll = roll;
        }
    }

    private static int findTrack(EditorScene scene, KeyframeType<?> type, boolean enabledOnly) {
        for (int i = 0; i < scene.keyframeTracks.size(); i++) {
            KeyframeTrack track = scene.keyframeTracks.get(i);
            if ((!enabledOnly || track.enabled) && track.keyframeType == type) {
                return i;
            }
        }
        return -1;
    }

    private static void addUndoAction(List<EditorSceneHistoryAction> actions, KeyframeType<?> type,
                                      int trackIndex, int tick, Keyframe oldKeyframe) {
        if (oldKeyframe == null) {
            actions.add(new EditorSceneHistoryAction.RemoveKeyframe(type, trackIndex, tick));
        } else {
            actions.add(new EditorSceneHistoryAction.SetKeyframe(type, trackIndex, tick, oldKeyframe.copy()));
        }
    }
}
