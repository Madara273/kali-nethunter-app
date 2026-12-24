package com.offsec.nethunter.utils;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.annotation.StyleRes;

import com.offsec.nethunter.BuildConfig;
import com.offsec.nethunter.R;

public enum NHTheme {
    NETHUNTER("nethunter", R.string.nh_theme_default, R.color.home_nh_accent, 0),
    GRAPHITE("graphite", R.string.nh_theme_graphite, R.color.nh_theme_graphite_accent, R.style.ThemeOverlay_NHTheme_Graphite),
    OCEAN("ocean", R.string.nh_theme_ocean, R.color.nh_theme_ocean_accent, R.style.ThemeOverlay_NHTheme_Ocean),
    FOREST("forest", R.string.nh_theme_forest, R.color.nh_theme_forest_accent, R.style.ThemeOverlay_NHTheme_Forest),
    SAND("sand", R.string.nh_theme_sand, R.color.nh_theme_sand_accent, R.style.ThemeOverlay_NHTheme_Sand);

    private static final String PREFERENCE = "nh_theme";

    private final String key;
    @StringRes public final int name;
    @ColorRes public final int swatch;
    @StyleRes private final int overlay;

    NHTheme(String key, @StringRes int name, @ColorRes int swatch, @StyleRes int overlay) {
        this.key = key;
        this.name = name;
        this.swatch = swatch;
        this.overlay = overlay;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(BuildConfig.APPLICATION_ID, Context.MODE_PRIVATE);
    }

    public static NHTheme selected(Context context) {
        String saved = preferences(context).getString(PREFERENCE, NETHUNTER.key);
        for (NHTheme theme : values()) {
            if (theme.key.equals(saved)) return theme;
        }
        return NETHUNTER;
    }

    public void save(Context context) {
        preferences(context).edit().putString(PREFERENCE, key).apply();
    }

    public static void applyTo(Activity activity) {
        NHTheme theme = selected(activity);
        if (theme.overlay != 0) activity.getTheme().applyStyle(theme.overlay, true);
    }
}
