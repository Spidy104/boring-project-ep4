package dsp;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

/**
 * Utility for reading and writing mono 16-bit PCM WAV files as float arrays.
 */
public final class WavIO {
    /**
     * Holds audio samples and sample rate.
     * @param samples normalized float samples in [-1, 1]
     * @param sampleRate sample rate in Hz
     */
    public record SampleData(float[] samples, float sampleRate) {}

    /**
     * Reads a WAV file (16-bit PCM, any channel count) and returns mono float samples.
     * If the file is multi-channel, channels are averaged to mono.
     * @param file WAV file to read
     * @return SampleData with normalized samples and sample rate
     * @throws Exception if file is not valid or not 16-bit PCM
     */
    public static SampleData readMono16(File file) throws Exception {
        Objects.requireNonNull(file, "file must not be null");
        if (!file.exists() || !file.isFile()) {
            throw new IllegalArgumentException("File does not exist: " + file);
        }
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(file)) {
            AudioFormat fmt = ais.getFormat();
            if (fmt.getEncoding() != AudioFormat.Encoding.PCM_SIGNED || fmt.getSampleSizeInBits() != 16) {
                throw new UnsupportedAudioFileException("Only 16-bit PCM signed supported");
            }
            boolean bigEndian = fmt.isBigEndian();
            int channels = fmt.getChannels();
            ByteArrayOutputStream bout = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = ais.read(buffer)) != -1) bout.write(buffer, 0, read);
            byte[] audioBytes = bout.toByteArray();
            if (audioBytes.length == 0) {
                return new SampleData(new float[0], fmt.getSampleRate());
            }
            int frames = audioBytes.length / (2 * channels);
            float[] samples = new float[frames];
            ByteBuffer bb = ByteBuffer.wrap(audioBytes);
            bb.order(bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
            for (int f = 0; f < frames; f++) {
                int acc = 0;
                for (int ch = 0; ch < channels; ch++) {
                    short s = bb.getShort();
                    acc += s;
                }
                float avg = (acc / (float) channels) / 32768f;
                // Clamp to [-1, 1]
                avg = Math.max(-1f, Math.min(1f, avg));
                samples[f] = avg;
            }
            return new SampleData(samples, fmt.getSampleRate());
        }
    }

    /**
     * Writes mono float samples to a 16-bit PCM WAV file.
     * @param outFile file to write
     * @param samples normalized float samples in [-1, 1]
     * @param sampleRate sample rate in Hz
     * @throws Exception if writing fails
     */
    public static void writeMono16(File outFile, float[] samples, float sampleRate) throws Exception {
        Objects.requireNonNull(outFile, "outFile must not be null");
        Objects.requireNonNull(samples, "samples must not be null");
        if (samples.length == 0) {
            throw new IllegalArgumentException("samples array is empty");
        }
        int channels = 1;
        AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false); // little-endian
        byte[] bytes = new byte[samples.length * 2];
        ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        for (float sample : samples) {
            float d = Math.max(-1f, Math.min(1f, sample));
            short s = (short) Math.round(d * 32767f);
            bb.putShort(s);
        }
        try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
             AudioInputStream ais = new AudioInputStream(bis, format, samples.length)) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, outFile);
        }
    }
}
