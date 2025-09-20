package dsp;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Single-producer single-consumer lock-free float ring buffer.
 * Capacity is always a power of two (2^capacityPow2).
 */
public final class SpscFloatRing {
    private final float[] buffer;
    private final int mask;
    // Volatile for SPSC safety
    private final AtomicLong writeIndex = new AtomicLong(0L);
    private final AtomicLong readIndex = new AtomicLong(0L);

    /**
     * @param capacityPow2 the ring buffer size will be 2^capacityPow2
     *                     (must be in 1..30)
     * @throws IllegalArgumentException if out of range
     */
    public SpscFloatRing(int capacityPow2) {
        if (capacityPow2 <= 0 || capacityPow2 > 30) {
            throw new IllegalArgumentException("capacityPow2 must be in 1..30");
        }
        int cap = 1 << capacityPow2;
        this.buffer = new float[cap];
        this.mask = cap - 1;
    }
    /** @return the buffer capacity (number of floats) */
    public int capacity() { return buffer.length; }
    /** @return number of slots available for writing */
    public int availableToWrite() {
        long used = writeIndex.get() - readIndex.get();
        return (int)(buffer.length - used);
    }
    /** @return number of floats available to read */
    public int availableToRead() {
        return (int)(writeIndex.get() - readIndex.get());
    }
    /**
     * Write up to len floats from src[off..off+len) into the ring buffer.
     * @return number of floats actually written
     * @throws NullPointerException if src is null
     * @throws IndexOutOfBoundsException if off/len are out of bounds
     */
    public int write(float[] src, int off, int len) {
        Objects.requireNonNull(src, "src must not be null");
        if (off < 0 || len < 0 || off + len > src.length) {
            throw new IndexOutOfBoundsException("src index out of bounds");
        }
        int written = 0;
        while (written < len) {
            int free = availableToWrite();
            if (free == 0) break;
            int idx = (int)(writeIndex.get() & mask);
            int chunk = Math.min(len - written, Math.min(free, buffer.length - idx));
            System.arraycopy(src, off + written, buffer, idx, chunk);
            writeIndex.addAndGet(chunk);
            written += chunk;
        }
        return written;
    }

    /**
     * Read up to len floats into dst[off..off+len) from the ring buffer.
     * @return number of floats actually read
     * @throws NullPointerException if dst is null
     * @throws IndexOutOfBoundsException if off/len are out of bounds
     */
    public int read(float[] dst, int off, int len) {
        Objects.requireNonNull(dst, "dst must not be null");
        if (off < 0 || len < 0 || off + len > dst.length) {
            throw new IndexOutOfBoundsException("dst index out of bounds");
        }
        int read = 0;
        while (read < len) {
            int avail = availableToRead();
            if (avail == 0) break;
            int idx = (int)(readIndex.get() & mask);
            int chunk = Math.min(len - read, Math.min(avail, buffer.length - idx));
            System.arraycopy(buffer, idx, dst, off + read, chunk);
            readIndex.addAndGet(chunk);
            read += chunk;
        }
        return read;
    }

    /** Reset the buffer to empty. */
    public void clear() {
        writeIndex.set(0L);
        readIndex.set(0L);
    }
}
