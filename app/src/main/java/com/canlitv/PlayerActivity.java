package com.canlitv;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import java.util.List;

public class PlayerActivity extends Activity {
    private ExoPlayer oynatici;
    private PlayerView ekran;
    private List<Kanal> kanallar;
    private int sira;
    private LinearLayout bilgi;
    private TextView no, ad, mesaj;
    private ProgressBar bekle;
    private int deneme = 0, uykuSira = 0;
    private static final int[] UYKU = {0, 30, 60, 90};
    private final Runnable uyku = this::finishAffinity;
    private final Runnable tekrar = () -> { if (oynatici != null) { oynatici.prepare(); oynatici.play(); } };
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable gizle = () -> bilgi.animate().alpha(0f).translationY(60).setDuration(350).start();

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        kanallar = Kanal.aktif;
        sira = getIntent().getIntExtra("sira", 0);

        FrameLayout kok = new FrameLayout(this);
        kok.setBackgroundColor(Color.BLACK);
        ekran = new PlayerView(this);
        ekran.setUseController(false);
        kok.addView(ekran);

        bekle = new ProgressBar(this);
        kok.addView(bekle, new FrameLayout.LayoutParams(110, 110, Gravity.CENTER));

        mesaj = new TextView(this);
        mesaj.setTextColor(Color.WHITE); mesaj.setTextSize(20); mesaj.setGravity(Gravity.CENTER);
        mesaj.setVisibility(View.GONE);
        kok.addView(mesaj, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        bilgi = new LinearLayout(this);
        bilgi.setGravity(Gravity.CENTER_VERTICAL);
        bilgi.setPadding(48, 28, 48, 28);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{Color.argb(230, 0, 0, 0), Color.TRANSPARENT});
        bilgi.setBackground(g);
        no = new TextView(this);
        no.setTextColor(Color.rgb(255, 80, 100)); no.setTextSize(34); no.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        ad = new TextView(this);
        ad.setTextColor(Color.WHITE); ad.setTextSize(26); ad.setPadding(28, 0, 0, 0);
        bilgi.addView(no); bilgi.addView(ad);
        kok.addView(bilgi, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(kok);
    }

    protected void onStart() {
        super.onStart();
        oynatici = new ExoPlayer.Builder(this).build();
        oynatici.addListener(new Player.Listener() {
            public void onPlaybackStateChanged(int s) {
                bekle.setVisibility(s == Player.STATE_BUFFERING ? View.VISIBLE : View.GONE);
                if (s == Player.STATE_READY) { mesaj.setVisibility(View.GONE); deneme = 0; }
            }
            public void onPlayerError(PlaybackException e) {
                if (deneme < 3) {
                    deneme++;
                    mesaj.setText("Yeniden bağlanılıyor… (" + deneme + "/3)");
                    mesaj.setVisibility(View.VISIBLE);
                    h.postDelayed(tekrar, 2000);
                    return;
                }
                bekle.setVisibility(View.GONE);
                mesaj.setText("Bu kanal şu an açılmıyor\nYukarı / aşağı ile başka kanala geçebilirsin");
                mesaj.setVisibility(View.VISIBLE);
            }
        });
        ekran.setPlayer(oynatici);
        ac();
    }

    private void ac() {
        Kanal k = kanallar.get(sira);
        mesaj.setVisibility(View.GONE);
        deneme = 0;
        h.removeCallbacks(tekrar);
        getSharedPreferences("ayar", MODE_PRIVATE).edit().putString("son", k.url).apply();
        oynatici.setMediaItem(MediaItem.fromUri(k.url));
        oynatici.prepare();
        oynatici.play();
        no.setText(String.valueOf(sira + 1));
        ad.setText(k.ad);
        h.removeCallbacks(gizle);
        bilgi.setTranslationY(60);
        bilgi.animate().alpha(1f).translationY(0).setDuration(280).start();
        h.postDelayed(gizle, 3500);
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        int t = e.getKeyCode();
        boolean yukari = t == KeyEvent.KEYCODE_DPAD_UP || t == KeyEvent.KEYCODE_CHANNEL_UP;
        boolean asagi = t == KeyEvent.KEYCODE_DPAD_DOWN || t == KeyEvent.KEYCODE_CHANNEL_DOWN;
        if (t == KeyEvent.KEYCODE_MENU) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                uykuSira = (uykuSira + 1) % UYKU.length;
                h.removeCallbacks(uyku);
                if (UYKU[uykuSira] > 0) h.postDelayed(uyku, UYKU[uykuSira] * 60000L);
                Toast.makeText(this, UYKU[uykuSira] == 0 ? "Uyku zamanlayıcı kapalı" : UYKU[uykuSira] + " dakika sonra kapanacak", Toast.LENGTH_SHORT).show();
            }
            return true;
        }
        if (yukari || asagi || t == KeyEvent.KEYCODE_DPAD_CENTER || t == KeyEvent.KEYCODE_ENTER) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                if (yukari || asagi) sira = (sira + (yukari ? 1 : -1) + kanallar.size()) % kanallar.size();
                ac();
            }
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    protected void onDestroy() { super.onDestroy(); h.removeCallbacks(uyku); }

    protected void onStop() {
        super.onStop();
        h.removeCallbacks(gizle);
        h.removeCallbacks(tekrar);
        oynatici.release();
    }
}
