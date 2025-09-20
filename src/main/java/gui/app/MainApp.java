package gui.app;

import gui.ControlsPane;
import gui.SpectrogramPane;
import gui.audio.AudioEngine;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.control.Label;
import javafx.geometry.Insets;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * MainApp updated to include ControlsPane (EQ sliders) wired to AudioEngine.
 */
public class MainApp extends Application {

    private AudioEngine engine;
    private SpectrogramPane spectrogramPane;
    private Label bufferLabel;
    private Label levelLabel;
    private final Label sampleRateLabel = new Label("SR: 44100 Hz");
    private static final Logger LOGGER = Logger.getLogger(MainApp.class.getName());

    @Override
    public void start(Stage stage) {
        bufferLabel = new Label("Buffer: 0/0");
        levelLabel  = new Label("Level: -inf dB");
        spectrogramPane = new SpectrogramPane(900, 420);

        // Create an audio engine. Provide callbacks for snapshot, buffer and level.
        engine = new AudioEngine(sample -> {
            try {
                spectrogramPane.updateSamples(sample);
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Exception updating spectrogram", ex);
            }
        }, (avail, cap) -> {
            try {
                bufferLabel.setText(String.format("Buffer: %d / %d", avail, cap));
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Exception updating buffer label", ex);
            }
        }, levelDb -> {
            try {
                levelLabel.setText(String.format("Level: %.1f dB", levelDb));
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Exception updating level label", ex);
            }
        });

        // ControlsPane: pass a callback that receives double[] coeffs and applies to engine
        ControlsPane controls = new ControlsPane(coeffs -> {
            // apply coefficients on the audio engine thread-safely
            engine.setBiquadCoeffs(coeffs[0], coeffs[1], coeffs[2], coeffs[3], coeffs[4]);
        }, /* sampleRate */ 44100.0);

        // Buttons area (Start/Stop) handled by engine via simple methods
        HBox topControls = getHBox();

        VBox left = new VBox(8, controls);
        left.setPadding(new Insets(6));

        BorderPane root = new BorderPane();
        root.setTop(topControls);
        root.setLeft(left);
        root.setCenter(spectrogramPane.getCanvas());

        Scene scene = new Scene(root, 1200, 700);
        stage.setScene(scene);
        stage.setTitle("Java DSP — Modular GUI (EQ + Spectrogram)");
        stage.show();
    }

    private HBox getHBox() {
        Button startBtn = new Button("Start");
        Button stopBtn = new Button("Stop");
        stopBtn.setDisable(true);

        startBtn.setOnAction(e -> {
            try {
                engine.start();
                startBtn.setDisable(true);
                stopBtn.setDisable(false);
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Exception starting engine", ex);
            }
        });
        stopBtn.setOnAction(e -> {
            try {
                engine.stop();
                startBtn.setDisable(false);
                stopBtn.setDisable(true);
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Exception stopping engine", ex);
            }
        });

        HBox topControls = new HBox(8, startBtn, stopBtn, bufferLabel, levelLabel, sampleRateLabel);
        topControls.setPadding(new Insets(6));
        return topControls;
    }

    @Override
    public void stop() throws Exception {
        if (engine != null) engine.stop();
        super.stop();
    }

    static void main(String[] args) { launch(args); }
}