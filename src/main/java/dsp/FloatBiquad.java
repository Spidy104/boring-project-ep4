package dsp;

import java.util.Objects;

public final class FloatBiquad {
    private double b0, b1, b2, a1, a2;
    private double z1, z2;

    public FloatBiquad(double b0, double b1, double b2, double a1, double a2) {
        setCoeffs(b0, b1, b2, a1, a2);
        reset();
    }

    public void setCoeffs(double nb0, double nb1, double nb2, double na1, double na2) {
        this.b0 = nb0; this.b1 = nb1; this.b2 = nb2;
        this.a1 = na1; this.a2 = na2;
    }
    public void reset() {
        z1 = 0.0;
        z2 = 0.0;
    }
    public void processInPlace(double[] buf, int len) {
        Objects.requireNonNull(buf, "buf must not be null");
        for (int i = 0; i < len; i++) {
            double x = buf[i];
            double y = b0 * x + z1;
            double z1New = b1 * x - a1 * y + z2;
            double z2New = b2 * x - a2 * y;
            buf[i] = y;
            z1 = z1New;
            z2 = z2New;
        }
    }

}
