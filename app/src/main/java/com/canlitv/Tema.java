package com.canlitv;

import android.content.Context;
import android.graphics.Color;

class Tema {
    static final String[] AD = {"Gece", "Okyanus", "Gün Batımı", "Siyah"};
    static final int[][] FON = {
        {Color.rgb(10, 12, 28), Color.rgb(34, 16, 56), Color.rgb(12, 28, 52)},
        {Color.rgb(4, 24, 40), Color.rgb(8, 64, 84), Color.rgb(6, 40, 60)},
        {Color.rgb(36, 10, 18), Color.rgb(84, 28, 30), Color.rgb(52, 20, 40)},
        {Color.BLACK, Color.rgb(12, 12, 12), Color.BLACK}};
    static final int[] VURGU = {Color.rgb(200, 40, 70), Color.rgb(0, 150, 170), Color.rgb(230, 110, 40), Color.rgb(110, 110, 240)};

    static int sec(Context c) { return c.getSharedPreferences("ayar", 0).getInt("tema", 0) % AD.length; }
    static void kaydet(Context c, int i) { c.getSharedPreferences("ayar", 0).edit().putInt("tema", i).apply(); }
}
