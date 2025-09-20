package dsp;

/**
 * Utility for designing biquad filter coefficients.
 */
public final class BiQuadDesigner {
    /**
     * Designs a lowpass biquad filter.
     * @param f0 cutoff frequency (Hz)
     * @param fs sample rate (Hz)
     * @param Q quality factor (>0)
     * @return array of coefficients: {b0, b1, b2, a1, a2}
     */
    public static double[] lowpass(double f0, double fs, double Q) {
        if (f0 <= 0 || fs <= 0 || Q <= 0) {
            throw new IllegalArgumentException("f0, fs, Q must be > 0");
        }
        double w0 = 2.0 * Math.PI * f0 / fs;
        double alpha = Math.sin(w0) / (2.0 * Q);
        double cosw0 = Math.cos(w0);
        double b0 = (1 - cosw0) / 2.0;
        double b1 = 1 - cosw0;
        double b2 = (1 - cosw0) / 2.0;
        double a0 = 1 + alpha;
        double a1 = -2 * cosw0;
        double a2 = 1 - alpha;
        return new double[] { b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0 };
    }

    /**
     * Designs a peaking EQ biquad filter.
     * @param f0 center frequency (Hz)
     * @param fs sample rate (Hz)
     * @param Q quality factor (>0)
     * @param gainDb gain in dB
     * @return array of coefficients: {b0, b1, b2, a1, a2}
     */
    public static double[] peakingEQ(double f0, double fs, double Q, double gainDb) {
        if (f0 <= 0 || fs <= 0 || Q <= 0) {
            throw new IllegalArgumentException("f0, fs, Q must be > 0");
        }
        double A = Math.pow(10.0, gainDb / 40.0);
        double w0 = 2.0 * Math.PI * f0 / fs;
        double alpha = Math.sin(w0) / (2.0 * Q);
        double cosw0 = Math.cos(w0);
        double b0 = 1 + alpha * A;
        double b1 = -2 * cosw0;
        double b2 = 1 - alpha * A;
        double a0 = 1 + alpha / A;
        double a1 = -2 * cosw0;
        double a2 = 1 - alpha / A;
        return new double[] { b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0 };
    }
}
