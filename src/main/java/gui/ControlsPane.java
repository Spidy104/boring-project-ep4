package gui;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.GridPane;

import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import dsp.BiQuadDesigner;

/**
 * ControlsPane: frequency, Q and gain sliders for a single peaking EQ band.
 * When sliders change, we compute biquad coefficients and call the provided callback
 * with a double[] { b0,b1,b2,a1,a2 }.
 */
public class ControlsPane extends GridPane {

    private final Slider freqSlider;
    private final Slider qSlider;
    private final Slider gainSlider;

    private static final Logger LOGGER = Logger.getLogger(ControlsPane.class.getName());

    /**
     * @param onCoeffs callback accepting double[] coeffs {b0,b1,b2,a1,a2}
     */
    public ControlsPane(Consumer<double[]> onCoeffs, double sampleRate) {
        setHgap(8);
        setVgap(6);
        setPadding(new Insets(8));

        // Frequency slider (log-friendly behavior via slider values in Hz)
        Label fLabel = new Label("Freq (Hz)");
        freqSlider = new Slider(20, Math.min(20000, sampleRate / 2.0), 1000);
        freqSlider.setShowTickMarks(true);
        freqSlider.setShowTickLabels(true);
        freqSlider.setMajorTickUnit(1000);
        freqSlider.setBlockIncrement(100);

        // Q slider (quality)
        Label qLabel = new Label("Q");
        qSlider = new Slider(0.2, 10.0, 1.0);
        qSlider.setShowTickMarks(true);
        qSlider.setShowTickLabels(true);
        qSlider.setMajorTickUnit(1.0);
        qSlider.setBlockIncrement(0.1);

        // Gain slider (dB)
        Label gLabel = new Label("Gain (dB)");
        gainSlider = new Slider(-12.0, 12.0, 0.0);
        gainSlider.setShowTickMarks(true);
        gainSlider.setShowTickLabels(true);
        gainSlider.setMajorTickUnit(6.0);
        gainSlider.setBlockIncrement(0.5);

        // Place in grid: label + slider
        add(fLabel, 0, 0);
        add(freqSlider, 1, 0);
        add(qLabel, 0, 1);
        add(qSlider, 1, 1);
        add(gLabel, 0, 2);
        add(gainSlider, 1, 2);

        // throttle/forward changes: when any slider changes, compute b0..a2 and call onCoeffs
        Runnable update = () -> {
            double f0 = freqSlider.getValue();
            double Q = qSlider.getValue();
            double gainDb = gainSlider.getValue();
            double[] coeffs = BiQuadDesigner.peakingEQ(f0, sampleRate, Q, gainDb);
            try {
                onCoeffs.accept(coeffs);
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Exception in onCoeffs callback", ex);
            }
        };

        // listeners
        freqSlider.valueProperty().addListener((o, oldV, newV) -> update.run());
        qSlider.valueProperty().addListener((o, oldV, newV) -> update.run());
        gainSlider.valueProperty().addListener((o, oldV, newV) -> update.run());

        // trigger initial update
        update.run();
    }

    // Optional getters if needed
    public double getFrequency() { return freqSlider.getValue(); }
    public double getQ() { return qSlider.getValue(); }
    public double getGainDb() { return gainSlider.getValue(); }
}