package com.xanfiend.tftoverlay;

import android.accessibilityservice.AccessibilityService;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.widget.FrameLayout;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import static com.xanfiend.tftoverlay.OverlayService.*;

/** ITEMS tab: component combiner and traits list. Moved out of OverlayService unchanged; state it shares stays on the service (s). */
final class ItemsTab {
    private final OverlayService s;
    ItemsTab(OverlayService s){ this.s = s; }


    // ---- ITEMS TAB ----
    void buildItems(LinearLayout root){
        // instruction hint
        TextView hint=new TextView(s);
        hint.setText("Tap two components to see what they make");
        hint.setTextColor(DIM); hint.setTextSize(10); hint.setPadding(2,0,2,8); root.addView(hint);

        // 10 component chips in two rows of 5 (Frying Pan joins Spatula)
        int[][] rows={{1,2,3,4,5},{6,7,8,9,10}};
        for(int[] row : rows){
            LinearLayout r=new LinearLayout(s); r.setPadding(0,0,0,4);
            for(int i : row){
                final int ci=i; boolean selA=(s.itemA==ci); boolean selB=(s.itemB==ci);
                boolean sel=selA||selB;
                TextView chip=new TextView(s); chip.setText(ItemData.COMPONENT_SHORT[ci]);
                chip.setGravity(Gravity.CENTER); chip.setTextSize(11);
                chip.setTextColor(sel?0xFF000000:BONE);
                chip.setTypeface(null, sel?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);
                int chipBg = selA?GOLD : (selB?GREEN : CARD);
                int chipBorder = sel?0xFFFFFFFF:EDGE;
                chip.setBackground(s.ui.box(chipBg,6,chipBorder,sel?2:1));
                chip.setPadding(4,10,4,10);
                LinearLayout.LayoutParams chl=new LinearLayout.LayoutParams(0,-2,1f); chl.setMargins(3,0,3,0); chip.setLayoutParams(chl);
                chip.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
                    if(s.itemA==-1){ s.itemA=ci; }
                    else if(s.itemB==-1){ s.itemB=ci; }
                    else { s.itemA=ci; s.itemB=-1; }
                    s.showPanel();
                }});
                r.addView(chip);
            }
            // fill last row for even spacing
            if(row.length<5){ for(int k=row.length;k<5;k++){ View sp=new View(s); sp.setLayoutParams(new LinearLayout.LayoutParams(0,1,1f)); r.addView(sp); } }
            root.addView(r);
        }

        // result card
        if(s.itemA!=-1 && s.itemB!=-1){
            String result = ItemData.COMBOS[s.itemA][s.itemB];
            if(result==null) result="Unknown — verify item table";
            LinearLayout rCard=new LinearLayout(s); rCard.setOrientation(LinearLayout.VERTICAL);
            rCard.setBackground(s.ui.box(CARD,6,GOLD,2)); rCard.setPadding(14,12,14,12);
            LinearLayout.LayoutParams rcl=new LinearLayout.LayoutParams(-1,-2); rcl.setMargins(0,10,0,0); rCard.setLayoutParams(rcl);
            TextView rTop=new TextView(s);
            rTop.setText(ItemData.COMPONENT_SHORT[s.itemA]+" + "+ItemData.COMPONENT_SHORT[s.itemB]);
            rTop.setTextColor(ASH); rTop.setTextSize(11); rCard.addView(rTop);
            TextView rName=new TextView(s); rName.setText(result);
            rName.setTextColor(GOLD); rName.setTextSize(18); rName.setTypeface(null, android.graphics.Typeface.BOLD); rCard.addView(rName);
            root.addView(rCard);
        } else if(s.itemA!=-1){
            // first component selected, waiting for second
            TextView waiting=new TextView(s);
            waiting.setText("→ "+ItemData.COMPONENTS[s.itemA]+" — tap a second component");
            waiting.setTextColor(GOLD); waiting.setTextSize(12); waiting.setPadding(2,10,2,0); root.addView(waiting);
        }

        // clear button
        if(s.itemA!=-1){
            Button clear=new Button(s); clear.setText("Clear"); clear.setAllCaps(false);
            clear.setBackground(s.ui.box(CARD,6,EDGE,1)); clear.setTextColor(ASH); clear.setTextSize(12);
            clear.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ s.itemA=-1; s.itemB=-1; s.showPanel(); } });
            LinearLayout.LayoutParams brl=new LinearLayout.LayoutParams(-2,-2); brl.setMargins(0,6,0,0); clear.setLayoutParams(brl);
            root.addView(clear);
        }

        // ── MY COMPONENTS — multi-select: tap all components you're holding, see every craftable item ──
        s.ui.addSecHdr(root, "MY COMPONENTS", ASH);
        int[][] hRows={{1,2,3,4,5},{6,7,8,9,10}};
        for(int[] hRow : hRows){
            LinearLayout hr=new LinearLayout(s); hr.setPadding(0,0,0,4);
            for(int i : hRow){
                final int ci=i; boolean held=s.itemsHeld[ci];
                TextView hchip=new TextView(s); hchip.setText(ItemData.COMPONENT_SHORT[ci]);
                hchip.setGravity(Gravity.CENTER); hchip.setTextSize(11);
                hchip.setTextColor(held?0xFF000000:BONE);
                hchip.setTypeface(null, held?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);
                hchip.setBackground(s.ui.box(held?GOLD:CARD,6,held?0xFFFFFFFF:EDGE,held?2:1));
                hchip.setPadding(4,10,4,10);
                LinearLayout.LayoutParams chl=new LinearLayout.LayoutParams(0,-2,1f); chl.setMargins(3,0,3,0); hchip.setLayoutParams(chl);
                hchip.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ s.itemsHeld[ci]=!s.itemsHeld[ci]; s.showPanel(); }});
                hr.addView(hchip);
            }
            root.addView(hr);
        }
        java.util.List<Integer> heldList=new java.util.ArrayList<>();
        for(int i=1;i<=10;i++) if(s.itemsHeld[i]) heldList.add(i);
        if(!heldList.isEmpty()){
            TextView hClr=new TextView(s); hClr.setText("clear all");
            hClr.setTextColor(DIM); hClr.setTextSize(10); hClr.setPadding(2,4,2,0);
            hClr.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ java.util.Arrays.fill(s.itemsHeld,false); s.showPanel(); }});
            root.addView(hClr);
            int craftCt=0; for(int ai:heldList) for(int bi:heldList){ if(bi<ai) continue; String cr=ItemData.COMBOS[ai][bi]; if(cr!=null&&!cr.isEmpty()) craftCt++; }
            s.ui.addSecHdr(root, "CRAFTABLE  ("+craftCt+")", GOLD);
            boolean anyCraft=false;
            for(int ai : heldList){
                for(int bi : heldList){
                    if(bi<ai) continue; // each pair once (allow same component: BF+BF=IE)
                    String res=ItemData.COMBOS[ai][bi];
                    if(res==null||res.isEmpty()) continue;
                    anyCraft=true;
                    LinearLayout rc=new LinearLayout(s); rc.setOrientation(LinearLayout.HORIZONTAL); rc.setGravity(Gravity.CENTER_VERTICAL);
                    rc.setBackground(s.ui.box(CARD,6,EDGE,1)); rc.setPadding(12,8,12,8);
                    LinearLayout.LayoutParams rcl=new LinearLayout.LayoutParams(-1,-2); rcl.setMargins(0,0,0,4); rc.setLayoutParams(rcl);
                    TextView parts=new TextView(s); parts.setText(ItemData.COMPONENT_SHORT[ai]+" + "+ItemData.COMPONENT_SHORT[bi]);
                    parts.setTextColor(ASH); parts.setTextSize(10);
                    TextView arr=new TextView(s); arr.setText("  →  "); arr.setTextColor(DIM); arr.setTextSize(12);
                    TextView nm=new TextView(s); nm.setText(res);
                    nm.setTextColor(GOLD); nm.setTextSize(13); nm.setTypeface(null,android.graphics.Typeface.BOLD);
                    nm.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
                    rc.addView(parts); rc.addView(arr); rc.addView(nm); root.addView(rc);
                }
            }
            if(!anyCraft){
                TextView noItems=new TextView(s); noItems.setText("no items from these components");
                noItems.setTextColor(DIM); noItems.setTextSize(11); noItems.setPadding(2,4,2,0); root.addView(noItems);
            }
        }

        // traits section
        TextView tdiv=new TextView(s);
        tdiv.setText("❦ · ⋆ · ❦ · ⋆ · ❦ · ⋆ · ❦");
        tdiv.setTextColor(EDGE); tdiv.setTextSize(9); tdiv.setGravity(Gravity.CENTER); tdiv.setPadding(0,14,0,4);
        root.addView(tdiv);

        s.ui.addSecHdr(root, "TRAITS  ("+TraitData.TRAITS.length+")", GOLD);

        for(String[] tr : TraitData.TRAITS){
            LinearLayout tRow=new LinearLayout(s); tRow.setGravity(Gravity.CENTER_VERTICAL);
            tRow.setBackground(s.ui.box(CARD,6,EDGE,1)); tRow.setPadding(10,8,10,8);
            LinearLayout.LayoutParams trl=new LinearLayout.LayoutParams(-1,-2); trl.setMargins(0,0,0,4); tRow.setLayoutParams(trl);
            TextView tName=new TextView(s); tName.setText(tr[0]);
            tName.setTextColor(BONE); tName.setTextSize(12); tName.setTypeface(null, android.graphics.Typeface.BOLD);
            tName.setLayoutParams(new LinearLayout.LayoutParams(0,-2,2.2f));
            TextView tBps=new TextView(s); tBps.setText(tr[1]);
            tBps.setTextColor(GOLD); tBps.setTextSize(11);
            tBps.setLayoutParams(new LinearLayout.LayoutParams(0,-2,2f));
            TextView tEff=new TextView(s); tEff.setText(tr[2]);
            tEff.setTextColor(ASH); tEff.setTextSize(10);
            tEff.setLayoutParams(new LinearLayout.LayoutParams(0,-2,3f));
            tRow.addView(tName); tRow.addView(tBps); tRow.addView(tEff);
            root.addView(tRow);
        }
    }

}
