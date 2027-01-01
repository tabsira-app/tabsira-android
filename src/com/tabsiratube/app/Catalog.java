package com.tabsiratube.app;

import java.util.ArrayList;
import java.util.List;

/** Whitelist of channels. Only channels verified by hand: no music, no women on screen. */
public class Catalog {

    public static final String CAT_ALL = "كل المحتوى";
    public static final String[] CATEGORIES = {CAT_ALL, "تلاوة", "أحاديث", "خطب", "قصص الأنبياء", "أذكار", "تفسير"};

    private static final String[][] RAW = {
        // id, name, handle, category
        {"UCSeRAGKRNUtpxhqSl8xeMDw", "تبصرة", "@Tbsira", "أحاديث"},
        {"UCr4Kz8-cozLWzGYa1WICePw", "القناة الرسمية للشيخ الدكتور محمد حسان", "@MohamedHassan", "خطب"},
        {"UCdwmI3CAhNtmtr2Q8n44tlA", "محمد حسين يعقوب", "@MohamedHusseinYaqoub", "خطب"},
        {"UCch6Y4YgssEzMa4Q5zw4xjw", "قناة الشيخ سمير مصطفى الرسمية", "@SamirMostafa", "خطب"},
        {"UC_FFy2YxiElNMba-t-6VwTA", "أمجد سمير", "@AmjadSamir", "خطب"},
        {"UCwLgnvgp32d8bHtQljXqWeQ", "Alaa Hamed - علاء حامد", "@AlaaHamed", "خطب"},
        {"UCRw7u4Uo_C6zyoNSbBnFjmA", "يقين", "@YakeenAR", "أحاديث"},
        {"UCBDPc8JD1Uce8Ltih_vcDOg", "تذكرة", "@TazkirahAR", "أحاديث"},
        {"UCtF3YygTiodnYSw8vD3UJtQ", "قناة الشيخ محمد ابن عثيمين الرسمية", "@IbnUthaymeen", "خطب"},
        {"UCiiJRwQ0MUaQo8ZZuf18pPw", "القناة الرسمية لموقع سماحة الشيخ عبدالعزيز بن باز", "@BinBaz", "خطب"},
        {"UCi7vzSJrU3beV_6Sdgpowng", "العلامة الدكتور صالح الفوزان", "@AlFawzan", "خطب"},
        {"UCWSfNmixfPlKg9OCoqghwwg", "الشيخ عبد الرزاق البدر", "@AlBadr", "خطب"},
        {"UCtOsU834bv-MbopdxHBeKZQ", "المختصر في تفسير القرآن الكريم", "@MukhtasarTafsir", "تفسير"}
    };

    /** Channels kept in the code but not fetched: they have no public videos right now. */
    public static final java.util.Set<String> PAUSED = new java.util.HashSet<String>(java.util.Arrays.asList(
        "UCRw7u4Uo_C6zyoNSbBnFjmA",   // يقين — 0 public videos (checked 2026-12-30)
        "UCBDPc8JD1Uce8Ltih_vcDOg"    // تذكرة — 0 public videos (checked 2026-12-30)
    ));

    public static List<Model.Channel> channels() {
        List<Model.Channel> out = new ArrayList<Model.Channel>();
        for (String[] r : RAW) if (!PAUSED.contains(r[0])) out.add(new Model.Channel(r[0], r[1], r[2], r[3]));
        return out;
    }

    public static Model.Channel channel(String id) {
        for (String[] r : RAW) if (r[0].equals(id)) return new Model.Channel(r[0], r[1], r[2], r[3]);
        return null;
    }

    public static String nameOf(String id) {
        Model.Channel c = channel(id);
        return c == null ? "" : c.name;
    }
}
