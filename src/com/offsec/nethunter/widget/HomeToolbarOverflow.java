package com.offsec.nethunter.widget;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.view.menu.MenuItemImpl;
import androidx.appcompat.widget.ActionMenuView;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;
import com.offsec.nethunter.R;

import java.util.List;

public final class HomeToolbarOverflow {
    private HomeToolbarOverflow() {}

    public static void bind(AppCompatActivity activity) {
        View actionBar = activity.findViewById(androidx.appcompat.R.id.action_bar);
        if (!(actionBar instanceof Toolbar)) return;

        Toolbar toolbar = (Toolbar) actionBar;
        for (int i = 0; i < toolbar.getChildCount(); i++) {
            if (toolbar.getChildAt(i) instanceof ActionMenuView) {
                bindButton(activity, (ActionMenuView) toolbar.getChildAt(i));
                return;
            }
        }
    }

    private static void bindButton(AppCompatActivity activity, ActionMenuView actionMenu) {
        for (int i = 0; i < actionMenu.getChildCount(); i++) {
            View child = actionMenu.getChildAt(i);
            ActionMenuView.LayoutParams params = (ActionMenuView.LayoutParams) child.getLayoutParams();
            if (params.isOverflowButton) {
                actionMenu.setOverflowIcon(AppCompatResources.getDrawable(activity, R.drawable.ic_home_more));
                // The stock touch listener can open the popup before a click on the button.
                child.setOnTouchListener(null);
                child.setOnClickListener(v -> show(activity, actionMenu.peekMenu()));
                return;
            }
        }
    }

    private static void show(AppCompatActivity activity, MenuBuilder menu) {
        if (menu == null || activity.isFinishing() || activity.isDestroyed()) return;
        List<MenuItemImpl> items = menu.getNonActionItems();
        if (items.isEmpty()) return;

        BottomSheetDialog dialog = new BottomSheetDialog(activity, R.style.ThemeOverlay_Home_BottomSheet);
        dialog.setTitle(R.string.home_toolbar_more_options);
        dialog.setContentView(R.layout.home_options_bottomsheet);
        TextView title = dialog.findViewById(R.id.home_options_title);
        title.setText(R.string.home_toolbar_more_options);
        ViewGroup actions = dialog.findViewById(R.id.home_options_actions);
        LayoutInflater inflater = dialog.getLayoutInflater();
        for (MenuItemImpl item : items) {
            MaterialButton row = (MaterialButton) inflater.inflate(R.layout.home_toolbar_overflow_action, actions, false);
            row.setText(item.getTitle());
            row.setContentDescription(item.getContentDescription());
            row.setEnabled(item.isEnabled());
            row.setCheckable(item.isCheckable());
            row.setChecked(item.isChecked());

            Drawable icon = item.getIcon();
            if (item.isCheckable()) {
                row.setIconResource(item.isChecked() ? R.drawable.ic_home_choice_check : 0);
                row.setIconTint(ColorStateList.valueOf(MaterialColors.getColor(row, R.attr.nhAccent)));
            } else if (icon != null && icon.getConstantState() != null) {
                row.setIcon(icon.getConstantState().newDrawable(activity.getResources()).mutate());
            }
            if (row.getIcon() != null) {
                // Reserve equal space on both sides so the end icon cannot shift the label.
                int iconSpace = row.getIconSize() + row.getIconPadding();
                row.setPaddingRelative(row.getPaddingStart() + iconSpace, row.getPaddingTop(),
                        row.getPaddingEnd(), row.getPaddingBottom());
            }

            row.setOnClickListener(v -> {
                dialog.dismiss();
                menu.performItemAction(item, 0);
            });
            actions.addView(row);
        }
        dialog.show();
    }
}
