package io.github.zuher5.ytrust;

import android.app.Activity;
import android.view.View;
import org.json.JSONObject;

public interface StreamEngine {
    interface Listener {
        void onStateChanged(double currentSecs, double durationSecs, boolean playing);
        void onEnded();
        void onError(String message);
    }

    View view();
    void load(JSONObject streamPacket, boolean audioOnly, int preferredQuality, float speed, boolean captionsEnabled);
    void togglePlayPause();
    void play();
    void pause();
    void seekTo(double seconds);
    void seekBy(double deltaSeconds);
    void setSpeed(float speed);
    void setPreferredQuality(int maxHeight);
    void setAudioOnly(boolean audioOnly);
    void setCaptionsEnabled(boolean enabled);
    void onHostPause(boolean keepAudioInBackground);
    void onHostResume();
    void release();
}
