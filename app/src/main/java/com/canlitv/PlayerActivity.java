package com.canlitv;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Toast;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import java.util.List;

public class PlayerActivity extends Activity {
    private ExoPlayer oynatici;
    private PlayerView ekran;
    private List<Kanal> kanallar;
    private int sira;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ekran = new PlayerView(this);
        ekran.setUseController(false);
        setContentView(ekran);
        kanallar = Kanal.oku(this);
        sira = getIntent().getIntExtra("sira", 0);
    }

    protected void onStart() {
        super.onStart();
        oynatici = new ExoPlayer.Builder(this).build();
        oynatici.addListener(new Player.Listener() {
            public void onPlayerError(PlaybackException e) {
                Toast.makeText(PlayerActivity.this, "Kanal açılamadı", Toast.LENGTH_LONG).show();
            }
        });
        ekran.setPlayer(oynatici);
        ac();
    }

    private void ac() {
        Kanal k = kanallar.get(sira);
        oynatici.setMediaItem(MediaItem.fromUri(k.url));
        oynatici.prepare();
        oynatici.play();
        Toast.makeText(this, k.ad, Toast.LENGTH_SHORT).show();
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        int t = e.getKeyCode();
        if (t == KeyEvent.KEYCODE_DPAD_UP || t == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                int yon = t == KeyEvent.KEYCODE_DPAD_UP ? 1 : -1;
                sira = (sira + yon + kanallar.size()) % kanallar.size();
                ac();
            }
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    protected void onStop() {
        super.onStop();
        oynatici.release();
    }
}
