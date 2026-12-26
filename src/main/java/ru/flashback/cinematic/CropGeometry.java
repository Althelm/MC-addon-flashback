package ru.flashback.cinematic;

/** Pure viewport geometry shared by the replay guide and its unit tests. */
final class CropGeometry {
    private CropGeometry() {
    }

    /**
     * Fits a 9:16 rectangle inside the supplied viewport without changing the
     * viewport itself. The returned values are left, top, right and bottom.
     */
    static float[] centered9x16Crop(float x, float y, float width, float height) {
        if (!Float.isFinite(x) || !Float.isFinite(y)
                || width <= 0.0f || height <= 0.0f
                || !Float.isFinite(width) || !Float.isFinite(height)) {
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
