package meddrop.util;

import java.awt.Toolkit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Utilitas alarm suara darurat IGD menggunakan sintesis gelombang audio Java.
 */
public class AlarmSystem {

    public static void bunyikanSirineSOS() {
        Thread alarmThread = new Thread(() -> {
            try {
                float sampleRate = 8000f;
                AudioFormat formatSuara = new AudioFormat(sampleRate, 8, 1, true, false);
                try (SourceDataLine speaker = AudioSystem.getSourceDataLine(formatSuara)) {
                    speaker.open(formatSuara);
                    speaker.start();

                    int[] nadaHz = {880, 1046, 880};
                    byte[] buffer = new byte[1];
                    for (int freq : nadaHz) {
                        for (int i = 0; i < 1600; i++) {
                            double sudut = i / (sampleRate / freq) * 2.0 * Math.PI;
                            buffer[0] = (byte) (Math.sin(sudut) * 90.0);
                            speaker.write(buffer, 0, 1);
                        }
                        Thread.sleep(90);
                    }
                    speaker.drain();
                    speaker.stop();
                }
            } catch (Exception e) {
                Toolkit.getDefaultToolkit().beep();
            }
        }, "MedDrop-SOS-Alarm");
        alarmThread.setDaemon(true);
        alarmThread.start();
    }
}
