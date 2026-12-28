package com.canlitv;

import android.app.Activity;
import android.app.AlertDialog;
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
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private String secili = "Tümü", arama = "";
    private boolean kontrolde = false;
    private TextView durum, kur;
    private LinearLayout chips;
    private RecyclerView liste;
    private Adapter adapter;
    private GradientDrawable fon;
    private SharedPreferences ayar;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable kurGorevi = this::kurCek;

    int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    GradientDrawable kutu(int renk, int yaricap, int cerceve) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(renk); g.setCornerRadius(dp(yaricap));
        if (cerceve != 0) g.setStroke(dp(3), cerceve);
        return g;
    }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ayar = getSharedPreferences("ayar", MODE_PRIVATE);
        Kanal.hepsi = Kanal.oku(this);
        Kanal.aktif = new ArrayList<>(Kanal.hepsi);

        FrameLayout kok = new FrameLayout(this);
        fon = new GradientDrawable(GradientDrawable.Orientation.TL_BR, Tema.FON[Tema.sec(this)]);
        kok.setBackground(fon);

        LinearLayout ana = new LinearLayout(this);
        ana.setOrientation(LinearLayout.VERTICAL);
        ana.setPadding(dp(40), dp(20), dp(40), dp(8));

        LinearLayout ust = new LinearLayout(this);
        ust.setGravity(Gravity.CENTER_VERTICAL);
        TextView baslik = new TextView(this);
        baslik.setText("Canlı TV"); baslik.setTextSize(30); baslik.setTextColor(Color.WHITE);
        baslik.setTypeface(Typeface.DEFAULT_BOLD);
        durum = new TextView(this);
        durum.setTextSize(14); durum.setTextColor(Color.argb(170, 255, 255, 255));
        durum.setPadding(dp(20), dp(8), 0, 0);
        View bosluk = new View(this);
        kur = new TextView(this);
        kur.setTextSize(16); kur.setTextColor(Color.WHITE);
        kur.setText(ayar.getString("kur", ""));
        kur.setPadding(0, 0, dp(24), 0);
        TextClock saat = new TextClock(this);
        saat.setFormat24Hour("HH:mm"); saat.setFormat12Hour("HH:mm");
        saat.setTextSize(30); saat.setTextColor(Color.WHITE); saat.setTypeface(Typeface.DEFAULT_BOLD);
        ust.addView(baslik); ust.addView(durum);
        ust.addView(bosluk, new LinearLayout.LayoutParams(0, 1, 1f));
        ust.addView(kur); ust.addView(saat);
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
        kurCek();

        // Son izlenen kanaldan devam
        String son = ayar.getString("son", null);
        if (b == null && son != null) {
            for (int i = 0; i < Kanal.aktif.size(); i++) {
                if (Kanal.aktif.get(i).url.equals(son)) {
                    startActivity(new Intent(this, PlayerActivity.class).putExtra("sira", i));
                    break;
                }
            }
        }
    }

    protected void onDestroy() { super.onDestroy(); ui.removeCallbacks(kurGorevi); }

    protected void onResume() { super.onResume(); adapter.notifyDataSetChanged(); }

    // ---------- Dolar / Euro ----------
    private void kurCek() {
        new Thread(() -> {
            try {
                HttpURLConnection h = (HttpURLConnection) new URL("https://open.er-api.com/v6/latest/USD").openConnection();
                h.setConnectTimeout(8000); h.setReadTimeout(8000);
                BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream()));
                StringBuilder sb = new StringBuilder(); String s;
                while ((s = r.readLine()) != null) sb.append(s);
                JSONObject j = new JSONObject(sb.toString()).getJSONObject("rates");
                double t = j.getDouble("TRY"), e = j.getDouble("EUR");
                final String m = String.format(new Locale("tr"), "USD %.2f  •  EUR %.2f", t, t / e);
                ayar.edit().putString("kur", m).apply();
                ui.post(() -> kur.setText(m));
            } catch (Exception e) { /* eski değer kalır */ }
        }).start();
        ui.postDelayed(kurGorevi, 30 * 60 * 1000L);
    }

    // ---------- Çalışmayan kanalları ele ----------
    private void kontrolEt() {
        SharedPreferences sp = getSharedPreferences("kontrol", MODE_PRIVATE);
        if (System.currentTimeMillis() - sp.getLong("t", 0) < 12L * 3600 * 1000) {
            Set<String> ok = sp.getStringSet("ok", new HashSet<>());
            if (!ok.isEmpty()) { uygula(ok); return; }
        }
        kontrolde = true;
        yenile();
        final Set<String> ok = Collections.synchronizedSet(new HashSet<String>());
        final ExecutorService havuz = Executors.newFixedThreadPool(8);
        final List<Kanal> hedef = new ArrayList<>(Kanal.hepsi);
        final CountDownLatch bitti = new CountDownLatch(hedef.size());
        for (final Kanal k : hedef) {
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
        kontrolde = false;
        List<Kanal> yeni = new ArrayList<>();
        for (Kanal k : Kanal.hepsi) if (ok.contains(k.url)) yeni.add(k);
        Kanal.aktif = yeni.isEmpty() ? new ArrayList<>(Kanal.hepsi) : yeni;
        yenile();
    }

    // ---------- Arayüz ----------
    private Set<String> favoriler() { return new HashSet<>(ayar.getStringSet("fav", new HashSet<String>())); }

    private TextView dugme(String t, final boolean vurgulu, View.OnClickListener o) {
        final TextView c = new TextView(this);
        final int vurgu = Tema.VURGU[Tema.sec(this)];
        c.setText(t); c.setTextSize(16); c.setTextColor(Color.WHITE);
        c.setPadding(dp(22), dp(9), dp(22), dp(9));
        c.setFocusable(true);
        c.setBackground(kutu(vurgulu ? vurgu : Color.argb(60, 255, 255, 255), 24, 0));
        c.setOnFocusChangeListener((v, f) -> {
            v.animate().scaleX(f ? 1.1f : 1f).scaleY(f ? 1.1f : 1f).setDuration(140).start();
            c.setBackground(kutu(vurgulu ? vurgu : Color.argb(f ? 110 : 60, 255, 255, 255), 24, f ? Color.WHITE : 0));
        });
        c.setOnClickListener(o);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(0, dp(4), dp(12), dp(4));
        chips.addView(c, p);
        return c;
    }

    private void yenile() {
        fon.setColors(Tema.FON[Tema.sec(this)]);
        chips.removeAllViews();
        List<String> gruplar = new ArrayList<>();
        gruplar.add("Tümü");
        if (!favoriler().isEmpty()) gruplar.add("Favoriler");
        for (Kanal k : Kanal.aktif) if (!gruplar.contains(k.grup)) gruplar.add(k.grup);
        if (!gruplar.contains(secili)) secili = "Tümü";
        for (final String g : gruplar) {
            dugme(g, g.equals(secili), v -> { secili = g; yenile(); });
        }
        dugme("Ara", false, v -> aramaAc());
        dugme("Tema: " + Tema.AD[Tema.sec(this)], false, v -> { Tema.kaydet(this, (Tema.sec(this) + 1) % Tema.AD.length); yenile(); });
        dugme("Liste Ekle", false, v -> listeAc());
        adapter.filtrele();
        liste.setAlpha(0f);
        liste.animate().alpha(1f).setDuration(260).start();
    }

    private void durumGuncelle() {
        if (kontrolde) durum.setText("Kanallar kontrol ediliyor…");
        else durum.setText(adapter.gor.size() + " kanal" + (arama.isEmpty() ? "" : "  •  \"" + arama + "\""));
    }

    private void aramaAc() {
        final EditText e = new EditText(this);
        e.setText(arama); e.setSingleLine(true); e.setHint("Kanal adı");
        new AlertDialog.Builder(this).setTitle("Kanal ara").setView(e)
                .setPositiveButton("Ara", (d, w) -> { arama = e.getText().toString().trim(); secili = "Tümü"; yenile(); })
                .setNeutralButton("Temizle", (d, w) -> { arama = ""; yenile(); })
                .setNegativeButton("İptal", null).show();
    }

    private void listeAc() {
        final EditText e = new EditText(this);
        e.setSingleLine(true); e.setHint("https://.../liste.m3u");
        e.setText(ayar.getString("liste_url", ""));
        new AlertDialog.Builder(this).setTitle("Kendi M3U liste adresin").setView(e)
                .setPositiveButton("Ekle", (d, w) -> listeIndir(e.getText().toString().trim()))
                .setNeutralButton("Varsayılan liste", (d, w) -> {
                    new File(getFilesDir(), "ozel.m3u").delete();
                    ayar.edit().remove("liste_url").apply();
                    listeYenile();
                })
                .setNegativeButton("İptal", null).show();
    }

    private void listeIndir(final String adres) {
        if (!adres.startsWith("http")) { Toast.makeText(this, "Adres http ile başlamalı", Toast.LENGTH_LONG).show(); return; }
        Toast.makeText(this, "Liste indiriliyor…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(adres).openConnection();
                h.setConnectTimeout(10000); h.setReadTimeout(15000);
                h.setRequestProperty("User-Agent", "Mozilla/5.0");
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                try (InputStream in = h.getInputStream()) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) > 0) { bo.write(buf, 0, n); if (bo.size() > 8_000_000) throw new IOException("Çok büyük"); }
                }
                if (!bo.toString("UTF-8").contains("#EXTM3U")) throw new IOException("Geçersiz liste");
                try (FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), "ozel.m3u"))) { fo.write(bo.toByteArray()); }
                ayar.edit().putString("liste_url", adres).apply();
                ui.post(this::listeYenile);
            } catch (Exception ex) {
                ui.post(() -> Toast.makeText(this, "Liste indirilemedi", Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void listeYenile() {
        getSharedPreferences("kontrol", MODE_PRIVATE).edit().clear().apply();
        Kanal.hepsi = Kanal.oku(this);
        Kanal.aktif = new ArrayList<>(Kanal.hepsi);
        secili = "Tümü";
        kontrolEt();
    }

    class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        List<Kanal> gor = new ArrayList<>();

        void filtrele() {
            gor = new ArrayList<>();
            Set<String> fav = favoriler();
            Locale tr = new Locale("tr");
            String q = arama.toLowerCase(tr);
            for (Kanal k : Kanal.aktif) {
                boolean grupOk = secili.equals("Tümü") || (secili.equals("Favoriler") ? fav.contains(k.url) : k.grup.equals(secili));
                if (grupOk && (q.isEmpty() || k.ad.toLowerCase(tr).contains(q))) gor.add(k);
            }
            notifyDataSetChanged();
            durumGuncelle();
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
            h.ad.setText((favoriler().contains(k.url) ? "★ " : "") + k.ad);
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
            h.itemView.setOnLongClickListener(v -> {
                Set<String> fav = favoriler();
                boolean eklendi = fav.add(k.url);
                if (!eklendi) fav.remove(k.url);
                ayar.edit().putStringSet("fav", fav).apply();
                Toast.makeText(MainActivity.this, eklendi ? "Favorilere eklendi" : "Favorilerden çıkarıldı", Toast.LENGTH_SHORT).show();
                if (secili.equals("Favoriler") || fav.size() <= 1) yenile(); else notifyItemChanged(h.getBindingAdapterPosition());
                return true;
            });
        }

        public int getItemCount() { return gor.size(); }
    }
}
