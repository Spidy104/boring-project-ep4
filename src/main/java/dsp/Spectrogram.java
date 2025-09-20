package dsp;

import org.jtransforms.fft.DoubleFFT_1D;
import org.jtransforms.fft.FloatFFT_1D;

import java.util.Arrays;

/**
 * Computes the magnitude spectrogram of a signal using the Hann window and real FFT.
 */
public final class Spectrogram {
    /**
     * Computes a magnitude spectrogram from double samples.
     * @param samples input signal (not null)
     * @param frameSize FFT size (must be > 0 and <= samples.length)
     * @param hop hop size (must be > 0)
     * @return [frame][bin] array of magnitudes
     */
    public static double[][] compute(double[] samples, int frameSize, int hop) {
        if (samples == null) throw new NullPointerException("samples");
        if (frameSize <= 0 || hop <= 0) throw new IllegalArgumentException("frameSize and hop must be > 0");
        if (samples.length < 1) return new double[0][frameSize/2+1];
        int frames = samples.length < frameSize ? 1 : 1 + (samples.length - frameSize) / hop;
        int bins = frameSize / 2 + 1;
        double[] window = hann(frameSize);
        DoubleFFT_1D fft = new DoubleFFT_1D(frameSize);
        double[][] mag = new double[frames][bins];
        double[] buf = new double[frameSize];
        double[] fftBuf = new double[frameSize];
        for (int f = 0; f < frames; f++) {
            int off = f * hop;
            int copyLen = Math.max(0, Math.min(frameSize, samples.length - off));
            Arrays.fill(buf, 0.0);
            if (copyLen > 0) System.arraycopy(samples, off, buf, 0, copyLen);
            for (int i = 0; i < frameSize; i++) buf[i] *= window[i];
            System.arraycopy(buf, 0, fftBuf, 0, frameSize);
            fft.realForward(fftBuf);
            mag[f][0] = Math.abs(fftBuf[0]);
            for (int k = 1; k < frameSize/2; k++) {
                double re = fftBuf[2*k];
                double im = fftBuf[2*k + 1];
                mag[f][k] = Math.hypot(re, im);
            }
            if (frameSize % 2 == 0) mag[f][frameSize/2] = Math.abs(fftBuf[1]);
        }
        return mag;
    }

    /**
     * Computes a magnitude spectrogram from float samples.
     * @param samples input signal (not null)
     * @param frameSize FFT size (must be > 0 and <= samples.length)
     * @param hop hop size (must be > 0)
     * @return [frame][bin] array of magnitudes
     */
    public static double[][] compute(float[] samples, int frameSize, int hop) {
        if (samples == null) throw new NullPointerException("samples");
        if (frameSize <= 0 || hop <= 0) throw new IllegalArgumentException("frameSize/hop must be > 0");
        if (samples.length < 1) return new double[0][frameSize/2+1];
        int frames = samples.length < frameSize ? 1 : 1 + (samples.length - frameSize) / hop;
        int bins = frameSize / 2 + 1;
        float[] window = hannFloat(frameSize);
        FloatFFT_1D fft = new FloatFFT_1D(frameSize);
        double[][] mag = new double[frames][bins];
        float[] buf = new float[frameSize];
        float[] fftBuf = new float[frameSize];
        for (int f = 0; f < frames; f++) {
            int off = f * hop;
            int copyLen = Math.max(0, Math.min(frameSize, samples.length - off));
            Arrays.fill(buf, 0f);
            if (copyLen > 0) System.arraycopy(samples, off, buf, 0, copyLen);
            for (int i = 0; i < frameSize; i++) buf[i] *= window[i];
            System.arraycopy(buf, 0, fftBuf, 0, frameSize);
            fft.realForward(fftBuf);
            mag[f][0] = Math.abs(fftBuf[0]);
            for (int k = 1; k < frameSize/2; k++) {
                float re = fftBuf[2*k];
                float im = fftBuf[2*k + 1];
                mag[f][k] = Math.hypot(re, im);
            }
            if (frameSize % 2 == 0) mag[f][frameSize/2] = Math.abs(fftBuf[1]);
        }
        return mag;
    }

    private static double[] hann(int N) {
        double[] w = new double[N];
        for (int i = 0; i < N; i++) w[i] = 0.5 * (1 - Math.cos(2*Math.PI*i/(N-1)));
        return w;
    }
    private static float[] hannFloat(int N) {
        float[] w = new float[N];
        for (int i = 0; i < N; i++) w[i] = (float)(0.5 * (1 - Math.cos(2*Math.PI*i/(N-1))));
        return w;
    }
}
