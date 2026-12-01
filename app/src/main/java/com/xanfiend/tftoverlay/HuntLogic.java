package com.xanfiend.tftoverlay;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pure decisions for THE HUNT (auto-buy) — no Android types, so they are unit-tested. */
final class HuntLogic {
    private HuntLogic(){}

    /** A re-roll swaps all 5 cards; OCR noise adds at most one stray name. */
    static final int REROLL_NEW_NAMES = 2;

    /**
     * How many of the `taps` taps on `name` really bought a card, judged from the
     * shop read when the tap was decided (`before`) and the read after it settled
     * (`after`). Returns -1 when the shop was re-rolled in between: a missing name
     * then proves nothing, so the caller must not count a buy.
     */
    static int bought(List<String> before, List<String> after, String name, int taps){
        Map<String,Integer> b=count(before), a=count(after);
        int fresh=0;
        for(Map.Entry<String,Integer> e : a.entrySet()){
            Integer was=b.get(e.getKey());
            fresh+=Math.max(0, e.getValue()-(was==null?0:was));
        }
        if(fresh>=REROLL_NEW_NAMES) return -1;
        Integer was=b.get(name), now=a.get(name);
        int gone=(was==null?0:was)-(now==null?0:now);
        return Math.max(0, Math.min(taps, gone));
    }

    private static Map<String,Integer> count(List<String> names){
        Map<String,Integer> m=new HashMap<>();
        for(String n : names){ Integer c=m.get(n); m.put(n, c==null?1:c+1); }
        return m;
    }
}
