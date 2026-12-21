package com.canlitv;

import android.content.Context;
import java.io.*;
import java.util.*;

class Kanal {
    final String ad, grup, url;
    Kanal(String a, String g, String u) { ad = a; grup = g; url = u; }

    static List<Kanal> oku(Context c) {
        List<Kanal> liste = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                c.getAssets().open("kanallar.m3u"), "UTF-8"))) {
            String s, ad = null, grup = "Diğer";
            while ((s = r.readLine()) != null) {
                s = s.trim();
                if (s.startsWith("#EXTINF")) {
                    ad = s.substring(s.lastIndexOf(',') + 1).trim();
                    int i = s.indexOf("group-title=\"");
                    grup = i < 0 ? "Diğer" : s.substring(i + 13, s.indexOf('"', i + 13));
                } else if (ad != null && s.startsWith("http")) {
                    liste.add(new Kanal(ad, grup, s));
                    ad = null;
                }
            }
        } catch (IOException e) {
            android.util.Log.e("CanliTV", "Liste okunamadi", e);
        }
        return liste;
    }
}
