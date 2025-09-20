import dsp.FloatBiquad;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Basic behavioral tests for your current FloatBiquad (double-precision implementation).
 * These do not require a separate reference implementation.
 */
public class FloatBiquadTest {

    @Test
    public void zeroInputProducesZeroOutput() {
        FloatBiquad bq = new FloatBiquad(1.0, 0.0, 0.0, 0.0, 0.0); // identity
        int N = 256;
        double[] buf = new double[N];
        bq.processInPlace(buf, N);
        for (int i = 0; i < N; i++) assertEquals(0.0, buf[i], 1e-12);
    }

    @Test
    public void resetClearsState() {
        // make a filter that has feedback (so it holds state)
        FloatBiquad bq = new FloatBiquad(0.5, 0.5, 0.0, -0.3, 0.12);

        // Step A: feed a single-sample impulse so the filter must keep state afterwards
        double[] one = new double[1];
        one[0] = 1.0;
        bq.processInPlace(one, 1);

        // Now process a buffer of zeros and expect non-zero output because state should exist
        int N = 64;
        double[] z2 = new double[N];
        bq.processInPlace(z2, z2.length);

        boolean anyNonZero = false;
        for (double v : z2) {
            if (Math.abs(v) > 1e-12) { anyNonZero = true; break; }
        }
        assertTrue(anyNonZero, "Expected non-zero output because state was present");

        // Now reset and process zeros again -> expect all zeros
        bq.reset();
        double[] z3 = new double[N];
        bq.processInPlace(z3, z3.length);
        for (double v : z3) assertEquals(0.0, v, 1e-12);
    }
    @Test
    public void blockProcessingEqualsStreamingProcessing() {
        // random-ish filter
        FloatBiquad bqBlock = new FloatBiquad(0.2, 0.1, 0.05, -0.3, 0.12);
        FloatBiquad bqStream = new FloatBiquad(0.2, 0.1, 0.05, -0.3, 0.12);

        int N = 1024;
        double[] data = new double[N];
        for (int i = 0; i < N; i++) data[i] = Math.sin(0.01 * i) + 0.3 * Math.cos(0.03 * i);

        double[] blockOut = data.clone();
        bqBlock.processInPlace(blockOut, N);

        double[] streamIn = data.clone();
        double[] streamOut = new double[N];
        // process streaming in small chunks
        int chunk = 31;
        int pos = 0;
        while (pos < N) {
            int len = Math.min(chunk, N - pos);
            double[] tmp = new double[len];
            System.arraycopy(streamIn, pos, tmp, 0, len);
            bqStream.processInPlace(tmp, len);
            System.arraycopy(tmp, 0, streamOut, pos, len);
            pos += len;
        }

        for (int i = 0; i < N; i++) {
            assertEquals(blockOut[i], streamOut[i], 1e-9, "mismatch at " + i);
        }
    }
}