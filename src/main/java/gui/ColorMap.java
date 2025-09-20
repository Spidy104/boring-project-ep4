package gui;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Small colormap helper (viridis-like) implemented as linear interpolation
 * between a handful of control colors. Input: t in [0,1]. Output: ARGB int.
 */
public final class ColorMap {

    private static final Logger LOGGER = Logger.getLogger(ColorMap.class.getName());
    // viridis-ish control points (R,G,B) 0..255
    private static final int[][] STOPS = new int[][] {
            {68, 1, 84},
            {71, 44, 122},
            {59, 81, 139},
            {44, 113, 142},
            {33, 144, 141},
            {39, 173, 129},
            {92, 200, 99},
            {170, 220, 50},
            {253, 231, 37}
    };

    private ColorMap() {}

    /** Map t in [0,1] to ARGB int (opaque). */
    public static int mapToARGB(double t) {
        try {
            t = Double.isFinite(t) ? t : 0.0;
            t = Math.max(0.0, Math.min(1.0, t));
            double scaled = t * (STOPS.length - 1);
            int i0 = (int) Math.floor(scaled);
            int i1 = Math.min(STOPS.length - 1, i0 + 1);
            double frac = scaled - i0;
            var c0 = STOPS[i0];
            var c1 = STOPS[i1];
            int r = (int) Math.round(c0[0] + frac * (c1[0] - c0[0]));
            int g = (int) Math.round(c0[1] + frac * (c1[1] - c0[1]));
            int b = (int) Math.round(c0[2] + frac * (c1[2] - c0[2]));
            return (0xFF << 24) | (r << 16) | (g << 8) | b;
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Exception in mapToARGB", ex);
            return 0xFF000000; // fallback to black
        }
    }
}