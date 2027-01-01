package com.tabsiratube.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;

import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;

/**
 * Native player: an ExoPlayer instance drawing into a SurfaceView of our own, no WebView and no
 * iframe. The rest of the screen keeps driving it through the same small command set the embedded
 * player used (play/pause, seek, mute, rate, quality), so the UI code did not have to change shape.
 */
public class NPlay {

    /** Callbacks into the watch screen; the same events the iframe bridge reports. */
    public interface Cb {
        void onPlaying();
        void onTick(double posSec, double durSec, int state);
        void onEnded();
        void onError(String reason);
    }

    private ExoPlayer p;
    private final SurfaceView surface;
    private final Cb cb;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean looping = false;
    private boolean released = false;
    private final Runnable ticker = new Runnable() {
        public void run() {
            if (released || p == null) return;
            try {
                long pos = p.getCurrentPosition();
                long dur = p.getDuration();
                int st = p.getPlaybackState() == Player.STATE_ENDED ? 0
                        : (p.isPlaying() ? 1 : 2);
                cb.onTick(pos / 1000.0, dur > 0 ? dur / 1000.0 : 0, st);
            } catch (Throwable ignored) { }
            h.postDelayed(this, 500);
        }
    };

    public NPlay(Context c, Cb cb) {
        this.cb = cb;
        this.surface = new SurfaceView(c);
        surface.setBackgroundColor(0xFF000000);
    }

    public View view() { return surface; }

    public ViewGroup.LayoutParams defaultLayout() {
        return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    /** Builds the player for a resolved video: muxed, video+audio merged, or HLS. */
    public void start(Context c, YT.Res r, long startMs, boolean autoplay) {
        try {
            p = new ExoPlayer.Builder(c).build();
            p.setVideoSurfaceView(surface);
            // Ask for the bytes with the same browser identity that resolved the stream: googlevideo
            // rejects some requests that arrive with a different user-agent.
            String ua = (r.ua != null && r.ua.length() > 0) ? r.ua
                    : "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 "
                            + "(KHTML, like Gecko) Chrome/121.0.0.0 Mobile Safari/537.36";
            androidx.media3.datasource.DefaultHttpDataSource.Factory http =
                    new androidx.media3.datasource.DefaultHttpDataSource.Factory()
                            .setUserAgent(ua)
                            .setAllowCrossProtocolRedirects(true)
                            .setConnectTimeoutMs(15000)
                            .setReadTimeoutMs(20000);
            DefaultDataSource.Factory ds = new DefaultDataSource.Factory(c, http);
            MediaSource src;
            if (r.muxed != null && r.muxed.length() > 0) {
                src = new ProgressiveMediaSource.Factory(ds).createMediaSource(MediaItem.fromUri(r.muxed));
            } else if (r.videoOnly != null && r.audioOnly != null) {
                MediaSource v = new ProgressiveMediaSource.Factory(ds).createMediaSource(MediaItem.fromUri(r.videoOnly));
                MediaSource a = new ProgressiveMediaSource.Factory(ds).createMediaSource(MediaItem.fromUri(r.audioOnly));
                src = new MergingMediaSource(v, a);
            } else if (r.hls != null && r.hls.length() > 0) {
                src = new HlsMediaSource.Factory(ds).createMediaSource(MediaItem.fromUri(r.hls));
            } else {
                cb.onError("مفيش رابط بث");
                return;
            }
            p.setMediaSource(src);
            p.setRepeatMode(looping ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
            p.addListener(new Player.Listener() {
                @Override public void onPlaybackStateChanged(int state) {
                    if (state == Player.STATE_READY) {
                        if (p != null && p.getPlayWhenReady()) cb.onPlaying();
                    } else if (state == Player.STATE_ENDED) {
                        cb.onEnded();
                    }
                }
                @Override public void onIsPlayingChanged(boolean playing) {
                    if (playing) cb.onPlaying();
                }
                @Override public void onPlayerError(PlaybackException e) {
                    cb.onError(e == null ? "خطأ تشغيل" : (e.getErrorCodeName() + ": " + e.getMessage()));
                }
            });
            p.prepare();
            if (startMs > 1000) p.seekTo(startMs);
            p.setPlayWhenReady(autoplay);
            h.postDelayed(ticker, 500);
        } catch (Throwable t) {
            cb.onError(t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    public void toggle() { if (p == null) return; p.setPlayWhenReady(!p.isPlaying()); }
    public void play() { if (p != null) p.setPlayWhenReady(true); }
    public void pause() { if (p != null) p.setPlayWhenReady(false); }
    public void seekTo(int sec) { if (p != null) p.seekTo(Math.max(0, sec) * 1000L); }
    public void seekBy(int delta) { if (p != null) p.seekTo(Math.max(0, p.getCurrentPosition() + delta * 1000L)); }
    public void mute(boolean m) { if (p != null) p.setVolume(m ? 0f : 1f); }
    public void rate(float r) { if (p != null) p.setPlaybackSpeed(r); }
    public void loop(boolean on) {
        looping = on;
        if (p != null) p.setRepeatMode(on ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
    }
    public long positionMs() { return p == null ? 0 : p.getCurrentPosition(); }
    public long durationMs() { return p == null ? 0 : p.getDuration(); }

    public void release() {
        released = true;
        h.removeCallbacksAndMessages(null);
        try { if (p != null) p.release(); } catch (Throwable ignored) { }
        p = null;
    }
}
