package io.github.zuher5.ytrust;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;

// Sumber nilai: docs/design/DESIGN_SYSTEM.md §1/§3/§5. Satu-satunya file
// yang boleh berisi literal warna di sisi Java (AGENTS.md aturan keras 1).
final class Theme {
    private Theme() {}

    static final int BG             = 0xFF222222;
    static final int CARD           = 0xFF313131;
    static final int CARD_CONTRAST  = 0xFF474747;
    static final int DIALOG         = 0xFF424242;
    static final int SEPARATOR      = 0x0AFFFFFF;
    static final int SELECTED       = 0x2AFFFFFF;
    static final int BORDER         = 0x33FFFFFF;
    static final int OVERLAY        = 0x64000000;
    static final int ACCENT         = 0xFFFF5252;
    static final int ACCENT_DIM     = 0xFF992722;
    static final int TEXT           = 0xFFFFFFFF;
    static final int TEXT_2         = 0xFFC9CACB;
    static final int TEXT_3         = 0xFF9E9E9E;
    static final int DURATION_BG    = 0xAA000000;
    static final int DURATION_TEXT  = 0xEEFFFFFF;
    static final int LIVE_BG        = 0xC8E53935;
    static final int SPONSOR        = 0xFFE7A33E;
    static final int INTRO          = 0xFF00D400;
    static final int SELFPROMO      = 0xFFFFFF00;

    // Latar stage video (hitam murni, di luar tabel token §1)
    static final int STAGE_BG       = 0xFF000000;
    // Track seekbar: putih 30% (mockup overlay player)
    static final int SEEK_TRACK     = 0x4DFFFFFF;
    // Switch SettingRow (DESIGN_SYSTEM §5)
    static final int SWITCH_TRACK_OFF = 0xFF6E6E6E;
    static final int SWITCH_THUMB_OFF = 0xFFBDBDBD;

    static final int RADIUS_DP       = 2;
    static final int RADIUS_SHEET_DP = 12;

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
