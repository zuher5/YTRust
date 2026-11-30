package io.github.zuher5.ytrust;

import android.app.Activity;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import androidx.annotation.OptIn;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionParameters;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.session.MediaSession;
import androidx.media3.ui.PlayerView;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

@OptIn(markerClass = UnstableApi.class)
public final class Media3StreamEngine implements StreamEngine {
    private static final String USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15";

    private final Activity activity;
    private final Listener listener;
    private final PlayerView playerView;
    private final ExoPlayer player;
    private final MediaSession mediaSession;
    private final DefaultHttpDataSource.Factory httpFactory;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            emitState();
            handler.postDelayed(this, 250);
        }
    };
    private boolean released;

    public Media3StreamEngine(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        this.httpFactory = new DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10000)
            .setReadTimeoutMs(15000);

        this.player = new ExoPlayer.Builder(activity)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build();
        this.playerView = new PlayerView(activity);
        this.playerView.setUseController(false);
        this.playerView.setPlayer(player);

        this.mediaSession = new MediaSession.Builder(activity, player)
            .setId("ytrust-player-" + System.identityHashCode(this))
            .build();

        this.player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int playbackState) {
                emitState();
                if (playbackState == Player.STATE_ENDED) {
                    listener.onEnded();
                }
            }

            @Override public void onIsPlayingChanged(boolean isPlaying) {
                emitState();
            }

            @Override public void onPlayerError(PlaybackException error) {
                listener.onError(error.getMessage() != null ? error.getMessage() : "Playback error");
            }
        });
        handler.post(ticker);
    }

    @Override public View view() {
        return playerView;
    }

    @Override public void load(JSONObject streamPacket, boolean audioOnly, int preferredQuality,
                               float speed, boolean captionsEnabled) {
        if (released) {
            return;
        }
        String title = streamPacket.optString("title", "YTRust");
        String author = streamPacket.optString("author", "");
        String hlsUrl = streamPacket.optString("hls_url", "");
        JSONArray videoList = streamPacket.optJSONArray("video");
        JSONArray audioList = streamPacket.optJSONArray("audio");
        JSONArray muxedList = streamPacket.optJSONArray("muxed");
        JSONArray captionList = streamPacket.optJSONArray("captions");

        List<MediaItem.SubtitleConfiguration> subtitles = new ArrayList<>();
        if (captionList != null) {
            for (int i = 0; i < captionList.length(); i++) {
                JSONObject cap = captionList.optJSONObject(i);
                if (cap == null) {
                    continue;
                }
                String capUrl = cap.optString("url", "");
                if (capUrl.isEmpty()) {
                    continue;
                }
                subtitles.add(new MediaItem.SubtitleConfiguration.Builder(Uri.parse(capUrl))
                    .setMimeType(MimeTypes.TEXT_VTT)
                    .setLanguage(cap.optString("lang", "en"))
                    .setLabel(cap.optString("name", cap.optString("lang", "CC")))
                    .build());
            }
        }

        MediaMetadata metadata = new MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(author)
            .build();

        applyTrackPreferences(audioOnly, preferredQuality, captionsEnabled);
        player.setPlaybackParameters(new PlaybackParameters(Math.max(0.25f, Math.min(3.0f, speed))));

        if (!hlsUrl.isEmpty()) {
            MediaItem item = new MediaItem.Builder()
                .setUri(hlsUrl)
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .setMediaMetadata(metadata)
                .setSubtitleConfigurations(subtitles)
                .build();
            player.setMediaItem(item);
            player.prepare();
            player.setPlayWhenReady(true);
            return;
        }

        String bestAudio = firstUrl(audioList);
        String bestVideo = pickVideoUrl(videoList, preferredQuality);
        if (!audioOnly && !bestVideo.isEmpty() && !bestAudio.isEmpty()) {
            MediaItem videoItem = new MediaItem.Builder()
                .setUri(bestVideo)
                .setMediaMetadata(metadata)
                .setSubtitleConfigurations(subtitles)
                .build();
            MediaItem audioItem = new MediaItem.Builder().setUri(bestAudio).build();
            ProgressiveMediaSource videoSource = new ProgressiveMediaSource.Factory(httpFactory)
                .createMediaSource(videoItem);
            ProgressiveMediaSource audioSource = new ProgressiveMediaSource.Factory(httpFactory)
                .createMediaSource(audioItem);
            player.setMediaSource(new MergingMediaSource(videoSource, audioSource));
            player.prepare();
            player.setPlayWhenReady(true);
            return;
        }

        if (audioOnly && !bestAudio.isEmpty()) {
            MediaItem item = new MediaItem.Builder()
                .setUri(bestAudio)
                .setMediaMetadata(metadata)
                .build();
            player.setMediaItem(item);
            player.prepare();
            player.setPlayWhenReady(true);
            return;
        }

        String muxed = pickVideoUrl(muxedList, preferredQuality);
        if (!muxed.isEmpty()) {
            MediaItem item = new MediaItem.Builder()
                .setUri(muxed)
                .setMediaMetadata(metadata)
                .setSubtitleConfigurations(subtitles)
                .build();
            player.setMediaItem(item);
            player.prepare();
            player.setPlayWhenReady(true);
            return;
        }

        listener.onError("No playable stream URL");
    }

    private void applyTrackPreferences(boolean audioOnly, int preferredQuality, boolean captionsEnabled) {
        TrackSelectionParameters.Builder params = player.getTrackSelectionParameters().buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnly)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !captionsEnabled);
        if (preferredQuality > 0) {
            params.setMaxVideoSize(Integer.MAX_VALUE, preferredQuality);
        } else {
            params.clearVideoSizeConstraints();
        }
        player.setTrackSelectionParameters(params.build());
    }

    @Override public void setPreferredQuality(int maxHeight) {
        TrackSelectionParameters current = player.getTrackSelectionParameters();
        TrackSelectionParameters.Builder params = current.buildUpon();
        if (maxHeight > 0) {
            params.setMaxVideoSize(Integer.MAX_VALUE, maxHeight);
        } else {
            params.clearVideoSizeConstraints();
        }
        player.setTrackSelectionParameters(params.build());
    }

    @Override public void setAudioOnly(boolean audioOnly) {
        TrackSelectionParameters.Builder params = player.getTrackSelectionParameters().buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnly);
        player.setTrackSelectionParameters(params.build());
    }

    @Override public void setCaptionsEnabled(boolean enabled) {
        TrackSelectionParameters.Builder params = player.getTrackSelectionParameters().buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled);
        player.setTrackSelectionParameters(params.build());
    }

    @Override public void setSpeed(float speed) {
        player.setPlaybackParameters(new PlaybackParameters(Math.max(0.25f, Math.min(3.0f, speed))));
    }

    @Override public void togglePlayPause() {
        if (player.isPlaying()) {
            player.pause();
        } else {
            player.play();
        }
    }

    @Override public void play() {
        player.play();
    }

    @Override public void pause() {
        player.pause();
    }

    @Override public void seekTo(double seconds) {
        long durationMs = player.getDuration();
        long targetMs = Math.round(seconds * 1000.0);
        if (durationMs > 0) {
            targetMs = Math.max(0, Math.min(durationMs, targetMs));
        } else {
            targetMs = Math.max(0, targetMs);
        }
        player.seekTo(targetMs);
    }

    @Override public void seekBy(double deltaSeconds) {
        seekTo(player.getCurrentPosition() / 1000.0 + deltaSeconds);
    }

    @Override public void onHostPause(boolean keepAudioInBackground) {
        if (!keepAudioInBackground && !activity.isInPictureInPictureMode()) {
            player.pause();
        }
    }

    @Override public void onHostResume() {
        // User controls playback resume explicitly or via MediaSession.
    }

    @Override public void release() {
        if (released) {
            return;
        }
        released = true;
        handler.removeCallbacks(ticker);
        mediaSession.release();
        playerView.setPlayer(null);
        player.release();
    }

    private void emitState() {
        if (released) {
            return;
        }
        long durMs = player.getDuration();
        double durSecs = durMs > 0 && durMs != C.TIME_UNSET ? durMs / 1000.0 : 0.0;
        double curSecs = Math.max(0.0, player.getCurrentPosition() / 1000.0);
        boolean playing = player.isPlaying() || player.getPlaybackState() == Player.STATE_BUFFERING;
        listener.onStateChanged(curSecs, durSecs, playing);
    }

    private static String firstUrl(JSONArray list) {
        if (list == null || list.length() == 0) {
            return "";
        }
        JSONObject first = list.optJSONObject(0);
        return first == null ? "" : first.optString("url", "");
    }

    private static String pickVideoUrl(JSONArray list, int maxHeight) {
        if (list == null || list.length() == 0) {
            return "";
        }
        String fallback = "";
        for (int i = 0; i < list.length(); i++) {
            JSONObject item = list.optJSONObject(i);
            if (item == null) {
                continue;
            }
            String url = item.optString("url", "");
            if (url.isEmpty()) {
                continue;
            }
            int h = item.optInt("height", 0);
            if (fallback.isEmpty()) {
                fallback = url;
            }
            if (maxHeight <= 0 || h <= maxHeight) {
                return url;
            }
        }
        return fallback;
    }
}
