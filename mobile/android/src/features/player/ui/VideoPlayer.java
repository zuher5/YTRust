package io.github.zuher5.ytrust;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.app.PictureInPictureParams;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Rational;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.reflect.Constructor;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class VideoPlayer {
    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final int WATCHED = 0;
    private static final int SAVE = 1;
    private static final int CHANNEL = 2;
    private static final int CLOSED = 3;
    private static final int MORE = 4;
    private static final int PREF_AUDIO = 5;
    private static final int PREF_QUALITY = 6;
    private static final int PREF_SPEED = 7;
    private static final int PREF_CAPTIONS = 8;
    private static final int MINIMIZED = 9;
    private static final int MINI_STATE = 10;

    private static final int[] QUALITY_STEPS = {0, 1080, 720, 480, 360};
    private static final float[] SPEED_STEPS = {0.5f, 1.0f, 1.25f, 1.5f, 2.0f};
    private static final int COMMENTS_PAGE_SIZE = 10;

    private static final String CONTROLS = String.join("",
        "<style>#segments,#skip-note{position:absolute;pointer-events:none}#segments{height:3px;",
        "bottom:0;left:0;right:0}#segments span{position:absolute;height:100%;background:#e7a33e}",
        "#segments .skip{background:#36ce78}#skip-note{top:8px;right:8px;padding:5px 8px;",
        "border-radius:5px;background:#151619de;color:#fff;font:13px sans-serif}</style>",
        "<div id='segments' hidden></div><div id='skip-note' hidden aria-live='polite'></div>",
        "<script>",
        "const frame=document.getElementById('yt-player'), bar=document.getElementById('segments');",
        "const notice=document.getElementById('skip-note');",
        "let player, segments=[], skipped=new Set(), markersDrawn=false, noteTimer;",
        "window.onYouTubeIframeAPIReady=()=>{player=new YT.Player('yt-player');};",
        "window.streamTubeSetSegments=(id,list)=>{if(frame.dataset.video!==id)return;",
        "segments=list; markersDrawn=false;};",
        "window.streamTubeState=()=>{if(!player||typeof player.getCurrentTime!=='function')return null;",
        "return [player.getCurrentTime(),player.getDuration(),player.getPlayerState()];};",
        "window.streamTubeControl=(action,value)=>{const state=window.streamTubeState();if(!state)return;",
        "if(action==='play'){if(state[2]===1||state[2]===3)player.pauseVideo();else player.playVideo();return;}",
        "const time=action==='seek'?value:state[0]+value;",
        "if(Number.isFinite(time)&&state[1]>0)player.seekTo(Math.max(0,Math.min(state[1],time)),true);};",
        "setInterval(()=>{if(!player||typeof player.getCurrentTime!=='function')return;",
        "const duration=player.getDuration();if(!Number.isFinite(duration)||duration<=0)return;",
        "if(!markersDrawn){bar.textContent='';",
        "for(const s of segments){if(s.start>=duration)continue;",
        "const marker=document.createElement('span');marker.className=s.auto_skip?'skip':'';",
        "marker.style.left=(s.start/duration*100)+'%';",
        "marker.style.width=Math.max(0.15,(Math.min(s.end,duration)-s.start)/duration*100)+'%';",
        "bar.appendChild(marker);}bar.hidden=!segments.length;markersDrawn=true;}",
        "if(player.getPlayerState()!==1)return;const now=player.getCurrentTime();",
        "const index=segments.findIndex((s,i)=>s.auto_skip&&!skipped.has(i)&&",
        "s.end<duration&&now>=s.start&&now<s.end-0.15);if(index<0)return;",
        "skipped.add(index);player.seekTo(segments[index].end,true);",
        "notice.textContent='SponsorBlock';notice.hidden=false;clearTimeout(noteTimer);",
        "noteTimer=setTimeout(()=>{notice.hidden=true;},2200);",
        "},220);",
        "</script><script src='https://www.youtube.com/iframe_api'></script>"
    );
    private static Player active;

    private VideoPlayer() {}

    public static void open(Activity activity, int session, String items, int first,
                            String language, String messages, boolean shorts, boolean more,
                            String prefsJson) {
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                event(session, CLOSED, "");
                return;
            }
            JSONObject labels = new JSONObject();
            JSONObject prefs = new JSONObject();
            try {
                labels = new JSONObject(messages);
                if (prefsJson != null && !prefsJson.isEmpty()) {
                    prefs = new JSONObject(prefsJson);
                }
                List<Track> queue = decode(items);
                if (first < 0 || first >= queue.size()) {
                    event(session, CLOSED, "");
                    return;
                }
                if (active != null) {
                    active.forceClose();
                }
                active = new Player(activity, session, queue, first, language, labels, shorts, more, prefs);
                active.show();
            } catch (RuntimeException | JSONException failure) {
                event(session, CLOSED, "");
                Toast.makeText(activity, labels.optString("Player unavailable", "Player unavailable"),
                    Toast.LENGTH_SHORT).show();
            }
        });
    }

    public static void append(Activity activity, int session, String items, boolean more, boolean failed) {
        activity.runOnUiThread(() -> {
            Player player = active;
            if (player == null || session != player.session) {
                return;
            }
            try {
                player.append(decode(items), more, failed);
            } catch (JSONException failure) {
                player.append(new ArrayList<>(), more, true);
            }
        });
    }

    public static void updateSaved(Activity activity, int session, String id, boolean saved) {
        activity.runOnUiThread(() -> {
            if (active != null && session == active.session) {
                for (Track track : active.queue) {
                    if (track.id.equals(id)) {
                        track.saved = saved;
                        break;
                    }
                }
                active.updateButtons();
            }
        });
    }

    public static void describe(Activity activity, int session, String id, String description) {
        activity.runOnUiThread(() -> {
            if (active != null && session == active.session && active.track().id.equals(id)) {
                active.description.setText(description);
                active.description.setVisibility(description.isEmpty() ? View.GONE : View.VISIBLE);
            }
        });
    }

    public static void setExtras(Activity activity, int session, String id, String packet) {
        activity.runOnUiThread(() -> {
            Player player = active;
            if (player == null || session != player.session || !player.track().id.equals(id)) {
                return;
            }
            try {
                player.extras(new JSONObject(packet));
            } catch (JSONException invalid) {
                // Optional extras never block playback.
            }
        });
    }

    public static void setStream(Activity activity, int session, String id, String packet) {
        activity.runOnUiThread(() -> {
            Player player = active;
            if (player == null || session != player.session || !player.track().id.equals(id)) {
                return;
            }
            try {
                player.applyResolvedStream(id, new JSONObject(packet));
            } catch (JSONException invalid) {
                player.startWebFallback(id);
            }
        });
    }

    public static void setComments(Activity activity, int session, String id, String packet) {
        activity.runOnUiThread(() -> {
            Player player = active;
            if (player == null || session != player.session || !player.track().id.equals(id)) {
                return;
            }
            try {
                player.applyComments(new JSONArray(packet));
            } catch (JSONException invalid) {
                // Ignore malformed comments.
            }
        });
    }

    public static void restore(Activity activity, int session) {
        activity.runOnUiThread(() -> {
            Player player = active;
            if (player != null && session == player.session) {
                player.restoreFromMini();
            }
        });
    }

    public static void togglePlay(Activity activity, int session) {
        activity.runOnUiThread(() -> {
            Player player = active;
            if (player != null && session == player.session) {
                player.togglePlayPause();
            }
        });
    }

    public static void close(Activity activity, int session) {
        activity.runOnUiThread(() -> {
            Player player = active;
            if (player != null && session == player.session) {
                player.forceClose();
            }
        });
    }

    private static List<Track> decode(String items) throws JSONException {
        JSONArray decoded = new JSONArray(items);
        List<Track> tracks = new ArrayList<>(decoded.length());
        for (int i = 0; i < decoded.length(); i++) {
            Track track = new Track(decoded.getJSONObject(i));
            if (!VIDEO_ID.matcher(track.id).matches()) {
                throw new JSONException("Invalid video identifier");
            }
            tracks.add(track);
        }
        return tracks;
    }

    private static final class Track {
        final String id;
        final String title;
        final String channel;
        final boolean channelLink;
        boolean saved;

        Track(JSONObject item) throws JSONException {
            id = item.getString("id");
            title = item.getString("title");
            channel = item.getString("channel");
            channelLink = item.getBoolean("channel_link");
            saved = item.getBoolean("saved");
        }
    }

    private static final class Player implements Application.ActivityLifecycleCallbacks {
        final Activity activity;
        final int session;
        final List<Track> queue;
        final String language;
        final JSONObject labels;
        final boolean shorts;
        final FrameLayout frame;
        final LinearLayout screen;
        final LinearLayout toolbar;
        final FrameLayout stage;
        final LinearLayout stageOverlay;
        final TextView overlayTitle;
        final ImageButton overlayPlay;
        final SeekBar overlaySeek;
        final TextView overlayTime;
        final ImageButton overlayExpand;
        final TextView seekPulse;
        final TextView shortsCounter;
        final TextView skipBadge;
        final ProgressBar loadingSpinner;
        final Dialog dialog;
        final WebView web;
        final StreamEngine engine;
        final PlayerChrome chrome;
        final TextView title;
        final TextView description;
        final TextView dislikes;
        final LinearLayout chaptersSection;
        final LinearLayout chaptersRow;
        final LinearLayout commentsContainer;
        final Button channel;
        final ActionChip saveChip;
        final ActionChip audioChip;
        final ActionChip captionsChip;
        final Button qualityButton;
        final Button speedButton;
        final ImageButton previous;
        final ImageButton next;
        final ScrollView details;
        final Transport transport;
        final int defaultVideoHeight;
        final int maxCompactHeight;
        final Handler uiHandler = new Handler(Looper.getMainLooper());
        final Runnable hideSkipBadge;
        final Runnable hideSeekPulse;
        final Runnable hideOverlayTask;

        int index;
        boolean more;
        boolean loading;
        boolean usingNative;
        boolean playingNow;
        boolean minimized;
        boolean audioOnly;
        int preferredQuality;
        float speed;
        boolean captionsEnabled;
        double durationSecs;
        double currentSecs;
        boolean overlayVisible;
        boolean overlayDragging;
        JSONArray segments;
        final Set<Integer> skippedSegments = new HashSet<>();
        JSONArray allComments;
        int shownCommentsCount;
        boolean expanded;
        int compactUi;

        Player(Activity activity, int session, List<Track> queue, int first,
               String language, JSONObject labels, boolean shorts, boolean more, JSONObject prefs) {
            this.activity = activity;
            this.session = session;
            this.queue = queue;
            this.index = first;
            this.language = language;
            this.labels = labels;
            this.shorts = shorts;
            this.more = more;
            this.audioOnly = prefs.optBoolean("audio_only", false);
            this.preferredQuality = prefs.optInt("quality", 720);
            this.speed = (float) prefs.optDouble("speed", 1.0);
            this.captionsEnabled = prefs.optBoolean("captions", false);

            frame = new FrameLayout(activity);
            frame.setBackgroundColor(Theme.STAGE_BG);
            screen = new LinearLayout(activity);
            screen.setOrientation(LinearLayout.VERTICAL);
            screen.setBackgroundColor(Theme.BG);
            frame.addView(screen, new FrameLayout.LayoutParams(-1, -1));
            frame.setOnApplyWindowInsetsListener((view, insets) -> {
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    screen.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                } else {
                    screen.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
                }
                return insets;
            });

            chrome = new PlayerChrome(frame, screen);
            dialog = new Dialog(activity, android.R.style.Theme_Material_NoActionBar) {
                @Override public void onBackPressed() {
                    if (chrome.hideFullscreen() || exitExpanded()) {
                        return;
                    }
                    if (!shorts) {
                        minimize();
                    } else {
                        forceClose();
                    }
                }
            };

            toolbar = new LinearLayout(activity);
            toolbar.setPadding(Theme.dp(activity, 8), 0, Theme.dp(activity, 8), 0);
            toolbar.setGravity(Gravity.CENTER_VERTICAL);
            ImageButton minimizeBtn = iconAction(activity,
                shorts ? VectorIcon.Kind.BACK : VectorIcon.Kind.MINIMIZE,
                text(shorts ? "Back" : "Minimize"),
                Theme.TEXT);
            minimizeBtn.setOnClickListener(view -> {
                if (shorts) {
                    forceClose();
                } else {
                    minimize();
                }
            });
            toolbar.addView(minimizeBtn, new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44)));

            TextView label = label(shorts ? "Shorts" : text("Video"), 18, Theme.TEXT);
            label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            label.setPadding(Theme.dp(activity, 10), 0, 0, 0);
            label.setGravity(Gravity.CENTER_VERTICAL);
            toolbar.addView(label, new LinearLayout.LayoutParams(0, -1, 1));

            LinearLayout navigation = new LinearLayout(activity);
            navigation.setGravity(Gravity.CENTER_VERTICAL);
            previous = iconAction(activity, VectorIcon.Kind.PREVIOUS, text("Previous video"), Theme.TEXT);
            previous.setOnClickListener(v -> move(-1));
            next = iconAction(activity, VectorIcon.Kind.NEXT, text("Next video"), Theme.TEXT);
            next.setOnClickListener(v -> move(1));
            navigation.addView(previous, new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44)));
            navigation.addView(next, new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44)));

            if (!shorts) {
                ImageButton closeBtn = iconAction(activity, VectorIcon.Kind.CLOSE, text("Close player"), Theme.TEXT_2);
                closeBtn.setOnClickListener(v -> forceClose());
                navigation.addView(closeBtn, new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44)));
            }
            toolbar.addView(navigation, new LinearLayout.LayoutParams(-2, Theme.dp(activity, 44)));
            screen.addView(toolbar, new LinearLayout.LayoutParams(-1, Theme.dp(activity, 54)));

            stage = new FrameLayout(activity);
            stage.setBackgroundColor(Theme.STAGE_BG);

            web = new WebView(activity);
            setupWebView(web, this::applySegments);
            web.setWebChromeClient(chrome);
            web.setVisibility(View.GONE);

            engine = createNativeEngine(activity);
            if (engine != null) {
                stage.addView(engine.view(), new FrameLayout.LayoutParams(-1, -1));
            }
            stage.addView(web, new FrameLayout.LayoutParams(-1, -1));

            // Loading Spinner (P5)
            loadingSpinner = new ProgressBar(activity);
            loadingSpinner.setIndeterminate(true);
            loadingSpinner.setIndeterminateTintList(ColorStateList.valueOf(Theme.ACCENT));
            FrameLayout.LayoutParams spinParams = new FrameLayout.LayoutParams(Theme.dp(activity, 36), Theme.dp(activity, 36));
            spinParams.gravity = Gravity.CENTER;
            stage.addView(loadingSpinner, spinParams);

            // Stage tap / double-tap gesture overlay (P2)
            stageOverlay = new LinearLayout(activity);
            stageOverlay.setOrientation(LinearLayout.VERTICAL);
            stageOverlay.setBackgroundColor(Theme.OVERLAY_SCRIM);
            stageOverlay.setPadding(Theme.dp(activity, 12), Theme.dp(activity, 10), Theme.dp(activity, 12), Theme.dp(activity, 10));
            stageOverlay.setVisibility(View.GONE);

            LinearLayout overlayTop = new LinearLayout(activity);
            overlayTop.setGravity(Gravity.CENTER_VERTICAL);
            overlayTitle = label("", 14, Theme.WHITE);
            overlayTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            overlayTitle.setSingleLine(true);
            overlayTitle.setEllipsize(TextUtils.TruncateAt.END);
            overlayTop.addView(overlayTitle, new LinearLayout.LayoutParams(0, -2, 1));
            stageOverlay.addView(overlayTop, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout overlayCenter = new LinearLayout(activity);
            overlayCenter.setGravity(Gravity.CENTER);
            ImageButton ovBack10 = iconAction(activity, VectorIcon.Kind.BACK_10, text("Back 10 seconds"), Theme.WHITE);
            ovBack10.setBackground(Theme.rounded(activity, Theme.SURFACE, 22));
            ovBack10.setOnClickListener(v -> { seekBy(-10); scheduleOverlayHide(); });

            overlayPlay = iconAction(activity, VectorIcon.Kind.PLAY, text("Play"), Theme.WHITE);
            overlayPlay.setBackground(Theme.rounded(activity, Theme.ACCENT_STRONG, 28));
            overlayPlay.setOnClickListener(v -> { togglePlayPause(); scheduleOverlayHide(); });

            ImageButton ovFwd10 = iconAction(activity, VectorIcon.Kind.FORWARD_10, text("Forward 10 seconds"), Theme.WHITE);
            ovFwd10.setBackground(Theme.rounded(activity, Theme.SURFACE, 22));
            ovFwd10.setOnClickListener(v -> { seekBy(10); scheduleOverlayHide(); });

            LinearLayout.LayoutParams sideLp = new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44));
            LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(Theme.dp(activity, 56), Theme.dp(activity, 56));
            playLp.setMargins(Theme.dp(activity, 20), 0, Theme.dp(activity, 20), 0);
            overlayCenter.addView(ovBack10, sideLp);
            overlayCenter.addView(overlayPlay, playLp);
            overlayCenter.addView(ovFwd10, sideLp);
            stageOverlay.addView(overlayCenter, new LinearLayout.LayoutParams(-1, 0, 1));

            LinearLayout overlayBottom = new LinearLayout(activity);
            overlayBottom.setGravity(Gravity.CENTER_VERTICAL);
            overlaySeek = new SeekBar(activity);
            overlaySeek.setMax(1000);
            styleSeekBar(activity, overlaySeek);
            overlaySeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onStartTrackingTouch(SeekBar bar) {
                    overlayDragging = true;
                    uiHandler.removeCallbacks(hideOverlayTask);
                }
                @Override public void onStopTrackingTouch(SeekBar bar) {
                    overlayDragging = false;
                    if (durationSecs > 0) {
                        seekTo(durationSecs * bar.getProgress() / bar.getMax());
                    }
                    scheduleOverlayHide();
                }
                @Override public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                    if (user && durationSecs > 0) {
                        overlayTime.setText(formatTime((long) (durationSecs * progress / bar.getMax()))
                            + " / " + formatTime((long) durationSecs));
                    }
                }
            });
            overlayBottom.addView(overlaySeek, new LinearLayout.LayoutParams(0, Theme.dp(activity, 32), 1));
            overlayTime = label("0:00 / 0:00", 12, Theme.WHITE);
            overlayTime.setPadding(Theme.dp(activity, 8), 0, Theme.dp(activity, 4), 0);
            overlayBottom.addView(overlayTime, new LinearLayout.LayoutParams(-2, -2));
            overlayExpand = iconAction(activity, VectorIcon.Kind.FULLSCREEN, text("Fullscreen"), Theme.WHITE);
            overlayExpand.setOnClickListener(v -> { setExpanded(!expanded); scheduleOverlayHide(); });
            overlayBottom.addView(overlayExpand, new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44)));
            stageOverlay.addView(overlayBottom, new LinearLayout.LayoutParams(-1, -2));
            if (!shorts) {
                stage.addView(stageOverlay, new FrameLayout.LayoutParams(-1, -1));
            }

            // Double-tap seek feedback badge
            seekPulse = label("", 14, Theme.WHITE);
            seekPulse.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            seekPulse.setPadding(Theme.dp(activity, 12), Theme.dp(activity, 6), Theme.dp(activity, 12), Theme.dp(activity, 6));
            seekPulse.setBackground(Theme.rounded(activity, Theme.BADGE_BG, Theme.RADIUS_M_DP));
            seekPulse.setVisibility(View.GONE);
            FrameLayout.LayoutParams pulseLp = new FrameLayout.LayoutParams(-2, -2);
            pulseLp.gravity = Gravity.CENTER;
            stage.addView(seekPulse, pulseLp);

            // Shorts counter badge ("1 / 20")
            shortsCounter = label("", 12, Theme.WHITE);
            shortsCounter.setPadding(Theme.dp(activity, 8), Theme.dp(activity, 4), Theme.dp(activity, 8), Theme.dp(activity, 4));
            shortsCounter.setBackground(Theme.rounded(activity, Theme.BADGE_BG, Theme.RADIUS_S_DP));
            shortsCounter.setVisibility(View.GONE);
            FrameLayout.LayoutParams scLp = new FrameLayout.LayoutParams(-2, -2);
            scLp.gravity = Gravity.TOP | Gravity.START;
            scLp.topMargin = Theme.dp(activity, 8);
            scLp.leftMargin = Theme.dp(activity, 8);
            stage.addView(shortsCounter, scLp);

            // SponsorBlock skip badge
            skipBadge = label("SponsorBlock", 12, Theme.WHITE);
            skipBadge.setPadding(Theme.dp(activity, 8), Theme.dp(activity, 4), Theme.dp(activity, 8), Theme.dp(activity, 4));
            skipBadge.setBackground(Theme.rounded(activity, Theme.BADGE_BG, Theme.RADIUS_S_DP));
            skipBadge.setVisibility(View.GONE);
            FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(-2, -2);
            badgeParams.gravity = Gravity.TOP | Gravity.END;
            badgeParams.topMargin = Theme.dp(activity, 8);
            badgeParams.rightMargin = Theme.dp(activity, 8);
            stage.addView(skipBadge, badgeParams);

            hideSkipBadge = () -> skipBadge.setVisibility(View.GONE);
            hideSeekPulse = () -> seekPulse.setVisibility(View.GONE);
            hideOverlayTask = () -> setOverlayVisible(false);

            attachStageGestures();

            int width = activity.getResources().getDisplayMetrics().widthPixels;
            int height = activity.getResources().getDisplayMetrics().heightPixels;
            maxCompactHeight = height * 2 / 3;
            defaultVideoHeight = Math.min(width * 9 / 16, height / 2);
            if (shorts) {
                ShortsGesture pager = new ShortsGesture(activity, this::move, this::onShortsHold);
                pager.addView(stage, new FrameLayout.LayoutParams(-1, -1));
                screen.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));
            } else {
                screen.addView(stage, new LinearLayout.LayoutParams(-1, defaultVideoHeight));
            }

            transport = shorts ? null : new Transport(this);
            if (transport != null) {
                screen.addView(transport, new LinearLayout.LayoutParams(-1, -2));
                qualityButton = transport.qualityButton;
                speedButton = transport.speedButton;
            } else {
                qualityButton = null;
                speedButton = null;
            }

            details = new ScrollView(activity);
            details.setFillViewport(false);
            LinearLayout metadata = new LinearLayout(activity);
            metadata.setOrientation(LinearLayout.VERTICAL);
            metadata.setPadding(Theme.dp(activity, 14), Theme.dp(activity, 10), Theme.dp(activity, 14), Theme.dp(activity, 18));
            details.addView(metadata, new ScrollView.LayoutParams(-1, -2));
            screen.addView(details, shorts
                ? new LinearLayout.LayoutParams(-1, -2)
                : new LinearLayout.LayoutParams(-1, 0, 1));

            title = label("", 17, Theme.TEXT);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            title.setMaxLines(shorts ? 2 : 4);
            title.setEllipsize(TextUtils.TruncateAt.END);
            metadata.addView(title, new LinearLayout.LayoutParams(-1, -2));

            channel = pillAction(activity, "");
            channel.setOnClickListener(view -> {
                event(session, CHANNEL, track().id);
                if (shorts) {
                    forceClose();
                } else {
                    minimize();
                }
            });
            LinearLayout.LayoutParams channelParams = new LinearLayout.LayoutParams(-2, Theme.dp(activity, 44));
            channelParams.topMargin = Theme.dp(activity, 8);
            metadata.addView(channel, channelParams);

            // Single horizontally-scrollable row of icon+label ActionChips (P4)
            HorizontalScrollView toolsScroll = new HorizontalScrollView(activity);
            toolsScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout toolsRow = new LinearLayout(activity);
            toolsRow.setOrientation(LinearLayout.HORIZONTAL);
            toolsScroll.addView(toolsRow, new FrameLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams toolsParams = new LinearLayout.LayoutParams(-1, -2);
            toolsParams.topMargin = Theme.dp(activity, 10);
            metadata.addView(toolsScroll, toolsParams);

            saveChip = addChip(toolsRow, VectorIcon.Kind.SAVE, text("Save"), () -> event(session, SAVE, track().id));
            if (!shorts) {
                addChip(toolsRow, VectorIcon.Kind.SHARE, text("Share"), this::share);
                audioChip = addChip(toolsRow, VectorIcon.Kind.AUDIO, text("Audio only"), this::toggleAudioOnly);
                captionsChip = addChip(toolsRow, VectorIcon.Kind.CAPTIONS, "CC", this::toggleCaptions);
                addChip(toolsRow, VectorIcon.Kind.PIP, "PiP", this::enterPip);
            } else {
                audioChip = null;
                captionsChip = null;
            }
            ActionChip ytChip = addChip(toolsRow, VectorIcon.Kind.YOUTUBE, "YouTube", this::openInYouTube);
            ytChip.setContentDescription(text("Open in YouTube"));

            dislikes = label("", 13, Theme.TEXT_2);
            dislikes.setPadding(0, Theme.dp(activity, 10), 0, 0);
            metadata.addView(dislikes, new LinearLayout.LayoutParams(-1, -2));

            chaptersSection = new LinearLayout(activity);
            chaptersSection.setOrientation(LinearLayout.VERTICAL);
            chaptersSection.setVisibility(View.GONE);
            TextView chaptersTitle = label(text("Chapters"), 15, Theme.TEXT);
            chaptersTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            chaptersTitle.setPadding(0, Theme.dp(activity, 12), 0, Theme.dp(activity, 6));
            chaptersSection.addView(chaptersTitle, new LinearLayout.LayoutParams(-1, -2));
            HorizontalScrollView chaptersScroll = new HorizontalScrollView(activity);
            chaptersScroll.setHorizontalScrollBarEnabled(false);
            chaptersRow = new LinearLayout(activity);
            chaptersRow.setOrientation(LinearLayout.HORIZONTAL);
            chaptersScroll.addView(chaptersRow, new FrameLayout.LayoutParams(-2, -2));
            chaptersSection.addView(chaptersScroll, new LinearLayout.LayoutParams(-1, -2));
            metadata.addView(chaptersSection, new LinearLayout.LayoutParams(-1, -2));

            description = label("", 15, Theme.TEXT_2);
            description.setTextIsSelectable(true);
            LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
            descriptionParams.topMargin = Theme.dp(activity, 14);
            metadata.addView(description, descriptionParams);

            commentsContainer = new LinearLayout(activity);
            commentsContainer.setOrientation(LinearLayout.VERTICAL);
            commentsContainer.setVisibility(View.GONE);
            LinearLayout.LayoutParams commentsParams = new LinearLayout.LayoutParams(-1, -2);
            commentsParams.topMargin = Theme.dp(activity, 16);
            metadata.addView(commentsContainer, commentsParams);

            dialog.setContentView(frame);
            dialog.setOnDismissListener(closed -> releaseEverything());
        }

        private void attachStageGestures() {
            if (shorts) {
                return;
            }
            GestureDetector detector = new GestureDetector(activity, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                    if (usingNative) {
                        setOverlayVisible(!overlayVisible);
                    }
                    return true;
                }

                @Override public boolean onDoubleTap(MotionEvent e) {
                    if (!usingNative) {
                        return false;
                    }
                    float half = stage.getWidth() * 0.5f;
                    double delta = e.getX() < half ? -10.0 : 10.0;
                    seekBy(delta);
                    seekPulse.setText(delta < 0 ? "-10s" : "+10s");
                    seekPulse.setVisibility(View.VISIBLE);
                    uiHandler.removeCallbacks(hideSeekPulse);
                    uiHandler.postDelayed(hideSeekPulse, 700);
                    return true;
                }
            });
            stage.setOnTouchListener((v, event) -> {
                if (usingNative) {
                    detector.onTouchEvent(event);
                    return true;
                }
                return false;
            });
        }

        private void onShortsHold(boolean holding) {
            if (!usingNative || engine == null) {
                return;
            }
            if (holding) {
                engine.pause();
            } else {
                engine.play();
            }
        }

        private ActionChip addChip(LinearLayout row, VectorIcon.Kind kind, String textLabel, Runnable action) {
            ActionChip chip = new ActionChip(activity, kind, textLabel);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Theme.dp(activity, 44));
            if (row.getChildCount() > 0) {
                lp.setMarginStart(Theme.dp(activity, 8));
            }
            chip.setOnClickListener(v -> action.run());
            row.addView(chip, lp);
            return chip;
        }

        private void setOverlayVisible(boolean visible) {
            overlayVisible = visible && usingNative && !shorts;
            stageOverlay.setVisibility(overlayVisible ? View.VISIBLE : View.GONE);
            if (overlayVisible) {
                stageOverlay.setAlpha(0f);
                stageOverlay.animate().alpha(1f).setDuration(180).start();
                scheduleOverlayHide();
            } else {
                uiHandler.removeCallbacks(hideOverlayTask);
            }
        }

        private void scheduleOverlayHide() {
            uiHandler.removeCallbacks(hideOverlayTask);
            if (overlayVisible && playingNow && !overlayDragging) {
                uiHandler.postDelayed(hideOverlayTask, 3000);
            }
        }

        private StreamEngine createNativeEngine(Activity activity) {
            try {
                Class<?> cls = Class.forName("io.github.zuher5.ytrust.Media3StreamEngine");
                Constructor<?> ctor = cls.getConstructor(Activity.class, StreamEngine.Listener.class);
                return (StreamEngine) ctor.newInstance(activity, new StreamEngine.Listener() {
                    @Override public void onStateChanged(double cur, double dur, boolean playing) {
                        if (!usingNative) {
                            return;
                        }
                        currentSecs = cur;
                        durationSecs = dur;
                        boolean stateChanged = playingNow != playing;
                        playingNow = playing;
                        if (dur > 0) {
                            loadingSpinner.setVisibility(View.GONE);
                        }
                        if (transport != null) {
                            transport.updateNativeState(cur, dur, playing);
                        }
                        updateOverlayState(cur, dur, playing);
                        if (stateChanged && minimized) {
                            event(session, MINI_STATE, playing ? "1" : "0");
                        }
                        if (playing && dur > 0) {
                            checkSponsorSkip(cur, dur);
                        }
                    }

                    @Override public void onEnded() {
                        if (usingNative && !shorts) {
                            if (index + 1 < queue.size() || more) {
                                move(1);
                            }
                        } else if (usingNative && shorts) {
                            engine.seekTo(0);
                            engine.play();
                        }
                    }

                    @Override public void onError(String message) {
                        if (usingNative) {
                            startWebFallback(track().id);
                        }
                    }
                });
            } catch (Throwable unavailable) {
                return null;
            }
        }

        private void updateOverlayState(double cur, double dur, boolean playing) {
            if (shorts) {
                return;
            }
            overlayPlay.setImageDrawable(new VectorIcon(activity,
                playing ? VectorIcon.Kind.PAUSE : VectorIcon.Kind.PLAY, 26, Theme.WHITE));
            overlayPlay.setContentDescription(text(playing ? "Pause" : "Play"));
            if (dur > 0) {
                overlaySeek.setEnabled(true);
                if (!overlayDragging) {
                    overlaySeek.setProgress((int) Math.round(1000 * Math.min(1, Math.max(0, cur / dur))));
                    overlayTime.setText(formatTime((long) cur) + " / " + formatTime((long) dur));
                }
            }
        }

        void show() {
            minimized = false;
            dialog.show();
            chrome.window = dialog.getWindow();
            activity.getApplication().registerActivityLifecycleCallbacks(this);
            watch();
            if (transport != null) {
                transport.start();
            }
        }

        void minimize() {
            if (minimized || shorts) {
                return;
            }
            if (expanded) {
                setExpanded(false);
            }
            minimized = true;
            dialog.hide();
            emitMiniInfo();
        }

        private void emitMiniInfo() {
            if (!minimized || shorts) {
                return;
            }
            try {
                Track t = track();
                JSONObject info = new JSONObject();
                info.put("id", t.id);
                info.put("title", title.getText().toString());
                info.put("channel", t.channel);
                info.put("playing", playingNow);
                event(session, MINIMIZED, info.toString());
            } catch (JSONException ignored) {}
        }

        void restoreFromMini() {
            if (!minimized) {
                return;
            }
            minimized = false;
            dialog.show();
            chrome.window = dialog.getWindow();
        }

        void forceClose() {
            minimized = false;
            dialog.dismiss();
        }

        private void releaseEverything() {
            if (transport != null) {
                transport.stop();
            }
            uiHandler.removeCallbacks(hideSkipBadge);
            uiHandler.removeCallbacks(hideSeekPulse);
            uiHandler.removeCallbacks(hideOverlayTask);
            activity.getApplication().unregisterActivityLifecycleCallbacks(this);
            chrome.hideFullscreen();
            if (engine != null) {
                engine.release();
            }
            web.stopLoading();
            if (web.getParent() instanceof ViewGroup) {
                ((ViewGroup) web.getParent()).removeView(web);
            }
            web.destroy();
            if (active == this) {
                active = null;
            }
            event(session, CLOSED, "");
        }

        Track track() {
            return queue.get(index);
        }

        private void watch() {
            Track track = track();
            title.setText(track.title);
            title.setVisibility(shorts ? View.GONE : View.VISIBLE);
            overlayTitle.setText(track.title);
            if (shorts) {
                stage.setContentDescription(track.title);
                shortsCounter.setText((index + 1) + " / " + queue.size());
                shortsCounter.setVisibility(View.VISIBLE);
                stage.setAlpha(0.35f);
                stage.animate().alpha(1f).setDuration(200).start();
            } else {
                shortsCounter.setVisibility(View.GONE);
                stage.setLayoutParams(new LinearLayout.LayoutParams(-1, expanded ? 0 : defaultVideoHeight, expanded ? 1 : 0));
            }
            channel.setText(track.channel);
            channel.setVisibility(track.channel.isEmpty() ? View.GONE : View.VISIBLE);
            channel.setEnabled(track.channelLink);
            description.setVisibility(View.GONE);
            description.setText("");
            dislikes.setVisibility(View.GONE);
            chaptersSection.setVisibility(View.GONE);
            chaptersRow.removeAllViews();
            commentsContainer.setVisibility(View.GONE);
            commentsContainer.removeAllViews();
            allComments = null;
            shownCommentsCount = 0;
            segments = null;
            skippedSegments.clear();
            updateSeekSegments();
            skipBadge.setVisibility(View.GONE);
            setOverlayVisible(false);
            usingNative = false;
            playingNow = false;
            durationSecs = 0;
            currentSecs = 0;
            if (engine != null) {
                engine.pause();
                engine.view().setVisibility(View.VISIBLE);
            }
            web.stopLoading();
            web.setVisibility(View.GONE);
            loadingSpinner.setVisibility(View.VISIBLE);
            if (transport != null) {
                transport.reset();
            }
            updateButtons();
            details.scrollTo(0, 0);
            if (minimized) {
                emitMiniInfo();
            }
            event(session, WATCHED, track.id);
        }

        void applyResolvedStream(String id, JSONObject packet) {
            if (!track().id.equals(id)) {
                return;
            }
            if (packet.has("error") || engine == null) {
                startWebFallback(id);
                return;
            }
            String resolvedTitle = packet.optString("title", "");
            if (!shorts && !resolvedTitle.isEmpty()) {
                title.setText(resolvedTitle);
                overlayTitle.setText(resolvedTitle);
                if (minimized) {
                    emitMiniInfo();
                }
            }
            String resolvedDesc = packet.optString("description", "");
            if (!shorts && !resolvedDesc.isEmpty() && description.getText().length() == 0) {
                description.setText(resolvedDesc);
                description.setVisibility(View.VISIBLE);
            }
            adaptStageAspect(packet.optJSONArray("video"));
            populateChapters(packet.optJSONArray("chapters"));

            usingNative = true;
            web.stopLoading();
            web.setVisibility(View.GONE);
            engine.view().setVisibility(View.VISIBLE);
            loadingSpinner.setVisibility(View.GONE);
            engine.load(packet, audioOnly, preferredQuality, speed, captionsEnabled);
        }

        private void adaptStageAspect(JSONArray videos) {
            if (shorts || expanded || videos == null || videos.length() == 0) {
                return;
            }
            JSONObject v0 = videos.optJSONObject(0);
            if (v0 == null) {
                return;
            }
            int vw = v0.optInt("width", 0);
            int vh = v0.optInt("height", 0);
            if (vw > 0 && vh > 0) {
                int screenW = activity.getResources().getDisplayMetrics().widthPixels;
                int targetH = Math.min(Math.round(screenW * (float) vh / (float) vw), maxCompactHeight);
                targetH = Math.max(targetH, Theme.dp(activity, 180));
                stage.setLayoutParams(new LinearLayout.LayoutParams(-1, targetH));
            }
        }

        void startWebFallback(String id) {
            if (!track().id.equals(id)) {
                return;
            }
            usingNative = false;
            setOverlayVisible(false);
            if (engine != null) {
                engine.pause();
                engine.view().setVisibility(View.GONE);
            }
            loadingSpinner.setVisibility(View.GONE);
            web.setVisibility(View.VISIBLE);
            String origin = "https://" + activity.getPackageName();
            String html = "<!doctype html><html><head><meta name='viewport' "
                + "content='width=device-width,initial-scale=1'><meta name='referrer' "
                + "content='strict-origin-when-cross-origin'><style>html,body{margin:0;width:100%;height:100%;"
                + "background:#000}iframe{width:100%;height:100%;border:0}</style></head><body>"
                + "<iframe id='yt-player' data-video='" + id
                + "' title='YouTube' src='https://www.youtube.com/embed/" + id
                + "?playsinline=1&amp;autoplay=1&amp;hl=" + Uri.encode(language)
                + "&amp;enablejsapi=1&amp;origin=" + Uri.encode(origin)
                + "' referrerpolicy='strict-origin-when-cross-origin'"
                + " allow='autoplay; fullscreen; encrypted-media; picture-in-picture' allowfullscreen>"
                + "</iframe>" + CONTROLS + "</body></html>";
            web.loadDataWithBaseURL(origin, html, "text/html", "UTF-8", null);
            applySegments();
        }

        private void populateChapters(JSONArray chapters) {
            chaptersRow.removeAllViews();
            if (shorts || chapters == null || chapters.length() == 0) {
                chaptersSection.setVisibility(View.GONE);
                return;
            }
            chaptersSection.setVisibility(View.VISIBLE);
            for (int i = 0; i < chapters.length(); i++) {
                JSONObject ch = chapters.optJSONObject(i);
                if (ch == null) {
                    continue;
                }
                final double start = ch.optDouble("start_secs", 0.0);
                String name = ch.optString("title", "");
                if (name.isEmpty()) {
                    continue;
                }
                Button chip = pillAction(activity, formatTime((long) start) + "  " + name);
                chip.setTextSize(12);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Theme.dp(activity, 36));
                if (chaptersRow.getChildCount() > 0) {
                    lp.setMarginStart(Theme.dp(activity, 6));
                }
                chip.setOnClickListener(v -> seekTo(start));
                chaptersRow.addView(chip, lp);
            }
        }

        void applyComments(JSONArray comments) {
            allComments = comments;
            shownCommentsCount = 0;
            commentsContainer.removeAllViews();
            if (shorts || comments == null || comments.length() == 0) {
                commentsContainer.setVisibility(View.GONE);
                return;
            }
            commentsContainer.setVisibility(View.VISIBLE);
            TextView header = label(text("Comments") + " (" + comments.length() + ")", 15, Theme.TEXT);
            header.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            header.setPadding(0, 0, 0, Theme.dp(activity, 8));
            commentsContainer.addView(header, new LinearLayout.LayoutParams(-1, -2));
            renderMoreComments();
        }

        private void renderMoreComments() {
            if (allComments == null) {
                return;
            }
            int count = commentsContainer.getChildCount();
            if (count > 1) {
                View last = commentsContainer.getChildAt(count - 1);
                if (last instanceof Button) {
                    commentsContainer.removeViewAt(count - 1);
                }
            }
            int end = Math.min(allComments.length(), shownCommentsCount + COMMENTS_PAGE_SIZE);
            for (int i = shownCommentsCount; i < end; i++) {
                JSONObject c = allComments.optJSONObject(i);
                if (c == null) {
                    continue;
                }
                String author = c.optString("author", "");
                String body = c.optString("body", "");
                if (body.isEmpty()) {
                    continue;
                }
                LinearLayout card = new LinearLayout(activity);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(Theme.dp(activity, 12), Theme.dp(activity, 10), Theme.dp(activity, 12), Theme.dp(activity, 10));
                card.setBackground(Theme.rounded(activity, Theme.SURFACE, Theme.RADIUS_M_DP));

                TextView who = label(author, 12, Theme.TEXT_2);
                who.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                card.addView(who, new LinearLayout.LayoutParams(-1, -2));

                TextView textView = label(body, 14, Theme.TEXT);
                textView.setPadding(0, Theme.dp(activity, 4), 0, 0);
                card.addView(textView, new LinearLayout.LayoutParams(-1, -2));

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = Theme.dp(activity, 8);
                commentsContainer.addView(card, lp);
            }
            shownCommentsCount = end;
            if (shownCommentsCount < allComments.length()) {
                Button showMore = pillAction(activity, text("Show more") + " (" + (allComments.length() - shownCommentsCount) + ")");
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Theme.dp(activity, 44));
                lp.topMargin = Theme.dp(activity, 10);
                showMore.setOnClickListener(v -> renderMoreComments());
                commentsContainer.addView(showMore, lp);
            }
        }

        private void checkSponsorSkip(double currentSecs, double durationSecs) {
            if (segments == null || engine == null) {
                return;
            }
            for (int i = 0; i < segments.length(); i++) {
                if (skippedSegments.contains(i)) {
                    continue;
                }
                JSONObject s = segments.optJSONObject(i);
                if (s == null || !s.optBoolean("auto_skip", false)) {
                    continue;
                }
                double start = s.optDouble("start", -1);
                double end = s.optDouble("end", -1);
                if (end < durationSecs && currentSecs >= start && currentSecs < end - 0.15) {
                    skippedSegments.add(i);
                    engine.seekTo(end);
                    skipBadge.setVisibility(View.VISIBLE);
                    uiHandler.removeCallbacks(hideSkipBadge);
                    uiHandler.postDelayed(hideSkipBadge, 2200);
                    return;
                }
            }
        }

        void extras(JSONObject packet) {
            if (!shorts && !packet.isNull("title")) {
                String t = packet.optString("title", track().title);
                title.setText(t);
                overlayTitle.setText(t);
            }
            if (!shorts && !packet.isNull("dislikes")) {
                NumberFormat number = NumberFormat.getIntegerInstance(Locale.forLanguageTag(language));
                dislikes.setText(text("Dislikes") + " " + number.format(packet.optLong("dislikes")));
                dislikes.setVisibility(View.VISIBLE);
            }
            segments = packet.optJSONArray("segments");
            skippedSegments.clear();
            updateSeekSegments();
            applySegments();
        }

        private void updateSeekSegments() {
            if (transport != null) {
                transport.setSegments(segments, durationSecs);
            }
            if (overlaySeek != null && overlaySeek.getProgressDrawable() instanceof SponsorTrackDrawable) {
                ((SponsorTrackDrawable) overlaySeek.getProgressDrawable()).setSegments(segments, durationSecs);
            }
        }

        private void applySegments() {
            if (active == this && !usingNative && segments != null) {
                web.evaluateJavascript("window.streamTubeSetSegments && window.streamTubeSetSegments("
                    + JSONObject.quote(track().id) + "," + segments.toString() + ")", null);
            }
        }

        void updateButtons() {
            boolean isSaved = track().saved;
            saveChip.setSelectedState(isSaved,
                isSaved ? VectorIcon.Kind.SAVED : VectorIcon.Kind.SAVE,
                isSaved ? text("Saved") : text("Save"));
            previous.setEnabled(index > 0);
            next.setEnabled(!loading && (index + 1 < queue.size() || more));
            previous.setAlpha(previous.isEnabled() ? 1f : 0.4f);
            next.setAlpha(next.isEnabled() ? 1f : 0.4f);
            if (audioChip != null) {
                audioChip.setSelectedState(audioOnly, VectorIcon.Kind.AUDIO, text("Audio only"));
            }
            if (captionsChip != null) {
                captionsChip.setSelectedState(captionsEnabled, VectorIcon.Kind.CAPTIONS, "CC");
            }
            if (qualityButton != null) {
                qualityButton.setText(preferredQuality == 0 ? text("Auto") : preferredQuality + "p");
            }
            if (speedButton != null) {
                speedButton.setText(String.format(Locale.ROOT, "%.2gx", speed));
            }
        }

        private void toggleAudioOnly() {
            audioOnly = !audioOnly;
            if (engine != null) {
                engine.setAudioOnly(audioOnly);
            }
            updateButtons();
            event(session, PREF_AUDIO, audioOnly ? "1" : "0");
        }

        private void toggleCaptions() {
            captionsEnabled = !captionsEnabled;
            if (engine != null) {
                engine.setCaptionsEnabled(captionsEnabled);
            }
            updateButtons();
            event(session, PREF_CAPTIONS, captionsEnabled ? "1" : "0");
        }

        void openQualitySheet() {
            String[] labelsArr = new String[QUALITY_STEPS.length];
            int selected = 0;
            for (int i = 0; i < QUALITY_STEPS.length; i++) {
                labelsArr[i] = QUALITY_STEPS[i] == 0 ? text("Auto") : (QUALITY_STEPS[i] + "p");
                if (QUALITY_STEPS[i] == preferredQuality) {
                    selected = i;
                }
            }
            showOptionSheet(text("Quality"), labelsArr, selected, idx -> {
                preferredQuality = QUALITY_STEPS[idx];
                if (engine != null) {
                    engine.setPreferredQuality(preferredQuality);
                }
                updateButtons();
                event(session, PREF_QUALITY, Integer.toString(preferredQuality));
            });
        }

        void openSpeedSheet() {
            String[] labelsArr = new String[SPEED_STEPS.length];
            int selected = 1;
            for (int i = 0; i < SPEED_STEPS.length; i++) {
                labelsArr[i] = String.format(Locale.ROOT, "%.2gx", SPEED_STEPS[i]);
                if (Math.abs(SPEED_STEPS[i] - speed) < 0.05f) {
                    selected = i;
                }
            }
            showOptionSheet(text("Speed"), labelsArr, selected, idx -> {
                speed = SPEED_STEPS[idx];
                if (engine != null) {
                    engine.setSpeed(speed);
                }
                updateButtons();
                event(session, PREF_SPEED, Float.toString(speed));
            });
        }

        private interface SheetSelect {
            void onPick(int index);
        }

        private void showOptionSheet(String sheetTitle, String[] options, int currentIdx, SheetSelect onPick) {
            Dialog sheet = new Dialog(activity, android.R.style.Theme_Material_Dialog_NoActionBar);
            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(Theme.dp(activity, 16), Theme.dp(activity, 16), Theme.dp(activity, 16), Theme.dp(activity, 20));
            root.setBackground(Theme.rounded(activity, Theme.SURFACE, Theme.RADIUS_L_DP));

            TextView hdr = label(sheetTitle, 17, Theme.TEXT);
            hdr.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            hdr.setPadding(Theme.dp(activity, 4), 0, 0, Theme.dp(activity, 10));
            root.addView(hdr, new LinearLayout.LayoutParams(-1, -2));

            for (int i = 0; i < options.length; i++) {
                final int idx = i;
                boolean activeOpt = i == currentIdx;
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Theme.dp(activity, 12), 0, Theme.dp(activity, 12), 0);
                row.setBackground(Theme.rounded(activity,
                    activeOpt ? Theme.SURFACE_SELECTED : Theme.BG,
                    Theme.RADIUS_M_DP));

                TextView txt = label(options[i], 15, activeOpt ? Theme.ACCENT : Theme.TEXT);
                if (activeOpt) {
                    txt.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                }
                row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
                if (activeOpt) {
                    ImageView check = new ImageView(activity);
                    check.setImageDrawable(new VectorIcon(activity, VectorIcon.Kind.CHECK, 20, Theme.ACCENT));
                    row.addView(check, new LinearLayout.LayoutParams(Theme.dp(activity, 20), Theme.dp(activity, 20)));
                }
                row.setOnClickListener(v -> {
                    onPick.onPick(idx);
                    sheet.dismiss();
                });
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, Theme.dp(activity, 48));
                rowLp.topMargin = Theme.dp(activity, 6);
                root.addView(row, rowLp);
            }

            sheet.setContentView(root);
            Window win = sheet.getWindow();
            if (win != null) {
                win.setBackgroundDrawableResource(android.R.color.transparent);
                win.setGravity(Gravity.BOTTOM);
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            sheet.show();
        }

        private void enterPip() {
            if (Build.VERSION.SDK_INT >= 26) {
                try {
                    PictureInPictureParams params = new PictureInPictureParams.Builder()
                        .setAspectRatio(new Rational(16, 9))
                        .build();
                    activity.enterPictureInPictureMode(params);
                } catch (RuntimeException unsupported) {
                    Toast.makeText(activity, text("Player unavailable"), Toast.LENGTH_SHORT).show();
                }
            }
        }

        void togglePlayPause() {
            if (usingNative && engine != null) {
                engine.togglePlayPause();
            } else {
                command("play", 0);
            }
        }

        void seekBy(double delta) {
            if (usingNative && engine != null) {
                engine.seekBy(delta);
            } else {
                command("relative", delta);
            }
        }

        void seekTo(double seconds) {
            if (usingNative && engine != null) {
                engine.seekTo(seconds);
            } else {
                command("seek", seconds);
            }
        }

        void command(String name, double value) {
            web.evaluateJavascript("window.streamTubeControl && window.streamTubeControl("
                + JSONObject.quote(name) + "," + value + ")", null);
        }

        private boolean exitExpanded() {
            if (!expanded) {
                return false;
            }
            setExpanded(false);
            return true;
        }

        void setExpanded(boolean value) {
            expanded = value;
            toolbar.setVisibility(value ? View.GONE : View.VISIBLE);
            details.setVisibility(value ? View.GONE : View.VISIBLE);
            if (transport != null) {
                transport.setVisibility(value ? View.GONE : View.VISIBLE);
                transport.updateExpanded(value);
            }
            stage.setLayoutParams(new LinearLayout.LayoutParams(-1, value ? 0 : defaultVideoHeight, value ? 1 : 0));
            overlayExpand.setImageDrawable(new VectorIcon(activity,
                value ? VectorIcon.Kind.FULLSCREEN_EXIT : VectorIcon.Kind.FULLSCREEN,
                22, Theme.WHITE));
            overlayExpand.setContentDescription(text(value ? "Exit fullscreen" : "Fullscreen"));
            Window window = dialog.getWindow();
            if (window != null) {
                View decor = window.getDecorView();
                if (value) {
                    compactUi = decor.getSystemUiVisibility();
                    decor.setSystemUiVisibility(compactUi | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
                } else {
                    decor.setSystemUiVisibility(compactUi);
                }
                frame.requestApplyInsets();
            }
        }

        void move(int direction) {
            int destination = index + direction;
            if (destination >= 0 && destination < queue.size()) {
                index = destination;
                watch();
            } else if (destination == queue.size() && more && !loading) {
                loading = true;
                updateButtons();
                event(session, MORE, track().id);
            }
        }

        void append(List<Track> tracks, boolean hasMore, boolean failed) {
            boolean advance = loading && index + 1 == queue.size();
            queue.addAll(tracks);
            more = hasMore;
            loading = false;
            if (advance && !tracks.isEmpty()) {
                move(1);
            } else {
                updateButtons();
            }
            if (failed) {
                Toast.makeText(activity, text("Could not load more videos"),
                    Toast.LENGTH_SHORT).show();
            }
        }

        private String text(String source) {
            return labels.optString(source, source);
        }

        private TextView label(String text, int size, int color) {
            TextView view = new TextView(activity);
            view.setText(text);
            view.setTextSize(size);
            view.setTextColor(color);
            return view;
        }

        private String watchUrl() {
            return "https://www.youtube.com/watch?v=" + track().id;
        }

        private void share() {
            Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, watchUrl());
            launch(Intent.createChooser(share, text("Share video")));
        }

        private void openInYouTube() {
            launch(new Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl())));
        }

        private void launch(Intent intent) {
            try {
                activity.startActivity(intent);
            } catch (ActivityNotFoundException unavailable) {
                Toast.makeText(activity, text("No app available"),
                    Toast.LENGTH_SHORT).show();
            }
        }

        @Override public void onActivityPaused(Activity host) {
            if (host == activity) {
                if (usingNative && engine != null) {
                    engine.onHostPause(audioOnly);
                } else {
                    web.onPause();
                }
                if (transport != null) {
                    transport.stop();
                }
            }
        }

        @Override public void onActivityResumed(Activity host) {
            if (host == activity) {
                if (usingNative && engine != null) {
                    engine.onHostResume();
                } else {
                    web.onResume();
                }
                if (transport != null) {
                    transport.start();
                }
            }
        }

        @Override public void onActivityDestroyed(Activity host) {
            if (host == activity) {
                forceClose();
            }
        }

        @Override public void onActivityCreated(Activity host, Bundle saved) {}
        @Override public void onActivityStarted(Activity host) {}
        @Override public void onActivityStopped(Activity host) {}
        @Override public void onActivitySaveInstanceState(Activity host, Bundle out) {}
    }

    private static final class ActionChip extends LinearLayout {
        private final Activity activity;
        private final ImageView icon;
        private final TextView text;

        ActionChip(Activity activity, VectorIcon.Kind kind, String labelText) {
            super(activity);
            this.activity = activity;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(Theme.dp(activity, 12), 0, Theme.dp(activity, 14), 0);
            setBackground(Theme.rounded(activity, Theme.SURFACE, Theme.RADIUS_PILL_DP));

            icon = new ImageView(activity);
            icon.setImageDrawable(new VectorIcon(activity, kind, 18, Theme.TEXT));
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(Theme.dp(activity, 18), Theme.dp(activity, 18));
            iconLp.setMarginEnd(Theme.dp(activity, 6));
            addView(icon, iconLp);

            text = new TextView(activity);
            text.setText(labelText);
            text.setTextSize(13);
            text.setTextColor(Theme.TEXT);
            addView(text, new LinearLayout.LayoutParams(-2, -2));
        }

        void setSelectedState(boolean selected, VectorIcon.Kind kind, String labelText) {
            int tint = selected ? Theme.ACCENT : Theme.TEXT;
            icon.setImageDrawable(new VectorIcon(activity, kind, 18, tint));
            text.setText(labelText);
            text.setTextColor(tint);
            setBackground(selected
                ? Theme.roundedOutlined(activity, Theme.SURFACE_SELECTED, Theme.RADIUS_PILL_DP, Theme.ACCENT, 1)
                : Theme.rounded(activity, Theme.SURFACE, Theme.RADIUS_PILL_DP));
        }
    }

    private static final class SponsorTrackDrawable extends Drawable {
        private final Activity activity;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sponsorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint skippedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private JSONArray segments;
        private double duration;

        SponsorTrackDrawable(Activity activity) {
            this.activity = activity;
            trackPaint.setColor(Theme.SEEK_TRACK);
            progressPaint.setColor(Theme.ACCENT);
            sponsorPaint.setColor(Theme.SPONSOR_MARKER);
            skippedPaint.setColor(Theme.SPONSOR_SKIPPED);
        }

        void setSegments(JSONArray segments, double duration) {
            this.segments = segments;
            this.duration = duration;
            invalidateSelf();
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float h = Theme.dp(activity, 4);
            float cy = b.exactCenterY();
            float top = cy - h * 0.5f;
            float bottom = cy + h * 0.5f;
            float r = h * 0.5f;

            canvas.drawRoundRect(new RectF(b.left, top, b.right, bottom), r, r, trackPaint);
            float frac = getLevel() / 10000f;
            if (frac > 0f) {
                canvas.drawRoundRect(new RectF(b.left, top, b.left + b.width() * frac, bottom), r, r, progressPaint);
            }
            if (segments != null && duration > 0) {
                for (int i = 0; i < segments.length(); i++) {
                    JSONObject s = segments.optJSONObject(i);
                    if (s == null) {
                        continue;
                    }
                    double start = s.optDouble("start", -1);
                    double end = s.optDouble("end", -1);
                    if (start < 0 || start >= duration || end <= start) {
                        continue;
                    }
                    float x0 = b.left + (float) (start / duration) * b.width();
                    float x1 = b.left + (float) (Math.min(end, duration) / duration) * b.width();
                    if (x1 - x0 < Theme.dp(activity, 2)) {
                        x1 = x0 + Theme.dp(activity, 2);
                    }
                    Paint p = s.optBoolean("auto_skip", false) ? skippedPaint : sponsorPaint;
                    canvas.drawRect(x0, top, Math.min(b.right, x1), bottom, p);
                }
            }
        }

        @Override protected boolean onLevelChange(int level) {
            invalidateSelf();
            return true;
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter colorFilter) {}
        @Override @SuppressWarnings("deprecation")
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private static final class Transport extends LinearLayout {
        private final Player player;
        private final SeekBar timeline;
        private final SponsorTrackDrawable trackDrawable;
        private final TextView time;
        private final ImageButton play;
        final Button qualityButton;
        final Button speedButton;
        private final ImageButton expand;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable pollClock = this::poll;
        private double duration;
        private boolean dragging;

        Transport(Player player) {
            super(player.activity);
            this.player = player;
            Activity activity = player.activity;
            setOrientation(VERTICAL);
            setPadding(Theme.dp(activity, 12), Theme.dp(activity, 4), Theme.dp(activity, 12), Theme.dp(activity, 8));
            setBackgroundColor(Theme.BG);

            LinearLayout clock = new LinearLayout(activity);
            clock.setGravity(Gravity.CENTER_VERTICAL);
            timeline = new SeekBar(activity);
            timeline.setMax(1000);
            trackDrawable = styleSeekBar(activity, timeline);
            timeline.setContentDescription(player.text("Seek"));
            clock.addView(timeline, new LinearLayout.LayoutParams(0, Theme.dp(activity, 36), 1));
            time = player.label("0:00 / 0:00", 12, Theme.TEXT_2);
            time.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            clock.addView(time, new LinearLayout.LayoutParams(-2, Theme.dp(activity, 36)));
            addView(clock, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout buttons = new LinearLayout(activity);
            buttons.setGravity(Gravity.CENTER_VERTICAL);

            ImageButton backward = iconAction(activity, VectorIcon.Kind.BACK_10, player.text("Back 10 seconds"), Theme.TEXT);
            backward.setOnClickListener(v -> player.seekBy(-10));

            play = iconAction(activity, VectorIcon.Kind.PLAY, player.text("Play"), Theme.WHITE);
            play.setBackground(Theme.rounded(activity, Theme.ACCENT_STRONG, Theme.RADIUS_M_DP));
            play.setOnClickListener(v -> player.togglePlayPause());

            ImageButton forward = iconAction(activity, VectorIcon.Kind.FORWARD_10, player.text("Forward 10 seconds"), Theme.TEXT);
            forward.setOnClickListener(v -> player.seekBy(10));

            qualityButton = pillAction(activity, "720p");
            qualityButton.setContentDescription(player.text("Quality"));
            qualityButton.setOnClickListener(v -> player.openQualitySheet());

            speedButton = pillAction(activity, "1x");
            speedButton.setContentDescription(player.text("Speed"));
            speedButton.setOnClickListener(v -> player.openSpeedSheet());

            expand = iconAction(activity, VectorIcon.Kind.FULLSCREEN, player.text("Fullscreen"), Theme.TEXT);
            expand.setOnClickListener(v -> player.setExpanded(!player.expanded));

            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44));
            LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(Theme.dp(activity, 56), Theme.dp(activity, 44));
            playLp.setMargins(Theme.dp(activity, 4), 0, Theme.dp(activity, 4), 0);
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(0, Theme.dp(activity, 44), 1);
            chipLp.setMarginStart(Theme.dp(activity, 6));

            buttons.addView(backward, iconLp);
            buttons.addView(play, playLp);
            buttons.addView(forward, iconLp);
            buttons.addView(qualityButton, chipLp);
            buttons.addView(speedButton, chipLp);
            LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(Theme.dp(activity, 44), Theme.dp(activity, 44));
            expLp.setMarginStart(Theme.dp(activity, 4));
            buttons.addView(expand, expLp);

            addView(buttons, new LinearLayout.LayoutParams(-1, Theme.dp(activity, 48)));

            timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onStartTrackingTouch(SeekBar bar) { dragging = true; }
                @Override public void onStopTrackingTouch(SeekBar bar) {
                    dragging = false;
                    if (duration > 0) {
                        player.seekTo(duration * bar.getProgress() / bar.getMax());
                    }
                }
                @Override public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                    if (user) {
                        showTime(duration * progress / bar.getMax());
                    }
                }
            });
            reset();
        }

        void setSegments(JSONArray segments, double totalDuration) {
            trackDrawable.setSegments(segments, totalDuration > 0 ? totalDuration : duration);
        }

        void start() {
            stop();
            handler.post(pollClock);
        }

        void stop() {
            handler.removeCallbacks(pollClock);
        }

        void reset() {
            duration = 0;
            dragging = false;
            timeline.setEnabled(false);
            timeline.setProgress(0);
            showTime(0);
            updatePlaying(false);
        }

        void updateExpanded(boolean expanded) {
            expand.setImageDrawable(new VectorIcon(player.activity,
                expanded ? VectorIcon.Kind.FULLSCREEN_EXIT : VectorIcon.Kind.FULLSCREEN,
                22, Theme.TEXT));
            expand.setContentDescription(player.text(expanded ? "Exit fullscreen" : "Fullscreen"));
        }

        void updateNativeState(double current, double total, boolean playing) {
            boolean durChanged = Math.abs(duration - total) > 0.5;
            duration = total;
            if (durChanged && player.segments != null) {
                trackDrawable.setSegments(player.segments, total);
                if (player.overlaySeek != null && player.overlaySeek.getProgressDrawable() instanceof SponsorTrackDrawable) {
                    ((SponsorTrackDrawable) player.overlaySeek.getProgressDrawable()).setSegments(player.segments, total);
                }
            }
            if (total > 0) {
                timeline.setEnabled(true);
                if (!dragging) {
                    timeline.setProgress((int) Math.round(1000 * Math.min(1, Math.max(0, current / total))));
                    showTime(current);
                }
            }
            updatePlaying(playing);
        }

        private void poll() {
            if (active != player || !player.dialog.isShowing()) {
                return;
            }
            if (!player.usingNative) {
                String id = player.track().id;
                player.web.evaluateJavascript("window.streamTubeState && window.streamTubeState()", value -> {
                    if (active == player && !player.usingNative && player.track().id.equals(id)) {
                        readState(value);
                    }
                });
            }
            handler.postDelayed(pollClock, 500);
        }

        private void readState(String value) {
            if (value == null || !value.startsWith("[")) {
                return;
            }
            try {
                JSONArray state = new JSONArray(value);
                duration = state.optDouble(1, 0);
                if (!Double.isFinite(duration) || duration <= 0) {
                    return;
                }
                timeline.setEnabled(true);
                if (!dragging) {
                    double current = state.optDouble(0, 0);
                    timeline.setProgress((int) Math.round(1000 * Math.min(1, Math.max(0, current / duration))));
                    showTime(current);
                }
                int playback = state.optInt(2);
                updatePlaying(playback == 1 || playback == 3);
            } catch (JSONException invalid) {
                // Frame still loading.
            }
        }

        private void updatePlaying(boolean playing) {
            play.setImageDrawable(new VectorIcon(player.activity,
                playing ? VectorIcon.Kind.PAUSE : VectorIcon.Kind.PLAY,
                22, Theme.WHITE));
            play.setContentDescription(player.text(playing ? "Pause" : "Play"));
        }

        private void showTime(double current) {
            time.setText(formatTime((long) current) + " / " + formatTime((long) duration));
        }
    }

    private static SponsorTrackDrawable styleSeekBar(Activity activity, SeekBar bar) {
        SponsorTrackDrawable drawable = new SponsorTrackDrawable(activity);
        bar.setProgressDrawable(drawable);
        bar.setThumbTintList(ColorStateList.valueOf(Theme.ACCENT));
        return drawable;
    }

    private static String formatTime(long elapsed) {
        if (elapsed < 0) {
            elapsed = 0;
        }
        long seconds = elapsed % 60;
        if (elapsed < 3600) {
            return String.format(Locale.ROOT, "%d:%02d", elapsed / 60, seconds);
        }
        return String.format(Locale.ROOT, "%d:%02d:%02d", elapsed / 3600, elapsed / 60 % 60, seconds);
    }

    private static final class ShortsGesture extends FrameLayout {
        interface Move {
            void by(int direction);
        }

        interface Hold {
            void onHold(boolean holding);
        }

        private final Move move;
        private final Hold hold;
        private final int threshold;
        private final Handler holdHandler = new Handler(Looper.getMainLooper());
        private float x;
        private float y;
        private boolean swiping;
        private boolean multiTouch;
        private boolean holding;
        private final Runnable triggerHold;

        ShortsGesture(Activity activity, Move move, Hold hold) {
            super(activity);
            this.move = move;
            this.hold = hold;
            threshold = Theme.dp(activity, 42);
            triggerHold = () -> {
                if (!swiping && !multiTouch) {
                    holding = true;
                    hold.onHold(true);
                }
            };
        }

        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                x = event.getX();
                y = event.getY();
                swiping = false;
                multiTouch = false;
                holding = false;
                holdHandler.postDelayed(triggerHold, 300);
            } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
                multiTouch = true;
                holdHandler.removeCallbacks(triggerHold);
            }

            if (!swiping && !multiTouch && action == MotionEvent.ACTION_MOVE && isSwipe(event)) {
                holdHandler.removeCallbacks(triggerHold);
                MotionEvent cancelled = MotionEvent.obtain(event);
                cancelled.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancelled);
                cancelled.recycle();
                swiping = true;
            }
            if (!swiping) {
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    holdHandler.removeCallbacks(triggerHold);
                    if (holding) {
                        holding = false;
                        hold.onHold(false);
                        return true;
                    }
                }
                return super.dispatchTouchEvent(event);
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                holdHandler.removeCallbacks(triggerHold);
                swiping = false;
                if (!multiTouch && action == MotionEvent.ACTION_UP && isSwipe(event)) {
                    move.by(event.getY() < y ? 1 : -1);
                }
            }
            return true;
        }

        private boolean isSwipe(MotionEvent event) {
            float dy = Math.abs(event.getY() - y);
            return dy > threshold && dy > Math.abs(event.getX() - x) * 1.3f;
        }
    }

    private static void setupWebView(WebView web, Runnable documentReady) {
        web.setBackgroundColor(Theme.STAGE_BG);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                documentReady.run();
            }

            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (request.isForMainFrame() || !"https".equals(uri.getScheme())) {
                    return true;
                }
                String host = uri.getHost();
                return host == null || !(host.equals("youtube.com") || host.endsWith(".youtube.com"));
            }
        });
    }

    private static ImageButton iconAction(Activity activity, VectorIcon.Kind kind, String contentDesc, int tint) {
        ImageButton btn = new ImageButton(activity);
        btn.setImageDrawable(new VectorIcon(activity, kind, 22, tint));
        btn.setScaleType(ImageView.ScaleType.CENTER);
        btn.setBackgroundColor(Color.TRANSPARENT);
        btn.setContentDescription(contentDesc);
        return btn;
    }

    private static Button pillAction(Activity activity, String title) {
        Button button = new Button(activity);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextColor(Theme.TEXT);
        button.setTextSize(13);
        button.setPadding(Theme.dp(activity, 12), 0, Theme.dp(activity, 12), 0);
        button.setBackground(Theme.rounded(activity, Theme.SURFACE, Theme.RADIUS_M_DP));
        return button;
    }

    private static final class PlayerChrome extends WebChromeClient {
        private final FrameLayout frame;
        private final View screen;
        private View fullscreen;
        private Window window;
        private int normalChrome;
        private CustomViewCallback fullscreenCallback;

        PlayerChrome(FrameLayout frame, View screen) {
            this.frame = frame;
            this.screen = screen;
        }

        @Override public void onShowCustomView(View view, CustomViewCallback callback) {
            if (fullscreen != null) {
                callback.onCustomViewHidden();
                return;
            }
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            fullscreen = view;
            fullscreenCallback = callback;
            screen.setVisibility(View.GONE);
            if (window != null) {
                View decor = window.getDecorView();
                normalChrome = decor.getSystemUiVisibility();
                decor.setSystemUiVisibility(normalChrome | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
            frame.addView(view, new FrameLayout.LayoutParams(-1, -1));
        }

        @Override public void onHideCustomView() {
            hideFullscreen();
        }

        boolean hideFullscreen() {
            if (fullscreen == null) {
                return false;
            }
            View view = fullscreen;
            CustomViewCallback callback = fullscreenCallback;
            fullscreen = null;
            fullscreenCallback = null;
            frame.removeView(view);
            screen.setVisibility(View.VISIBLE);
            if (window != null) {
                window.getDecorView().setSystemUiVisibility(normalChrome);
            }
            callback.onCustomViewHidden();
            return true;
        }
    }

    private static native void event(int session, int kind, String id);
}
