package com.kitswiki.gquest.hud.mainMenu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.I18NBundle;
import com.kitswiki.gquest.GameSession;
import com.kitswiki.gquest.hud.utils.HudUtils;

public class SettingdDialog extends Dialog {

    public static Preferences prefs = Gdx.app.getPreferences("KitsWiki Settings-GQuest");
    private int volume = 50;
    private int volumeM = 50;

    public SettingdDialog(String title, Skin skin, I18NBundle bundle, MainMenuBuilder builder) {
        super(title,createStyle(skin));

        setModal(true);
        setMovable(false);
        setResizable(false);
        getTitleLabel().setAlignment(Align.center);
        getTitleTable().padTop(20);
        getContentTable().pad(20);
        getButtonTable().padBottom(15);
        TextButton closeButton = new TextButton(bundle.get("close"),skin);
        closeButton.pad(7);

        TextButton applyButton = new TextButton(bundle.get("apply"),skin);
        applyButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                prefs.putInteger("vol",volume);
                prefs.putInteger("mus",volumeM);
                prefs.flush();
            }
        });
        applyButton.pad(7);
        HudUtils.addButtonSounds(builder.getGameSession().getAudioManager(),closeButton,applyButton);
        button(closeButton);
        button(applyButton);
        key(Input.Keys.ESCAPE, null);

        volume = returnLastVol();
        volumeM = returnLastVolM();
        setDialog(skin,builder);
    }

    private void setDialog(Skin skin,MainMenuBuilder builder)
    {
        SelectBox<String> selectBox = createSelectBoxLang(skin, builder);
        SelectBox<String> voiceBox = createSelectBoxVoice(skin);

        Slider slider = createSlider(skin);
        Slider sliderM = createSlider(skin);

        Table content = getContentTable();

        Table lanTable = new Table();
        lanTable.add(new Label(builder.getGameSession().getBundle().get("lang"), skin)).left().padRight(20);
        lanTable.add(selectBox).row();
        lanTable.add(new Label(builder.getGameSession().getBundle().get("dub"), skin)).left().padRight(20);
        lanTable.add(voiceBox);

        Table soundTable = new Table();
        Label valueLabel = new Label(String.valueOf(returnLastVol()),skin);
        Label valueLabelM = new Label(String.valueOf(returnLastVolM()),skin);

        slider.setValue(returnLastVol());
        slider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int value = (int)slider.getValue();
                valueLabel.setText(value);
                volume = value;
            }
        });
        soundTable.add(new Label(builder.getGameSession().getBundle().get("sound"),skin)).left().padRight(20);
        soundTable.add(slider).width(200);
        soundTable.add(valueLabel).width(50).padLeft(5);

        sliderM.setValue(returnLastVolM());
        sliderM.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int value = (int)sliderM.getValue();
                valueLabelM.setText(value);
                volumeM = value;
            }
        });
        HudUtils.addButtonSounds(builder.getGameSession().getAudioManager(),selectBox);

        soundTable.add(new Label(builder.getGameSession().getBundle().get("music"),skin)).left().padRight(20);
        soundTable.add(sliderM).width(200);
        soundTable.add(valueLabelM).width(50).padLeft(5);

        content.add(lanTable).pad(15).row();
        content.add(soundTable).pad(15).row();

        TextButton controlsButton = new TextButton(builder.getGameSession().getBundle().get("controls"), skin);
        controlsButton.pad(7);
        controlsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showControlsDialog(skin, builder);
            }
        });
        HudUtils.addButtonSounds(builder.getGameSession().getAudioManager(), controlsButton);
        content.add(controlsButton).pad(15);

    }

    public static SelectBox<String> createSelectBoxVoice(Skin skin)
    {
        SelectBox<String> selectBox = new SelectBox<>(skin);
        selectBox.setItems("...","Azərbaycanca");
        selectBox.setSelected(returnLastVoice());
        selectBox.getStyle().background.setLeftWidth(10);

        selectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String selected = selectBox.getSelected();
                switch (selected)
                {
                    case "Azərbaycanca" -> {
                        prefs.putString("voice","az");
                        prefs.flush();
                    }
                    case "..." -> {
                        prefs.putString("voice","...");
                        prefs.flush();
                    }
                }
            }
        });
        return selectBox;
    }

    private static SelectBox<String> createSelectBoxLang(Skin skin, MainMenuBuilder builder)
    {
        SelectBox<String> selectBox = new SelectBox<>(skin);
        selectBox.setItems("Türkçe","English","Azərbaycanca");
        selectBox.setSelected(returnLastLang());
        selectBox.getStyle().background.setLeftWidth(10);


        selectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String selected = selectBox.getSelected();
                switch (selected)
                {
                    case "Türkçe" -> {
                        builder.getGameSession().setLanguage(GameSession.LANGS.TR);
                        prefs.putString("lang","tr");
                        prefs.flush();
                        builder.buildUI();
                    }
                    case "Azərbaycanca" -> {
                        builder.getGameSession().setLanguage(GameSession.LANGS.AZ);
                        prefs.putString("lang","az");
                        prefs.flush();
                        builder.buildUI();
                    }
                    default-> {
                        builder.getGameSession().setLanguage(GameSession.LANGS.EN);
                        prefs.putString("lang","en");
                        prefs.flush();
                        builder.buildUI();
                    }
                }
            }
        });
        return selectBox;
    }

    private int returnLastVol()
    {
        return prefs.getInteger("vol");
    }

    private int returnLastVolM()
    {
        return prefs.getInteger("mus");
    }

    private static String returnLastLang()
    {
        switch (prefs.getString("lang"))
        {
            case "tr" -> {
                return "Türkçe";
            }
            case "az" -> {
                return "Azərbaycanca";
            }
            default -> {
                return "English";
            }
        }
    }

    private static String returnLastVoice()
    {
        switch (prefs.getString("voice"))
        {
            case "az" -> {
                return "Azərbaycanca";
            }
            default -> {
                return "...";
            }
        }
    }

    private void showControlsDialog(Skin skin, MainMenuBuilder builder) {
        I18NBundle bundle = builder.getGameSession().getBundle();

        Dialog controls = new Dialog(bundle.get("controls"), skin);
        controls.setModal(true);
        controls.setMovable(false);
        controls.setResizable(false);
        controls.getTitleLabel().setAlignment(Align.center);
        controls.getTitleTable().padTop(25);
        controls.getButtonTable().padBottom(15);

        Table content = controls.getContentTable();
        content.pad(20);
        content.add(new Label(bundle.get("movement"), skin)).left().padRight(40);
        content.add(new Label("WASD", skin)).right().row();
        content.add(new Label(bundle.get("interact"), skin)).left().padRight(40).padTop(10);
        content.add(new Label("E", skin)).right().padTop(10);

        TextButton closeButton = new TextButton(bundle.get("close"), skin);
        closeButton.pad(7);
        HudUtils.addButtonSounds(builder.getGameSession().getAudioManager(), closeButton);
        controls.button(closeButton);
        controls.key(Input.Keys.ESCAPE, null);

        controls.show(getStage());
    }

    private static Window.WindowStyle createStyle(Skin skin) {
        Window.WindowStyle style = new Window.WindowStyle(skin.get(Window.WindowStyle.class));
        style.stageBackground = skin.newDrawable("white", 0f, 0f, 0f, 0.6f);
        return style;
    }

    private static Slider createSlider(Skin skin) {
        Slider.SliderStyle style = new Slider.SliderStyle(
            skin.get("default-horizontal", Slider.SliderStyle.class));

        if (style.background != null) {
            // skin'deki ortak drawable'ı bozmamak için kopyasını alıyoruz
            Drawable bg = skin.newDrawable(style.background);
            if (bg instanceof BaseDrawable) {
                ((BaseDrawable) bg).setLeftWidth(0);
                ((BaseDrawable) bg).setRightWidth(0);
            }
            style.background = bg;
        }
        return new Slider(0f, 100f, 1f, false, style);
    }
}
