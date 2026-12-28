package com.canlitv;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;

class Kanal {
    final String ad, grup, logo, url;
    Kanal(String a, String g, String l, String u) { ad = a; grup = g; logo = l; url = u; }

    static List<Kanal> hepsi = new ArrayList<>();
    static List<Kanal> aktif = new ArrayList<>();

    static List<Kanal> oku(Context c) {
        File f = new File(c.getFilesDir(), "ozel.m3u");
        try (InputStream in = f.exists() ? new FileInputStream(f) : c.getAssets().open("kanallar.m3u")) {
            return ayristir(in);
        } catch (IOException e) { android.util.Log.e("CanliTV", "Liste okunamadi", e); }
        return new ArrayList<>();
    }

    static List<Kanal> ayristir(InputStream girdi) {
        List<Kanal> liste = new ArrayList<>();
        Pattern pg = Pattern.compile("group-title=\"([^\"]*)\""), pl = Pattern.compile("tvg-logo=\"([^\"]*)\"");
        try (BufferedReader r = new BufferedReader(new InputStreamReader(girdi, "UTF-8"))) {
            String s, ad = null, grup = "Genel", logo = "";
            while ((s = r.readLine()) != null) {
                s = s.trim();
                if (s.startsWith("#EXTINF")) {
                    ad = s.substring(s.lastIndexOf(',') + 1).trim();
                    Matcher m = pg.matcher(s); grup = m.find() ? m.group(1) : "Genel";
                    m = pl.matcher(s); logo = m.find() ? m.group(1) : "";
                } else if (ad != null && s.startsWith("http")) {
                    liste.add(new Kanal(ad, grup, logo, s));
                    ad = null;
                }
            }
        } catch (IOException e) { android.util.Log.e("CanliTV", "Liste okunamadi", e); }
        return liste;
    }

    /** Yayın gerçekten açılıyor mu? (cihazın kendi internetinden denenir) */
    static boolean calisiyor(String adres) {
        try {
            for (int i = 0; i < 4; i++) {
                HttpURLConnection h = (HttpURLConnection) new URL(adres).openConnection();
                h.setConnectTimeout(5000); h.setReadTimeout(6000);
                h.setInstanceFollowRedirects(false);
                h.setRequestProperty("User-Agent", "Mozilla/5.0");
                int kod = h.getResponseCode();
                if (kod >= 300 && kod < 400) {
                    String yeni = h.getHeaderField("Location"); h.disconnect();
                    if (yeni == null) return false;
                    adres = new URL(new URL(adres), yeni).toString();
                    continue;
                }
                if (kod != 200) { h.disconnect(); return false; }
                if (adres.contains(".m3u8")) {
                    byte[] b = new byte[512];
                    int n = h.getInputStream().read(b);
                    h.disconnect();
                    return n > 0 && new String(b, 0, n).contains("#EXTM3U");
                }
                h.disconnect();
                return true;
            }
        } catch (Exception e) { /* açılmadı */ }
        return false;
    }
}
