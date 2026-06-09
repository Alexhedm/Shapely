package org.shapely.utils;

public class PixelBufferCanvas {

    private final int width;
    public int[] pixels;    // ARGB pixel data (1D array)

    public PixelBufferCanvas(int w, int h) {
        width = w;
        pixels = new int[w * h];

        // Default white background
        java.util.Arrays.fill(pixels, 0xFFFFFFFF);
    }

    public int get(int x, int y) {
        return pixels[y * width + x];
    }

}
