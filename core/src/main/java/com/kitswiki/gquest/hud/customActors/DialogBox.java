package com.kitswiki.gquest.hud.customActors;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.kitswiki.gquest.hud.DialogManager;
import com.kitswiki.gquest.hud.mainMenu.SettingdDialog;
import com.kitswiki.gquest.managers.AudioManager;
import com.kitswiki.gquest.managers.VoiceManager;

public class DialogBox extends Table {

    private final AudioManager audioManager;

    private final Label label;
    private String[] lines;
    private int lineIndex;
    private float charTimer;
    private float soundTimer;
    private int visibleChars;
    private boolean open;
    private final VoiceManager voiceManager;
    private String[] lineKeys;
    private boolean voiced;

    private Array<DialogManager.Choice> choices;
    private boolean choosing;
    private int selected;
    private DialogManager.Choice picked;

    private final int MAX_CHOICES_ON_SCREEN = 5;
    private int scrollOffSet;

    private boolean shopMode;
    private String header;

    public DialogBox(Skin skin, AudioManager audioManager, VoiceManager voiceManager) {
        super(skin);

        this.setBackground(skin.getDrawable("dialog"));
        this.audioManager = audioManager;
        this.voiceManager = voiceManager;

        label = new Label("", skin);
        Color color = Color.valueOf("#524F5BFF");
        label.setColor(color);
        label.setAlignment(Align.topLeft);
        label.setWrap(true);
        this.add(label).expand().fill().pad(10);

        setVisible(false);
    }

    public void start(String[] lines, String[] lineKeys, Array<DialogManager.Choice> choices) {
        this.lines = lines;
        this.lineKeys = lineKeys;
        this.choices = choices;
        this.choosing = false;
        this.picked = null;
        this.lineIndex = 0;
        this.visibleChars = 0;
        this.charTimer = 0;
        this.soundTimer = 0;
        this.open = true;
        this.header = null;
        this.shopMode = false;
        label.setText("");
        setVisible(true);

        playCurrentVoice();
    }

    private void playCurrentVoice()
    {
        if(SettingdDialog.prefs.getString("voice").equals("az"))
        {
            voiced = voiceManager.play(lineKeys[lineIndex]);
        }
    }

    public void advance() {
        if (!open || choosing)
        {
            return;
        }

        String currentLine = lines[lineIndex];

        if (visibleChars < currentLine.length()) {
            visibleChars = currentLine.length();
            label.setText(currentLine);
        }
        else {
            lineIndex++;
            if (lineIndex < lines.length) {
                visibleChars = 0;
                charTimer = 0;
                soundTimer = 0;
                label.setText("");
                playCurrentVoice();
            }
            else if(choices != null)
            {
                voiceManager.stop();
                choosing = true;
                selected = 0;
                scrollOffSet = 0;
                refreshChoices();
            }
            else
            {
                close();
            }
        }
    }

    public void moveSelection(int dir)
    {
        if(!choosing)
        {
            return;
        }

        selected = (selected + dir + choices.size) % choices.size;
        refreshChoices();
    }

    private void refreshChoices()
    {

        if(selected < scrollOffSet)
        {
            scrollOffSet = selected;
        }

        else if(selected >= scrollOffSet + MAX_CHOICES_ON_SCREEN)
        {
            scrollOffSet = selected - MAX_CHOICES_ON_SCREEN + 1;
        }

        int end = Math.min(scrollOffSet + MAX_CHOICES_ON_SCREEN, choices.size);

        StringBuilder sb = new StringBuilder();

        if (header != null)
        {
            sb.append(header).append('\n');
        }

        for(int i = scrollOffSet;i <end;i++)
        {
            if (i > scrollOffSet)
            {
                sb.append('\n');
            }
            sb.append(i == selected ? "> ":"  ").append(choices.get(i).text);
        }
        label.setText(sb);
    }

    public void confirmChoice()
    {
        picked = choices.get(selected);
        if(picked.shop != null || shopMode)
        {
            return;
        }
        choosing = false;
        close();
    }

    public DialogManager.Choice consumePicked()
    {
        DialogManager.Choice c = picked;
        picked = null;
        return c;
    }

    public void close() {
        voiceManager.stop();
        this.open = false;
        this.shopMode = false;
        setVisible(false);
    }

    public void showShop(Array<DialogManager.Choice> shopChoices, String header)
    {
        this.choices = shopChoices;
        this.header = header;
        this.shopMode = true;
        this.choosing = true;
        this.picked = null;
        this.selected = 0;
        this.scrollOffSet = 0;
        refreshChoices();
    }

    public void setHeader(String header)
    {
        this.header = header;
        refreshChoices();
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isChoosing()
    {
        return choosing;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (!open || lines == null || lineIndex >= lines.length) return;

        String currentLine = lines[lineIndex];

        if (visibleChars < currentLine.length()) {
            charTimer += delta;
            soundTimer += delta;
            if (charTimer >= 0.03f) {
                visibleChars++;
                charTimer = 0;
                label.setText(currentLine.substring(0, visibleChars));
            }
            voiced = !SettingdDialog.prefs.getString("voice").equals("...");
            if (!voiced && soundTimer >= 0.05f) {
                audioManager.playSound(AudioManager.TYPE.DIALOG, AudioManager.OPT.ONCE,0.3f);
                soundTimer = 0f;
            }
        }
    }
}
