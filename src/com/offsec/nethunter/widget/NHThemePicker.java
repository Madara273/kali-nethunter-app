package com.offsec.nethunter.widget;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.offsec.nethunter.R;
import com.offsec.nethunter.utils.NHTheme;

public final class NHThemePicker {
    private NHThemePicker() {}

    public static void show(Activity activity) {
        NHTheme selected = NHTheme.selected(activity);
        BottomSheetDialog dialog = new BottomSheetDialog(activity, R.style.ThemeOverlay_Home_BottomSheet);
        dialog.setTitle(R.string.nh_theme_title);
        dialog.setContentView(R.layout.home_options_bottomsheet);
        TextView title = dialog.findViewById(R.id.home_options_title);
        title.setText(R.string.nh_theme_title);
        ViewGroup actions = dialog.findViewById(R.id.home_options_actions);
        LayoutInflater inflater = dialog.getLayoutInflater();

        for (NHTheme theme : NHTheme.values()) {
            View row = inflater.inflate(R.layout.nh_theme_option, actions, false);
            MaterialButton button = row.findViewById(R.id.nh_theme_option_button);
            button.setText(theme.name);
            button.setCheckable(true);
            button.setChecked(theme == selected);

            GradientDrawable swatch = new GradientDrawable();
            swatch.setShape(GradientDrawable.OVAL);
            swatch.setColor(ContextCompat.getColor(activity, theme.swatch));
            row.findViewById(R.id.nh_theme_option_swatch).setBackground(swatch);
            row.findViewById(R.id.nh_theme_option_check).setVisibility(theme == selected ? View.VISIBLE : View.INVISIBLE);

            button.setOnClickListener(view -> {
                dialog.dismiss();
                if (theme != selected) {
                    theme.save(activity);
                    activity.recreate();
                }
            });
            actions.addView(row);
        }
        dialog.show();
    }
}
