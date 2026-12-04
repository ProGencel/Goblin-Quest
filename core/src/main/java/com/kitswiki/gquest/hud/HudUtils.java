package com.kitswiki.gquest.hud.utils;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kitswiki.gquest.managers.AudioManager;

public final class HudUtils {

    private HudUtils() {}

    public static void addHoverSound(AudioManager audioManager, Actor... actors) {
        for (Actor actor : actors) {
            actor.addListener(new InputListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    if (pointer == -1 &&
                        (fromActor == null || !fromActor.isDescendantOf(actor))) {

                        audioManager.playSound(AudioManager.TYPE.HOVER, AudioManager.OPT.ONCE, 1);
                    }
                }
            });
        }
    }

    public static void addClickSound(AudioManager audioManager, Actor... actors) {
        for (Actor actor : actors) {
            actor.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    audioManager.playSound(AudioManager.TYPE.CLICK, AudioManager.OPT.ONCE, 1);
                }
            });
        }
    }

    public static void addButtonSounds(AudioManager audioManager, Actor... actors) {
        addHoverSound(audioManager, actors);
        addClickSound(audioManager, actors);
    }
}
