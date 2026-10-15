package io.github.huxc573.losenhance;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;

/* JADX INFO: loaded from: classes.dex */
final class Ui {
    static final int ACCENT = -8530948;
    static final int CARD = -14999513;
    static final int DANGER = -38037;
    static final int TXT = -1512723;
    static final int TXT_DIM = -6643546;

    private Ui() {
    }

    static int dp(Context context, float f) {
        return (int) (TypedValue.applyDimension(1, f, context.getResources().getDisplayMetrics()) + 0.5f);
    }

    static void paint(Button button, int i) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(0);
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(button.getContext(), 8.0f));
        button.setBackground(gradientDrawable);
        button.setBackgroundTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_pressed}, new int[0]}, new int[]{darken(i), i}));
    }

    static void compact(Button button, float f, int i, int i2) {
        Context context = button.getContext();
        button.setTextSize(f);
        button.setPadding(dp(context, 8.0f), dp(context, 3.0f), dp(context, 8.0f), dp(context, 3.0f));
        float f2 = i;
        button.setMinimumWidth(dp(context, f2));
        float f3 = i2;
        button.setMinimumHeight(dp(context, f3));
        button.setMinWidth(dp(context, f2));
        button.setMinHeight(dp(context, f3));
    }

    static void styleInput(EditText editText) {
        editText.setTextSize(14.0f);
        editText.setTextColor(TXT);
        editText.setHintTextColor(TXT_DIM);
    }

    static void tintControls(View view) {
        if (view instanceof EditText) {
            styleInput((EditText) view);
        }
        if (view instanceof CompoundButton) {
            ((CompoundButton) view).setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[0]}, new int[]{ACCENT, TXT_DIM}));
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                tintControls(viewGroup.getChildAt(i));
            }
        }
    }

    static void makeDialogDark(Dialog dialog, View view) {
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
        }
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(0);
        gradientDrawable.setColor(CARD);
        gradientDrawable.setCornerRadius(dp(dialog.getContext(), 14.0f));
        view.setBackground(gradientDrawable);
    }

    private static int darken(int i) {
        return Color.argb(Color.alpha(i), (int) (Color.red(i) * 0.78f), (int) (Color.green(i) * 0.78f), (int) (Color.blue(i) * 0.78f));
    }
}
