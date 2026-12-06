package com.kitswiki.gquest.utils;


import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;

public class AssetUtils {

    public static <T> void loadFolder(AssetManager manager, String folder, String extension, Class<T> type) {

        String[] paths = Gdx.files.internal("assets.txt").readString("UTF-8").split("\\R");

        for (String path : paths) {
            path = path.trim();

            if (path.startsWith(folder + "/") && path.endsWith("." + extension)) {

                manager.load(path, type);
            }
        }
    }
}
