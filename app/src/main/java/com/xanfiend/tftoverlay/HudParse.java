package com.xanfiend.tftoverlay;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure parsers for the small HUD texts OCR reads (gold, level, XP, stage). No Android calls. */
final class HudParse {
    private static final Pattern LEVEL = Pattern.compile("[1-9]|10");
    private static final Pattern STAGE = Pattern.compile("\\b([1-9])-([1-7])\\b");
    private static final Pattern XP    = Pattern.compile("\\b(\\d{1,3})\\s*/\\s*(\\d{1,3})\\b");
    private static final Pattern GOLD  = Pattern.compile("(\\d{1,3})");

    private HudParse(){}

    /** First 1-3 digit run in the text (a fused coin glyph like "⛃53" still gives 53), or -1 if none or above max. */
    static int gold(String raw, int max){
        Matcher m = GOLD.matcher(raw);
        if(!m.find()) return -1;
        int v = Integer.parseInt(m.group(1));
        return v <= max ? v : -1;
    }

    /** Whole text is a level 1-10, else -1. */
    static int level(String raw){
        return LEVEL.matcher(raw).matches() ? Integer.parseInt(raw) : -1;
    }

    /** "cur/need" where need is a real XP step and cur <= need, else null. Rejects score-like fractions. */
    static int[] xp(String raw){
        Matcher m = XP.matcher(raw);
        if(!m.find()) return null;
        int cur = Integer.parseInt(m.group(1)), need = Integer.parseInt(m.group(2));
        boolean valid = false;
        for(int x : SetData.XP_TO_NEXT) if(x == need){ valid = true; break; }
        return valid && cur <= need ? new int[]{cur, need} : null;
    }

    /** "3-2" style stage-round, or "" if none. */
    static String stage(String raw){
        Matcher m = STAGE.matcher(raw);
        return m.find() ? m.group(1) + "-" + m.group(2) : "";
    }
}
