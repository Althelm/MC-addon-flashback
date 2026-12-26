package ru.flashback.cinematic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CropGeometryTest {
    @Test
    void fitsAndCentersInsideWideViewport() {
        float[] crop = CropGeometry.centered9x16Crop(10.0f, 20.0f, 1600.0f, 900.0f);

        assertArrayEquals(new float[]{556.875f, 20.0f, 1063.125f, 920.0f}, crop, 0.001f);
    }

    @Test
    void fitsAndCentersInsideTallViewport() {
        float[] crop = CropGeometry.centered9x16Crop(0.0f, 0.0f, 400.0f, 1000.0f);

        assertArrayEquals(new float[]{0.0f, 144.444444f, 400.0f, 855.555556f}, crop, 0.001f);
    }

    @Test
    void preservesAspectRatioAndCenter() {
        float[] crop = CropGeometry.centered9x16Crop(-20.0f, 30.0f, 800.0f, 600.0f);

        float width = crop[2] - crop[0];
        float height = crop[3] - crop[1];
        assertEquals(9.0f / 16.0f, width / height, 0.001f);
        assertArrayEquals(new float[]{
                -20.0f + 800.0f * 0.5f,
                30.0f + 600.0f * 0.5f
        }, new float[]{(crop[0] + crop[2]) * 0.5f, (crop[1] + crop[3]) * 0.5f}, 0.001f);
    }

    @Test
    void rejectsInvalidDimensionsAndCoordinates() {
        assertNull(CropGeometry.centered9x16Crop(0.0f, 0.0f, 0.0f, 100.0f));
        assertNull(CropGeometry.centered9x16Crop(0.0f, 0.0f, 100.0f, -1.0f));
        assertNull(CropGeometry.centered9x16Crop(0.0f, 0.0f, Float.NaN, 100.0f));
        assertNull(CropGeometry.centered9x16Crop(0.0f, 0.0f, 100.0f, Float.POSITIVE_INFINITY));
        assertNull(CropGeometry.centered9x16Crop(Float.NaN, 0.0f, 100.0f, 100.0f));
        assertNull(CropGeometry.centered9x16Crop(0.0f, Float.POSITIVE_INFINITY, 100.0f, 100.0f));
    }
}
