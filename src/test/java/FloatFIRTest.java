import dsp.FloatFIR;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for FloatFIR behavior: impulse correctness and block-vs-stream equivalence.
 */
public class FloatFIRTest {

    @Test
    public void impulseResponseIsTaps() {
        // taps: simple finite impulse response
        float[] taps = new float[] { 0.2f, 0.3f, 0.5f }; // sum = 1.0
        FloatFIR fir = new FloatFIR(taps, 256);

        int N = 10;
        float[] x = new float[N];
        x[0] = 1.0f; // impulse
        fir.processInPlace(x, N);

        // first M outputs should equal taps; rest zeros
        assertEquals(taps[0], x[0], 1e-7f);
        assertEquals(taps[1], x[1], 1e-7f);
        assertEquals(taps[2], x[2], 1e-7f);
        for (int i = 3; i < N; i++) assertEquals(0f, x[i], 1e-7f);
    }

    @Test
    public void blockProcessingMatchesSampleBySample() {
        float[] taps = new float[] {0.25f, 0.25f, 0.25f, 0.25f};
        FloatFIR firBlock = new FloatFIR(taps, 1024);
        FloatFIR firSample = new FloatFIR(taps, 1024);

        int N = 512;
        float[] x = new float[N];
        for (int i = 0; i < N; i++) x[i] = (i % 7) - 3f; // pseudo-random-ish input

        // process the whole block
        float[] xb = x.clone();
        firBlock.processInPlace(xb, N);

        // process sample-by-sample (simulate streaming)
        float[] xs = x.clone();
        float[] single = new float[1];
        for (int i = 0; i < N; i++) {
            single[0] = xs[i];
            firSample.processInPlace(single, 1);
            xs[i] = single[0];
        }

        for (int i = 0; i < N; i++) assertEquals(xb[i], xs[i], 1e-5f, "mismatch at " + i);
    }

    @Test
    @DisplayName("Throws on empty taps array")
    public void throwsOnEmptyTaps() {
        assertThrows(IllegalArgumentException.class, () -> new FloatFIR(new float[0], 16));
    }

    @Test
    @DisplayName("Single tap passes input unchanged")
    public void singleTapPassesInput() {
        float[] taps = {1.0f};
        FloatFIR fir = new FloatFIR(taps, 8);
        float[] x = {0.5f, -1.0f, 2.0f};
        float[] expected = x.clone();
        fir.processInPlace(x, x.length);
        assertArrayEquals(expected, x, 1e-7f);
    }

    @Test
    @DisplayName("All-zero input produces all-zero output")
    public void allZeroInput() {
        float[] taps = {0.2f, 0.3f, 0.5f};
        FloatFIR fir = new FloatFIR(taps, 10); // maxBlock >= x.length
        float[] x = new float[10];
        fir.processInPlace(x, x.length);
        for (float v : x) assertEquals(0f, v, 1e-7f);
    }

    @Test
    @DisplayName("Short input (length < taps.length)")
    public void shortInput() {
        float[] taps = {0.2f, 0.3f, 0.5f};
        FloatFIR fir = new FloatFIR(taps, 8);
        float[] x = {1.0f};
        fir.processInPlace(x, x.length);
        assertEquals(taps[0], x[0], 1e-7f);
    }

    @Test
    @DisplayName("Reset clears state")
    public void resetClearsState() {
        float[] taps = {0.2f, 0.3f, 0.5f};
        FloatFIR fir = new FloatFIR(taps, 8);
        float[] x = {1.0f, 0.0f, 0.0f};
        fir.processInPlace(x, x.length);
        fir.reset();
        float[] y = {0.0f, 0.0f, 0.0f};
        fir.processInPlace(y, y.length);
        for (float v : y) assertEquals(0f, v, 1e-7f);
    }

    @Test
    @DisplayName("getTaps returns a defensive copy")
    public void getTapsDefensiveCopy() {
        float[] taps = {0.1f, 0.2f, 0.3f};
        FloatFIR fir = new FloatFIR(taps, 8);
        float[] got = fir.getTaps();
        assertArrayEquals(taps, got, 1e-7f);
        got[0] = 99f;
        assertEquals(0.1f, fir.getTaps()[0], 1e-7f);
    }

    @Test
    @DisplayName("getMaxBlock returns correct value")
    public void getMaxBlockCorrect() {
        float[] taps = {0.1f, 0.2f};
        FloatFIR fir = new FloatFIR(taps, 42);
        assertEquals(42, fir.getMaxBlock());
    }
}