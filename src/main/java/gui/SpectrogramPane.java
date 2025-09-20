package gui;

import dsp.Spectrogram;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SpectrogramPane {

    private static final Logger LOGGER = Logger.getLogger(SpectrogramPane.class.getName());

    private final Canvas canvas;
    private int frameSize = 1024;
    private int hop = 256;

    // display tuning (exposed for future UI sliders)
    private double dynamicRangeDb = 80.0; // dB
    private double gamma = 0.7;           // <1 brightens low energies

    public SpectrogramPane(double width, double height) {
        this.canvas = new Canvas(width, height);
    }

    public Canvas getCanvas() { return canvas; }

    public void setFrameSize(int frameSize) { this.frameSize = frameSize; }
    public void setHop(int hop) { this.hop = hop; }

    public void setDynamicRangeDb(double dr) { this.dynamicRangeDb = dr; }
    public void setGamma(double g) { this.gamma = g; }

    /**
     * Update the spectrogram with a new snapshot (should be called on FX thread).
     * data should be a float[] of recent samples (length > frameSize recommended).
     */
    public void updateSamples(float[] data) {
        if (data == null || data.length <= frameSize) return;
        try {
            double[][] mag = Spectrogram.compute(data, frameSize, hop);
            drawMag(mag);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Exception in updateSamples", ex);
        }
    }

    private void drawMag(double[][] mag) {
        try {
            GraphicsContext gc = canvas.getGraphicsContext2D();
            int frames = mag.length;
            int bins = mag[0].length;
            int w = (int) canvas.getWidth();
            int h = (int) canvas.getHeight();

            WritableImage img = new WritableImage(w, h);
            PixelWriter pw = img.getPixelWriter();

            // find global max magnitude (avoid log(0))
            double minNonZero = 1e-12;
            double globalMax = minNonZero;
            for (double[] doubles : mag) {
                for (int j = 0; j < bins; j++) {
                    double v = doubles[j];
                    if (v > globalMax) globalMax = v;
                }
            }

            double maxDb = 20.0 * Math.log10(globalMax);
            double minDb = maxDb - dynamicRangeDb;

            // Draw: time -> x, freq -> y (0 at bottom)
            for (int x = 0; x < w; x++) {
                int fi = (int) Math.round(x * (frames - 1) / (double) Math.max(1, (w - 1)));
                for (int y = 0; y < h; y++) {
                    int bin = (int) ((1.0 - y / (double)(h - 1)) * (bins - 1));
                    double v = Math.max(minNonZero, mag[fi][bin]);
                    double db = 20.0 * Math.log10(v);
                    double norm = (db - minDb) / (maxDb - minDb);
                    norm = Math.max(0.0, Math.min(1.0, norm));
                    double adjusted = Math.pow(norm, gamma);
                    int argb = ColorMap.mapToARGB(adjusted);
                    pw.setArgb(x, y, argb);
                }
            }

            gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
            gc.drawImage(img, 0, 0, canvas.getWidth(), canvas.getHeight());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Exception in drawMag", ex);
        }
    }
}