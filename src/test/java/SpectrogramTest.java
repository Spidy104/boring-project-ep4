import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dsp.Spectrogram;

import java.util.Arrays;

/**
 * Spectrogram sanity: a sine at f Hz should show peak energy near the corresponding bin.
 */
public class SpectrogramTest {

    @Test
    public void sineShowsPeakBin() {
        int fs = 8000;
        double f = 440.0;
        int frame = 256;
        int hop = 128;
        int N = frame * 4;
        float[] s = new float[N];
        for (int i = 0; i < N; i++) s[i] = (float)Math.sin(2*Math.PI*f*i/fs);

        double[][] mag = Spectrogram.compute(s, frame, hop);
        assertTrue(mag.length > 0);

        double peakFreq = getPeakFreq(frame, mag, fs);
        // allow ~15 Hz tolerance for small frame size
        assertEquals(f, peakFreq, 15.0, "Expected peak near " + f + " Hz; got " + peakFreq + " Hz");
    }

    private static double getPeakFreq(int frame, double[][] mag, int fs) {
        int bins = frame /2 + 1;
        int sumIdx = 0;
        int count = 0;
        for (double[] doubles : mag) {
            double maxv = -1;
            int maxi = -1;
            for (int k = 0; k < bins; k++) {
                if (doubles[k] > maxv) {
                    maxv = doubles[k];
                    maxi = k;
                }
            }
            sumIdx += maxi;
            count++;
        }
        double avgBin = sumIdx / (double) count;
        double freqPerBin = fs / (double) frame;
        return avgBin * freqPerBin;
    }

    @Test
    @DisplayName("Silence produces near-zero bins")
    public void silenceAllZero() {
        int frame = 256, hop = 128, fs = 8000;
        float[] s = new float[frame * 2];
        double[][] mag = Spectrogram.compute(s, frame, hop);
        for (double[] row : mag) {
            for (double v : row) assertEquals(0.0, v, 1e-7);
        }
    }

    @Test
    @DisplayName("DC signal peaks at bin 0")
    public void dcSignalPeaksAtZero() {
        int frame = 256, hop = 128, fs = 8000;
        float[] s = new float[frame * 2];
        Arrays.fill(s, 1.0f);
        double[][] mag = Spectrogram.compute(s, frame, hop);
        for (double[] row : mag) {
            int maxIdx = 0;
            double maxVal = row[0];
            for (int k = 1; k < row.length; k++) {
                if (row[k] > maxVal) { maxVal = row[k]; maxIdx = k; }
            }
            assertEquals(0, maxIdx, "DC should peak at bin 0");
        }
    }

    @Test
    @DisplayName("Nyquist frequency peaks at last bin (even frame size)")
    public void nyquistPeaksAtLastBin() {
        int frame = 256, hop = 128, fs = 8000;
        float[] s = new float[frame * 2];
        double nyquist = fs / 2.0;
        for (int i = 0; i < s.length; i++) s[i] = (float)Math.sin(Math.PI * i);
        double[][] mag = Spectrogram.compute(s, frame, hop);
        int lastBin = frame / 2;
        for (double[] row : mag) {
            int maxIdx = 0;
            double maxVal = row[0];
            for (int k = 1; k < row.length; k++) {
                if (row[k] > maxVal) { maxVal = row[k]; maxIdx = k; }
            }
            assertEquals(lastBin, maxIdx, "Nyquist should peak at last bin");
        }
    }

    @Test
    @DisplayName("Short input (shorter than frame size) produces one frame")
    public void shortInputOneFrame() {
        int frame = 256, hop = 128, fs = 8000;
        float[] s = new float[100];
        double[][] mag = Spectrogram.compute(s, frame, hop);
        assertEquals(1, mag.length);
        assertEquals(frame / 2 + 1, mag[0].length);
    }
}