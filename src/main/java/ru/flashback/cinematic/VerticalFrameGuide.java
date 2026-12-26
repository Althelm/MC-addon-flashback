package ru.flashback.cinematic;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import net.minecraft.client.Minecraft;

/** Draws a centered 9:16 crop guide over Flashback's replay viewport. */
public final class VerticalFrameGuide {
    private static final int BORDER_COLOUR = 0xFFFFFFFF;
    private static final int THIRDS_COLOUR = 0xAAFFFFFF;
    private static final int CENTER_COLOUR = 0xAAC25823;

    private VerticalFrameGuide() {
    }

    /** Called from Flashback's replay overlay, after the viewport has been sized. */
    public static void render() {
        // ReplayUIMixin calls this only from the active replay-overlay path.
        // Do not use ReplayUI.isActive() here: that flag changes at the end of
        // the overlay frame, which would suppress the first active frame.
        if (Flashback.isExporting()) {
            return;
        }

        EditorState state = EditorStateManager.getCurrent();
        if (state == null || !(state.replayVisuals instanceof VerticalFrameGuideAccess access)
                || !access.flashbackCinematic$getVerticalGuideEnabled()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() != null || minecraft.gui.overlay() != null) {
            return;
        }

        float[] crop = centered9x16Crop(
                ReplayUI.frameX, ReplayUI.frameY, ReplayUI.frameWidth, ReplayUI.frameHeight);
        if (crop == null) {
            return;
        }

        ImDrawList drawList = ImGui.getBackgroundDrawList();
        if (drawList == null) {
            return;
        }

        float left = crop[0];
        float top = crop[1];
        float right = crop[2];
        float bottom = crop[3];
        float width = right - left;
        float height = bottom - top;

        drawList.addRect(left, top, right, bottom, BORDER_COLOUR, 2.0f);

        int mode = access.flashbackCinematic$getVerticalGuideMode();
        if (mode < VerticalFrameGuideAccess.MODE_THIRDS || mode > VerticalFrameGuideAccess.MODE_BOTH) {
            mode = VerticalFrameGuideAccess.MODE_THIRDS;
        }
        if (mode == VerticalFrameGuideAccess.MODE_THIRDS || mode == VerticalFrameGuideAccess.MODE_BOTH) {
            for (int part = 1; part <= 2; part++) {
                float x = left + width * part / 3.0f;
                float y = top + height * part / 3.0f;
                drawList.addLine(x, top, x, bottom, THIRDS_COLOUR, 2.0f);
                drawList.addLine(left, y, right, y, THIRDS_COLOUR, 2.0f);
            }
        }

        if (mode == VerticalFrameGuideAccess.MODE_CENTER || mode == VerticalFrameGuideAccess.MODE_BOTH) {
            float centerX = (left + right) * 0.5f;
            float centerY = (top + bottom) * 0.5f;
            drawList.addLine(centerX, top, centerX, bottom, CENTER_COLOUR, 2.0f);
            drawList.addLine(left, centerY, right, centerY, CENTER_COLOUR, 2.0f);
        }
    }

    /**
     * Fits a 9:16 rectangle inside the supplied viewport without changing the
     * viewport itself. The returned values are left, top, right and bottom.
     */
    static float[] centered9x16Crop(float x, float y, float width, float height) {
        if (width <= 0.0f || height <= 0.0f || !Float.isFinite(width) || !Float.isFinite(height)) {
            return null;
        }

        float cropWidth = height * 9.0f / 16.0f;
        float cropHeight = height;
        if (cropWidth > width) {
            cropWidth = width;
            cropHeight = width * 16.0f / 9.0f;
        }

        float left = x + (width - cropWidth) * 0.5f;
        float top = y + (height - cropHeight) * 0.5f;
        return new float[]{left, top, left + cropWidth, top + cropHeight};
    }
}
