package com.xanfiend.tftoverlay;

import static org.junit.Assert.*;
import org.junit.Test;

/* Pure JVM tests for the HUD text parsers used on OCR output. */
public class HudParseTest {

    @Test public void goldFindsDigitsEvenWithCoinGlyph() {
        assertEquals(53, HudParse.gold("⛃53", 300));
        assertEquals(0, HudParse.gold("0", 300));
        assertEquals(-1, HudParse.gold("gold", 300));
        assertEquals(-1, HudParse.gold("", 300));
    }

    @Test public void goldAboveMaxIsRejected() {
        assertEquals(-1, HudParse.gold("350", 300));
        assertEquals(350, HudParse.gold("350", 999));
    }

    @Test public void levelNeedsWholeTextOneToTen() {
        assertEquals(1, HudParse.level("1"));
        assertEquals(10, HudParse.level("10"));
        assertEquals(-1, HudParse.level("0"));
        assertEquals(-1, HudParse.level("11"));
        assertEquals(-1, HudParse.level("Lv 7"));
    }

    @Test public void xpAcceptsRealStepsOnly() {
        int need = SetData.XP_TO_NEXT[4];
        assertArrayEquals(new int[]{3, need}, HudParse.xp("3/" + need));
        assertArrayEquals(new int[]{3, need}, HudParse.xp("3 / " + need));
        assertNull(HudParse.xp("3/7"));                 // 7 is not an XP step
        assertNull(HudParse.xp((need + 1) + "/" + need)); // cur above need
        assertNull(HudParse.xp("no numbers"));
    }

    @Test public void stageReadsRoundText() {
        assertEquals("3-2", HudParse.stage("Stage 3-2"));
        assertEquals("4-7", HudParse.stage("4-7"));
        assertEquals("", HudParse.stage("3-9"));   // round 9 does not exist
        assertEquals("", HudParse.stage("12-3"));  // word boundary: not a stage
        assertEquals("", HudParse.stage(""));
    }
}
