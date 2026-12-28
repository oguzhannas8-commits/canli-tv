package com.canlitv;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.*;
import com.bumptech.glide.Glide;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private String secili = "Tümü";
    private TextView durum;
    private LinearLayout chips;
    private RecyclerView liste;
    private Adapter adapter;
    private final Handler ui = new Handler(Looper.getMainLooper());

    int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    GradientDrawable kutu(int renk, int yaricap, int cerceve) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(renk); g.setCornerRadius(dp(yaricap));
        if (cerceve != 0) g.setStroke(dp(3), cerceve);
        return g;
    }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Kanal.hepsi = Kanal.oku(this);
        Kanal.aktif = new ArrayList<>(Kanal.hepsi);

        FrameLayout kok = new FrameLayout(this);
        GradientDrawable fon = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(10, 12, 28), Color.rgb(34, 16, 56), Color.rgb(12, 28, 52)});
        kok.setBackground(fon);

        LinearLayout ana = new LinearLayout(this);
        ana.setOrientation(LinearLayout.VERTICAL);
        ana.setPadding(dp(40), dp(24), dp(40), dp(8));

        LinearLayout ust = new LinearLayout(this);
        ust.setGravity(Gravity.CENTER_VERTICAL);
        TextView baslik = new TextView(this);
        baslik.setText("Canlı TV"); baslik.setTextSize(30); baslik.setTextColor(Color.WHITE);
        baslik.setTypeface(Typeface.DEFAULT_BOLD);
        durum = new TextView(this);
        durum.setTextSize(14); durum.setTextColor(Color.argb(170, 255, 255, 255));
        durum.setPadding(dp(20), dp(8), 0, 0);
        ust.addView(baslik); ust.addView(durum);
        ana.addView(ust);

        chips = new LinearLayout(this);
        chips.setPadding(0, dp(12), 0, dp(12));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        ana.addView(hs);

        liste = new RecyclerView(this);
        liste.setLayoutManager(new GridLayoutManager(this, 5));
        liste.setClipToPadding(false);
        liste.setPadding(dp(4), dp(8), dp(4), dp(40));
        adapter = new Adapter();
        liste.setAdapter(adapter);
        ana.addView(liste, new LinearLayout.LayoutParams(-1, 0, 1f));
        kok.addView(ana);
        setContentView(kok);

        kontrolEt();
    }

    // Çalışmayan kanalları bulur ve gizler; sonuç 12 saat hatırlanır.
    private void kontrolEt() {
        SharedPreferences sp = getSharedPreferences("kontrol", MODE_PRIVATE);
        if (System.currentTimeMillis() - sp.getLong("t", 0) < 12L * 3600 * 1000) {
            Set<String> ok = sp.getStringSet("ok", new HashSet<>());
            if (!ok.isEmpty()) { uygula(ok); return; }
        }
        durum.setText("Kanallar kontrol ediliyor…");
        yenile();
        final Set<String> ok = Collections.synchronizedSet(new HashSet<String>());
        final ExecutorService havuz = Executors.newFixedThreadPool(8);
        final CountDownLatch bitti = new CountDownLatch(Kanal.hepsi.size());
        for (final Kanal k : Kanal.hepsi) {
            havuz.execute(() -> {
                if (Kanal.calisiyor(k.url)) ok.add(k.url);
                bitti.countDown();
            });
        }
        new Thread(() -> {
            try { bitti.await(); } catch (InterruptedException e) { return; }
            havuz.shutdown();
            sp.edit().putLong("t", System.currentTimeMillis()).putStringSet("ok", new HashSet<>(ok)).apply();
            ui.post(() -> uygula(ok));
        }).start();
    }

    private void uygula(Set<String> ok) {
        List<Kanal> yeni = new ArrayList<>();
        for (Kanal k : Kanal.hepsi) if (ok.contains(k.url)) yeni.add(k);
        Kanal.aktif = yeni.isEmpty() ? new ArrayList<>(Kanal.hepsi) : yeni;
        durum.setText(Kanal.aktif.size() + " kanal hazır");
        yenile();
    }

    private void yenile() {
        chips.removeAllViews();
        List<String> gruplar = new ArrayList<>();
        gruplar.add("Tümü");
        for (Kanal k : Kanal.aktif) if (!gruplar.contains(k.grup)) gruplar.add(k.grup);
        if (!gruplar.contains(secili)) secili = "Tümü";
        for (final String g : gruplar) {
            final TextView c = new TextView(this);
            c.setText(g); c.setTextSize(16); c.setTextColor(Color.WHITE);
            c.setPadding(dp(22), dp(9), dp(22), dp(9));
            c.setFocusable(true);
            c.setBackground(kutu(g.equals(secili) ? Color.rgb(200, 40, 70) : Color.argb(60, 255, 255, 255), 24, 0));
            c.setOnFocusChangeListener((v, f) -> {
                v.animate().scaleX(f ? 1.1f : 1f).scaleY(f ? 1.1f : 1f).setDuration(140).start();
                c.setBackground(kutu(g.equals(secili) ? Color.rgb(200, 40, 70) : Color.argb(f ? 110 : 60, 255, 255, 255), 24, f ? Color.WHITE : 0));
            });
            c.setOnClickListener(v -> { secili = g; yenile(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.setMargins(0, dp(4), dp(12), dp(4));
            chips.addView(c, p);
        }
        adapter.filtrele();
        liste.setAlpha(0f);
        liste.animate().alpha(1f).setDuration(260).start();
    }

    class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        List<Kanal> gor = new ArrayList<>();

        void filtrele() {
            gor = new ArrayList<>();
            for (Kanal k : Kanal.aktif) if (secili.equals("Tümü") || k.grup.equals(secili)) gor.add(k);
            notifyDataSetChanged();
        }

        class VH extends RecyclerView.ViewHolder {
            ImageView logo; TextView ad;
            VH(View v, ImageView l, TextView a) { super(v); logo = l; ad = a; }
        }

        public VH onCreateViewHolder(ViewGroup p, int t) {
            LinearLayout kart = new LinearLayout(MainActivity.this);
            kart.setOrientation(LinearLayout.VERTICAL);
            kart.setGravity(Gravity.CENTER);
            kart.setPadding(dp(10), dp(10), dp(10), dp(10));
            kart.setFocusable(true);
            kart.setClickable(true);
            kart.setBackground(kutu(Color.argb(46, 255, 255, 255), 18, 0));
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(-1, dp(124));
            lp.setMargins(dp(8), dp(8), dp(8), dp(8));
            kart.setLayoutParams(lp);
            ImageView logo = new ImageView(MainActivity.this);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            kart.addView(logo, new LinearLayout.LayoutParams(-1, 0, 1f));
            TextView ad = new TextView(MainActivity.this);
            ad.setTextColor(Color.WHITE); ad.setTextSize(14); ad.setSingleLine(true);
            ad.setEllipsize(android.text.TextUtils.TruncateAt.END);
            ad.setGravity(Gravity.CENTER);
            ad.setPadding(0, dp(6), 0, 0);
            kart.addView(ad, new LinearLayout.LayoutParams(-1, -2));
            kart.setOnFocusChangeListener((v, f) -> {
                v.animate().scaleX(f ? 1.09f : 1f).scaleY(f ? 1.09f : 1f).setDuration(150).start();
                v.setElevation(f ? dp(14) : 0);
                v.setBackground(kutu(f ? Color.argb(95, 255, 255, 255) : Color.argb(46, 255, 255, 255), 18, f ? Color.WHITE : 0));
            });
            return new VH(kart, logo, ad);
        }

        public void onBindViewHolder(VH h, int pos) {
            final Kanal k = gor.get(pos);
            h.ad.setText(k.ad);
            if (k.logo.isEmpty()) h.logo.setImageDrawable(null);
            else Glide.with(MainActivity.this).load(k.logo).fitCenter().into(h.logo);
            h.itemView.setAlpha(0f);
            h.itemView.setTranslationY(dp(14));
            h.itemView.animate().alpha(1f).translationY(0).setDuration(260)
                    .setStartDelay(Math.min(pos, 15) * 25L).start();
            h.itemView.setOnClickListener(v -> {
                Kanal.aktif = new ArrayList<>(gor);
                startActivity(new Intent(MainActivity.this, PlayerActivity.class).putExtra("sira", h.getBindingAdapterPosition()));
            });
        }

        public int getItemCount() { return gor.size(); }
    }
}
