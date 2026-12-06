package bomberman.managers;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Singleton Pattern quản lý nhạc nền (BGM) và hiệu ứng âm thanh (SFX)
 * Sử dụng thư viện chuẩn javax.sound.sampled của JDK (không phụ thuộc javafx.media).
 */
public class SoundManager {

    private static SoundManager instance;

    private static class SoundData {
        final AudioFormat format;
        final byte[] bytes;
        final float volume;

        SoundData(AudioFormat format, byte[] bytes, float volume) {
            this.format = format;
            this.bytes = bytes;
            this.volume = volume;
        }
    }

    private final Map<String, SoundData> sfxMap = new HashMap<>();
    private Clip bgmClip;
    private String currentBgmName = "";
    private boolean muted = false;

    private SoundManager() {
        loadAllSounds();
    }

    public static SoundManager getInstance() {
        if (instance == null) {
            instance = new SoundManager();
        }
        return instance;
    }

    private void loadAllSounds() {
        loadSfx("place_bomb", "res/sounds/place_bomb.wav", 0.8f);
        loadSfx("explosion", "res/sounds/explosion.wav", 0.9f);
        loadSfx("item", "res/sounds/item.wav", 0.8f);
        loadSfx("hurt", "res/sounds/hurt.wav", 0.9f);
        loadSfx("enemy_die", "res/sounds/enemy_die.wav", 0.85f);
        loadSfx("win", "res/sounds/win.wav", 0.9f);
        loadSfx("gameover", "res/sounds/gameover.wav", 0.9f);
    }

    private void loadSfx(String name, String path, float volume) {
        File file = new File(path);
        if (!file.exists()) {
            System.out.println("[SoundManager] Chưa có file hiệu ứng (bỏ qua): " + path);
            return;
        }

        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat baseFormat = rawStream.getFormat();
            AudioFormat pcmFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2,
                    baseFormat.getSampleRate(),
                    false
            );

            try (AudioInputStream pcmStream = AudioSystem.getAudioInputStream(pcmFormat, rawStream)) {
                byte[] audioBytes = pcmStream.readAllBytes();
                sfxMap.put(name, new SoundData(pcmFormat, audioBytes, volume));
            }
        } catch (Exception e) {
            System.err.println("[SoundManager] Lỗi tải SFX " + path + ": " + e.getMessage());
        }
    }

    public void playSfx(String name) {
        if (muted) {
            return;
        }
        SoundData data = sfxMap.get(name);
        if (data == null) {
            return;
        }

        try {
            Clip clip = AudioSystem.getClip();
            try (AudioInputStream stream = new AudioInputStream(
                    new ByteArrayInputStream(data.bytes),
                    data.format,
                    data.bytes.length / data.format.getFrameSize())) {
                clip.open(stream);
            }
            setClipVolume(clip, data.volume);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception e) {
            System.err.println("[SoundManager] Không thể phát SFX " + name + ": " + e.getMessage());
        }
    }

    public void playMenuBgm() {
        playBgm("menu_bgm", "res/sounds/menu_bgm.wav", 0.5f);
    }

    public void playGameBgm() {
        playBgm("game_bgm", "res/sounds/game_bgm.wav", 0.45f);
    }

    private void playBgm(String name, String path, float volume) {
        if (name.equals(currentBgmName) && bgmClip != null && bgmClip.isOpen()) {
            if (!muted && !bgmClip.isRunning()) {
                bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
            return;
        }

        stopBgm();
        currentBgmName = name;

        File file = new File(path);
        if (!file.exists()) {
            System.out.println("[SoundManager] Chưa có file nhạc nền (bỏ qua): " + path);
            return;
        }

        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat baseFormat = rawStream.getFormat();
            AudioFormat pcmFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2,
                    baseFormat.getSampleRate(),
                    false
            );

            try (AudioInputStream pcmStream = AudioSystem.getAudioInputStream(pcmFormat, rawStream)) {
                bgmClip = AudioSystem.getClip();
                bgmClip.open(pcmStream);
                setClipVolume(bgmClip, volume);
                if (!muted) {
                    bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            }
        } catch (Exception e) {
            System.err.println("[SoundManager] Lỗi tải BGM " + path + ": " + e.getMessage());
        }
    }

    public void stopBgm() {
        if (bgmClip != null) {
            bgmClip.stop();
            bgmClip.close();
            bgmClip = null;
        }
        currentBgmName = "";
    }

    public void toggleMute() {
        muted = !muted;
        if (bgmClip != null && bgmClip.isOpen()) {
            if (muted) {
                bgmClip.stop();
            } else {
                bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        }
    }

    public boolean isMuted() {
        return muted;
    }

    private void setClipVolume(Clip clip, float volume) {
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = (float) (Math.log(Math.max(volume, 0.0001f)) / Math.log(10.0) * 20.0);
                dB = Math.max(gainControl.getMinimum(), Math.min(gainControl.getMaximum(), dB));
                gainControl.setValue(dB);
            }
        } catch (Exception ignored) {
        }
    }
}