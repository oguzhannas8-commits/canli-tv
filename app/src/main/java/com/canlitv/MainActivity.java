package com.canlitv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout ana = new LinearLayout(this);
        ana.setOrientation(LinearLayout.VERTICAL);
        ana.setPadding(48, 32, 48, 32);
        ana.addView(yazi("Canlı TV", 32));

        List<Kanal> kanallar = Kanal.oku(this);
        Map<String, LinearLayout> satirlar = new HashMap<>();
        for (int i = 0; i < kanallar.size(); i++) {
            Kanal k = kanallar.get(i);
            LinearLayout satir = satirlar.get(k.grup);
            if (satir == null) {
                ana.addView(yazi(k.grup, 20));
                satir = new LinearLayout(this);
                satir.setPadding(8, 8, 8, 8);
                HorizontalScrollView kaydir = new HorizontalScrollView(this);
                kaydir.addView(satir);
                ana.addView(kaydir);
                satirlar.put(k.grup, satir);
            }
            final int sira = i;
            Button d = new Button(this);
            d.setText(k.ad);
            d.setTextColor(Color.WHITE);
            d.setTextSize(18);
            d.setBackground(kutu(false));
            d.setOnFocusChangeListener((v, secili) -> v.setBackground(kutu(secili)));
            d.setOnClickListener(v -> startActivity(
                    new Intent(this, PlayerActivity.class).putExtra("sira", sira)));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(300, 140);
            p.setMargins(0, 0, 24, 0);
            satir.addView(d, p);
        }
        ScrollView s = new ScrollView(this);
        s.setBackgroundColor(Color.rgb(15, 17, 26));
        s.addView(ana);
        setContentView(s);
    }

    private TextView yazi(String metin, int boyut) {
        TextView t = new TextView(this);
        t.setText(metin);
        t.setTextSize(boyut);
        t.setTextColor(Color.WHITE);
        t.setPadding(8, 16, 0, 8);
        return t;
    }

    private GradientDrawable kutu(boolean secili) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(secili ? Color.rgb(190, 30, 45) : Color.rgb(40, 44, 62));
        g.setCornerRadius(16);
        if (secili) g.setStroke(5, Color.WHITE);
        return g;
    }
}
