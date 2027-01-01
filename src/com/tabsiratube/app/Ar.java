package com.tabsiratube.app;

/** Normalises Arabic text so search matches أ/ا/إ, ة/ه, ى/ي and ignores diacritics. */
public class Ar {
    public static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x064B && c <= 0x065F) continue;      // tashkeel
            if (c == 0x0640) continue;                      // tatweel
            if (c == 'أ' || c == 'إ' || c == 'آ' || c == 'ٱ') c = 'ا';
            else if (c == 'ة') c = 'ه';
            else if (c == 'ى') c = 'ي';
            else if (c == 'ؤ') c = 'و';
            else if (c == 'ئ') c = 'ي';
            b.append(c);
        }
        String out = b.toString().toLowerCase();
        out = out.replace("ابن ", "بن ").replace("ابن", "بن");
        out = out.replace("  ", " ").trim();
        StringBuilder r = new StringBuilder();
        String[] parts = out.split(" ");
        for (int i = 0; i < parts.length; i++) {
            String w = parts[i];
            if (w.length() > 3 && w.startsWith("ال")) w = w.substring(2);
            if (i > 0) r.append(' ');
            r.append(w);
        }
        return r.toString();
    }
}
