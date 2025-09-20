package dsp;

import java.util.Arrays;
import java.util.Objects;

/**
 * Simple single-precision FIR filter (direct-form FIR).
 *
 * <p>This class is small and performance-minded; methods avoid boxing and
 * excessive allocations. It is thread-unsafe for concurrent process calls
 * unless externally synchronized (state is mutable).</p>
 *
 * @since 1.0
 */
public final class FloatFIR {
    private final float[] taps;
    private final float[] state;
    private final float[] combined;
    private final int maxBlock;

    /**
     * Create a FIR filter with the given taps. The filter keeps an internal
     * state of length {@code taps.length - 1} and supports processing blocks
     * up to {@code maxBlock} samples.
     *
     * @param taps non-empty array of filter coefficients (b[0]..b[M-1])
     * @param maxBlock maximum block size for in-place processing (must be > 0)
     * @throws IllegalArgumentException if taps is empty or maxBlock &lt;= 0
     * @throws NullPointerException if taps is null
     */
    public FloatFIR(float[] taps, int maxBlock) {
        Objects.requireNonNull(taps, "taps must not be null");
        if (taps.length == 0) {
            throw new IllegalArgumentException("taps must not be empty");
        }
        if (maxBlock <= 0) {
            throw new IllegalArgumentException("maxBlock must be positive");
        }
        this.taps = Arrays.copyOf(taps, taps.length);
        this.maxBlock = maxBlock;
        state = new float[taps.length - 1];
        combined = new float[state.length + maxBlock];
    }

    /**
     * Process {@code len} samples in-place in {@code buf}.
     *
     * @param buf buffer containing input; output is written to same buffer
     * @param len number of samples to process (must be &le; maxBlock)
     */
    public void processInPlace(float[] buf, int len) {
        Objects.requireNonNull(buf, "buf must not be null");
        if (len > maxBlock) throw new IllegalArgumentException("len > maxBlock");
        if (len < 0) throw new IllegalArgumentException("len must be >= 0");
        if (len == 0) return;
        final int M = taps.length;

        // copy state and block into combined
        System.arraycopy(state, 0, combined, 0, state.length);
        System.arraycopy(buf, 0, combined, state.length, len);

        for (int n = 0; n < len; n++) {
            float acc = 0.0f;
            int base = state.length + n;
            // naive loop (clear, safe, JIT-friendly)
            for (int k = 0; k < M; k++) {
                acc += taps[k] * combined[base - k];
            }
            buf[n] = acc;
        }

        // update state = last M-1 samples
        System.arraycopy(combined, len, state, 0, state.length);
    }

    /**
     * Convenience: process the whole buffer in-place.
     *
     * @param buf buffer to process (length must be &le; maxBlock)
     */
    public void processInPlace(float[] buf) {
        Objects.requireNonNull(buf, "buf must not be null");
        processInPlace(buf, buf.length);
    }

    /**
     * General processing variant: read from {@code in[inOff..]} and write to
     * {@code out[outOff..]} for {@code len} samples.
     *
     * This performs the same filtering as {@link #processInPlace(float[], int)}
     * but allows separate input and output buffers.
     *
     * @throws NullPointerException if in or out are null
     * @throws IllegalArgumentException for invalid lengths or if len &gt; maxBlock
     * @throws ArrayIndexOutOfBoundsException if ranges are invalid
     */
    public void process(float[] in, int inOff, float[] out, int outOff, int len) {
        Objects.requireNonNull(in, "in must not be null");
        Objects.requireNonNull(out, "out must not be null");
        if (len > maxBlock) throw new IllegalArgumentException("len > maxBlock");
        if (len < 0) throw new IllegalArgumentException("len must be >= 0");
        if (inOff < 0 || outOff < 0) throw new IllegalArgumentException("offsets must be >= 0");
        if (inOff + len > in.length) throw new ArrayIndexOutOfBoundsException("in range out of bounds");
        if (outOff + len > out.length) throw new ArrayIndexOutOfBoundsException("out range out of bounds");
        if (len == 0) return;

        final int M = taps.length;
        // copy state and block into combined
        System.arraycopy(state, 0, combined, 0, state.length);
        System.arraycopy(in, inOff, combined, state.length, len);
        for (int n = 0; n < len; n++) {
            float acc = 0.0f;
            int base = state.length + n;
            for (int k = 0; k < M; k++) {
                acc += taps[k] * combined[base - k];
            }
            out[outOff + n] = acc;
        }
        // update state = last M-1 samples
        System.arraycopy(combined, len, state, 0, state.length);
    }

    public void reset() { Arrays.fill(state, 0.0f); }

    public float[] getTaps() { return Arrays.copyOf(taps, taps.length); }

    /** Return configured maximum block size. */
    public int getMaxBlock() { return maxBlock; }
}
