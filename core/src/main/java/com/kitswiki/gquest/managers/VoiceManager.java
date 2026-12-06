package com.kitswiki.gquest.managers;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.kitswiki.gquest.hud.mainMenu.SettingdDialog;

import static com.kitswiki.gquest.hud.mainMenu.SettingdDialog.prefs;

public class VoiceManager {

    private final AssetManager assetManager;

    private Sound currentSound;
    private long currentSoundId = -1;

    private String language = "...";
    private float volume = 1f;

    public VoiceManager(AssetManager assetManager) {
        this.assetManager = assetManager;
        language = prefs.getString("lang", "en");
    }

    public void build()
    {
        stop();
        this.language = prefs.getString("lang", "en");
    }

    public boolean play(String key)
    {
        stop();

        if(key == null || key.indexOf('.') == -1) return false;

        String folder = key.substring(0, key.indexOf('.'));
        if(folder.startsWith("skelet"))
        {
            folder = "skelet";
        }
        String path = "voices/" + language + "/" + folder + "/" + key + ".ogg";

        if(!assetManager.isLoaded(path, Sound.class)) return false;

        currentSound = assetManager.get(path, Sound.class);
        volume = SettingdDialog.prefs.getInteger("vol",50) / 100f;
        currentSoundId = currentSound.play(volume);
        return currentSoundId != -1;
    }

    public void stop() {
        if (currentSound != null && currentSoundId != -1) {
            currentSound.stop(currentSoundId);
        }

        currentSound = null;
        currentSoundId = -1;
    }

    public void setLanguage(String language) {
        stop();
        this.language = language;
    }

    public void setVolume(float volume) {
        this.volume = MathUtils.clamp(volume, 0f, 1f);

        if (currentSound != null && currentSoundId != -1) {
            currentSound.setVolume(currentSoundId, this.volume);
        }
    }
}
