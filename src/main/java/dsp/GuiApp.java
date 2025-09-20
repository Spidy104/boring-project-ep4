package dsp;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class GuiApp extends Application {
    private final Label bufferFillLabel = new Label("Buffer: 0%");
    private final Label inputLevelLabel = new Label("Input Level: -inf dB");
    private final Canvas spectrogramCanvas = new Canvas(600, 256);
    private boolean running = false;
    private Button startButton;
    private Button stopButton;

    @Override
    public void start(Stage stage) {
        startButton = new Button("Start Mic");
        stopButton = new Button("Stop Mic");
        stopButton.setDisable(true);

        startButton.setOnAction(e -> onStart());
        stopButton.setOnAction(e -> onStop());

        HBox buttonBox = new HBox(10, startButton, stopButton);
        VBox labelBox = new VBox(10, bufferFillLabel, inputLevelLabel);
        VBox leftBox = new VBox(20, buttonBox, labelBox);

        BorderPane root = new BorderPane();
        root.setLeft(leftBox);
        root.setCenter(spectrogramCanvas);

        Scene scene = new Scene(root, 800, 300);
        stage.setTitle("Minimal DSP Spectrogram GUI");
        stage.setScene(scene);
        stage.show();

        drawSpectrogramPlaceholder();
    }

    private void onStart() {
        running = true;
        startButton.setDisable(true);
        stopButton.setDisable(false);
        // TODO: Start mic, DSP pipeline, update GUI in real time
    }

    private void onStop() {
        running = false;
        startButton.setDisable(false);
        stopButton.setDisable(true);
        // TODO: Stop mic, reset buffer, clear spectrogram
    }

    private void drawSpectrogramPlaceholder() {
        GraphicsContext gc = spectrogramCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, spectrogramCanvas.getWidth(), spectrogramCanvas.getHeight());
        gc.strokeText("Spectrogram will appear here", 20, spectrogramCanvas.getHeight() / 2);
    }

    public static void main(String[] args) {
        launch(args);
    }
}

