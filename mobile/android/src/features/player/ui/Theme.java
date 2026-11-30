package io.github.zuher5.ytrust;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;

final class Theme {
    private Theme() {}

    static final int BG = 0xFF151619;
    static final int SURFACE = 0xFF1F2026;
    static final int SURFACE_PRESSED = 0xFF2C2D35;
    static final int SURFACE_SELECTED = 0xFF2A1D22;
    static final int ACCENT = 0xFFF36B82;
    static final int ACCENT_STRONG = 0xFFC8203C;
    static final int TEXT = 0xFFF6F6FA;
    static final int TEXT_2 = 0xFFC3C2CE;
    static final int TEXT_3 = 0xFF9294A0;
    static final int DANGER = 0xFFFF9CAC;
    static final int BORDER = 0xFF2C2D35;
    static final int BADGE_BG = 0xDE151619;
    static final int STAGE_BG = 0xFF000000;
    static final int OVERLAY_SCRIM = 0x99000000;
    static final int WHITE = 0xFFFFFFFF;
    static final int SPONSOR_MARKER = 0xFFE7A33E;
    static final int SPONSOR_SKIPPED = 0xFF36CE78;
    static final int SEEK_TRACK = 0x55C3C2CE;

    static final int RADIUS_S_DP = 6;
    static final int RADIUS_M_DP = 10;
    static final int RADIUS_L_DP = 14;
    static final int RADIUS_PILL_DP = 18;

    static int dp(Activity activity, int value) {
        return Math.round(activity.getResources().getDisplayMetrics().density * value);
    }

    static GradientDrawable rounded(Activity activity, int fillColor, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(activity, radiusDp));
        return drawable;
    }

    static GradientDrawable roundedOutlined(Activity activity, int fillColor, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable drawable = rounded(activity, fillColor, radiusDp);
        drawable.setStroke(dp(activity, strokeDp), strokeColor);
        return drawable;
    }
}
