package gui.audio;

import dsp.FloatBiquad;
import dsp.FloatFIR;
import dsp.SpscFloatRing;
import javafx.application.Platform;

import javax.sound.sampled.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.concurrent.locks.LockSupport;

/**
 * Small audio engine: capture -> ring buffer -> DSP consumer -> UI callbacks.
 * Modernized for Java 25: uses virtual threads, var, and improved idioms.
 * Keep it framework-agnostic (no JavaFX imports except Platform.runLater).
 */
public final class AudioEngine {

    private static final Logger LOGGER = Logger.getLogger(AudioEngine.class.getName());

    private final Consumer<float[]> onSpectrogramSnapshot;
    private final BiConsumer<Integer, Integer> onBufferUpdate;
    private final Consumer<Double> onLevel;

    private SpscFloatRing ring;
    private TargetDataLine micLine;
    private Thread producerThread;
    private Thread consumerThread;
    private final AtomicBoolean running = new AtomicBoolean(false);

    // DSP objects
    private FloatFIR floatFIR;
    private final FloatBiquad floatBiquad;

    // config
    private final float sampleRate = 44100f;
    private final int procBlock = 1024;
    private static final int RING_POW2 = 15; // 32768

    public AudioEngine(Consumer<float[]> onSpectrogramSnapshot,
                       BiConsumer<Integer, Integer> onBufferUpdate,
                       Consumer<Double> onLevel) {
        this.onSpectrogramSnapshot = onSpectrogramSnapshot;
        this.onBufferUpdate = onBufferUpdate;
        this.onLevel = onLevel;

        // default DSP: no-op
        this.floatFIR = new FloatFIR(new float[]{1.0f}, procBlock * 4);
        this.floatBiquad = new FloatBiquad(1.0, 0.0, 0.0, 0.0, 0.0); // keep your double-based class if present
    }

    public void start() throws LineUnavailableException {
        if (running.get()) return;
        ring = new SpscFloatRing(RING_POW2);

        var fmt = new AudioFormat(sampleRate, 16, 1, true, false);
        var info = new DataLine.Info(TargetDataLine.class, fmt);
        if (!AudioSystem.isLineSupported(info)) throw new LineUnavailableException("Line unsupported");

        micLine = (TargetDataLine) AudioSystem.getLine(info);
        int readBytes = procBlock * 2;
        micLine.open(fmt, readBytes * 4);
        micLine.start();

        running.set(true);

        // Use virtual threads for producer/consumer (Java 21+)
        producerThread = Thread.ofVirtual().start(() -> {
            var byteBuf = new byte[readBytes];
            var floatBuf = new float[readBytes / 2];
            try {
                while (running.get() && !Thread.currentThread().isInterrupted()) {
                    int n = micLine.read(byteBuf, 0, byteBuf.length);
                    if (n <= 0) { Thread.yield(); continue; }
                    int samplesRead = n / 2;
                    for (int i = 0, s = 0; i < samplesRead; i++, s += 2) {
                        int lo = byteBuf[s] & 0xff;
                        int hi = byteBuf[s + 1];
                        short v = (short) ((hi << 8) | lo);
                        floatBuf[i] = v / 32768f;
                    }
                    int written = 0;
                    while (written < samplesRead) {
                        int w = ring.write(floatBuf, written, samplesRead - written);
                        if (w == 0) Thread.yield();
                        else written += w;
                    }
                }
            } finally {
                try { micLine.stop(); micLine.close(); } catch (Exception ignored) {}
            }
        });

        consumerThread = Thread.ofVirtual().start(() -> {
            var inFloat = new float[procBlock];
            var visualBuf = new float[(int) (sampleRate * 2)];
            int visWrite = 0, visSize = 0;
            long lastUpdateTs = System.currentTimeMillis();

            while (running.get() && !Thread.currentThread().isInterrupted()) {
                int got = ring.read(inFloat, 0, procBlock);
                if (got == 0) {
                    // Use LockSupport.parkNanos for efficient virtual thread parking (Java 25 idiom)
                    LockSupport.parkNanos(4_000_000L); // 4 ms
                    continue;
                }

                // DSP: in-place float FIR then biquad (note: floatBiquad currently double-type; convert if needed)
                floatFIR.processInPlace(inFloat, got);
                double[] tmp = new double[got];
                for (int i = 0; i < got; i++) tmp[i] = inFloat[i];
                floatBiquad.processInPlace(tmp, got);
                for (int i = 0; i < got; i++) inFloat[i] = (float) tmp[i];

                // append to visual buffer
                for (int i = 0; i < got; i++) {
                    visualBuf[visWrite] = inFloat[i];
                    visWrite = (visWrite + 1) % visualBuf.length;
                    if (visSize < visualBuf.length) visSize++;
                }

                // peak
                float peak = 1e-12f;
                for (int i = 0; i < got; i++) peak = Math.max(peak, Math.abs(inFloat[i]));
                double levelDb = 20.0 * Math.log10(Math.max(1e-12f, peak));

                long now = System.currentTimeMillis();
                if (now - lastUpdateTs >= 200) {
                    lastUpdateTs = now;
                    // build snapshot (linear order) for spectrogram
                    float[] snapshot = new float[visSize];
                    int start = (visWrite - visSize + visualBuf.length) % visualBuf.length;
                    if (start + visSize <= visualBuf.length) {
                        System.arraycopy(visualBuf, start, snapshot, 0, visSize);
                    } else {
                        int first = visualBuf.length - start;
                        System.arraycopy(visualBuf, start, snapshot, 0, first);
                        System.arraycopy(visualBuf, 0, snapshot, first, visSize - first);
                    }

                    // UI callbacks on FX thread
                    Platform.runLater(() -> {
                        try {
                            onSpectrogramSnapshot.accept(snapshot);
                            onBufferUpdate.accept(ring.availableToRead(), ring.capacity());
                            onLevel.accept(levelDb);
                        } catch (Exception ex) {
                            LOGGER.log(Level.SEVERE, "Exception in UI callback", ex);
                        }
                    });
                }
            }
        });
    }

    public void stop() {
        running.set(false);
        try {
            if (producerThread != null) producerThread.interrupt();
            if (consumerThread != null) consumerThread.interrupt();
            if (micLine != null) { micLine.stop(); micLine.close(); micLine = null; }
            if (ring != null) { ring.clear(); ring = null; }
        } catch (Exception ignored) {}
    }

    // Expose methods to update DSP objects (e.g., from UI sliders)
    public void setFIRTaps(float[] taps) {
        this.floatFIR = new FloatFIR(taps, procBlock * 4);
    }

    public void setBiquadCoeffs(double b0, double b1, double b2, double a1, double a2) {
        this.floatBiquad.setCoeffs(b0, b1, b2, a1, a2);
    }
}