import dsp.SpscFloatRing;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for SpscFloatRing: basic write/read and wraparound behavior.
 */
public class SpscFloatRingTest {

    @Test
    public void writeReadBasic() {
        SpscFloatRing r = new SpscFloatRing(8); // capacity = 256
        float[] src = new float[100];
        for (int i = 0; i < src.length; i++) src[i] = i + 1;

        int w = r.write(src, 0, src.length);
        assertTrue(w > 0);
        assertEquals(w, r.availableToRead());

        float[] dst = new float[w];
        int rd = r.read(dst, 0, dst.length);
        assertEquals(w, rd);

        for (int i = 0; i < rd; i++) assertEquals(src[i], dst[i], 1e-7f);
    }

    @Test
    public void wraparoundWorks() {
        SpscFloatRing r = new SpscFloatRing(4); // capacity = 16
        float[] a = new float[12];
        for (int i = 0; i < a.length; i++) a[i] = i + 1;

        int w1 = r.write(a, 0, 12);
        assertEquals(12, w1);

        float[] out1 = new float[8];
        int r1 = r.read(out1, 0, 8);
        assertEquals(8, r1);

        // now buffer has space again, try writing more
        int w2 = r.write(a, 0, 8);
        assertTrue(w2 > 0, "Expected to write more after wraparound");
    }

    @Test
    public void availableCountersStayConsistent() {
        SpscFloatRing r = new SpscFloatRing(3); // capacity = 8
        float[] buf = new float[8];
        int w = r.write(buf, 0, buf.length);
        assertTrue(w <= r.capacity());
        assertEquals(w, r.availableToRead());

        int r1 = r.read(buf, 0, w / 2);
        assertEquals(w / 2, r1);
        assertEquals(w - r1, r.availableToRead());
    }

    @Test
    @DisplayName("Write and read zero elements")
    public void writeReadZero() {
        SpscFloatRing r = new SpscFloatRing(4);
        float[] buf = new float[8];
        int w = r.write(buf, 0, 0);
        assertEquals(0, w);
        int rd = r.read(buf, 0, 0);
        assertEquals(0, rd);
    }

    @Test
    @DisplayName("Write more than capacity only writes up to capacity")
    public void writeMoreThanCapacity() {
        SpscFloatRing r = new SpscFloatRing(2); // capacity = 4
        float[] buf = {1,2,3,4,5,6};
        int w = r.write(buf, 0, buf.length);
        assertEquals(4, w);
    }

    @Test
    @DisplayName("Read more than available only reads what's available")
    public void readMoreThanAvailable() {
        SpscFloatRing r = new SpscFloatRing(3); // capacity = 8
        float[] buf = {1,2,3};
        r.write(buf, 0, buf.length);
        float[] out = new float[10];
        int rd = r.read(out, 0, out.length);
        assertEquals(3, rd);
        for (int i = 0; i < 3; i++) assertEquals(buf[i], out[i], 1e-7f);
    }

    @Test
    @DisplayName("Clear resets buffer state")
    public void clearResetsState() {
        SpscFloatRing r = new SpscFloatRing(3);
        float[] buf = {1,2,3};
        r.write(buf, 0, buf.length);
        r.clear();
        assertEquals(0, r.availableToRead());
        assertEquals(r.capacity(), r.availableToWrite());
    }

    @Test
    @DisplayName("Write/read with offset and length")
    public void writeReadWithOffset() {
        SpscFloatRing r = new SpscFloatRing(3);
        float[] src = {0, 1, 2, 3, 4, 5};
        int w = r.write(src, 2, 3); // write 2,3,4
        assertEquals(3, w);
        float[] dst = new float[5];
        int rd = r.read(dst, 1, 3);
        assertEquals(3, rd);
        assertEquals(2, dst[1], 1e-7f);
        assertEquals(3, dst[2], 1e-7f);
        assertEquals(4, dst[3], 1e-7f);
    }

    @Test
    @DisplayName("Null and bounds checks throw")
    public void nullAndBoundsChecks() {
        SpscFloatRing r = new SpscFloatRing(3);
        float[] buf = {1,2,3};
        assertThrows(NullPointerException.class, () -> r.write(null, 0, 1));
        assertThrows(NullPointerException.class, () -> r.read(null, 0, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> r.write(buf, -1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> r.write(buf, 0, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> r.read(buf, -1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> r.read(buf, 0, 4));
    }
}