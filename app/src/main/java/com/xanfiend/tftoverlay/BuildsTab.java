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

/** BUILDS tab: per-champion meta items, summary, and the augments list. Moved out of OverlayService unchanged; state it shares stays on the service (s). */
final class BuildsTab {
    private final OverlayService svc;
    private final Ui ui;
    BuildsTab(OverlayService svc){ this.svc = svc; this.ui = svc.ui; }

    private String augFilter = ""; // ""=all, "S"/"A"/"B"/"C"=tier
    private java.util.List<String> augCompare = new java.util.ArrayList<>();
    // ---- BUILDS TAB: tap a champion -> the items that are meta on them ----
    // meta data is per-set: flag it when the bundled snapshot is for a different set than the live roster
    // also stale when the synced setdata.json names a newer live patch than the snapshot
    static boolean metaStale(String label, String patch){
        if(!SetData.SET_NAME.startsWith(label.split(" \u00b7 ")[0])) return true;
        return !SetData.PATCH.isEmpty() && !patch.isEmpty() && !SetData.PATCH.equals(patch);
    }

    void buildBuilds(LinearLayout root){
        svc.ui.addSecHdr(root, "⚔ META BUILDS", GOLD);

        TextView intro=new TextView(svc);
        intro.setText("Tap a champion for the items that carry on them this patch.  ✦ = meta itemizer · letter = unit tier (S best).");
        intro.setTextColor(ASH); intro.setTextSize(10); intro.setLineSpacing(2,1f); intro.setPadding(2,0,2,2);
        root.addView(intro);

        TextView patch=new TextView(svc);
        boolean stale=metaStale(ChampItemData.SET_LABEL, ChampItemData.PATCH);
        patch.setText(stale
                ? "OUTDATED \u2014 snapshot is "+ChampItemData.SET_LABEL+" patch "+ChampItemData.PATCH+", live is "+SetData.SET_NAME.split(" - ")[0]+(SetData.PATCH.isEmpty()?"":" patch "+SetData.PATCH)+". Tiers and items are a rough guide only."
                : "meta snapshot · patch "+ChampItemData.PATCH+" · verify vs your live tier list");
        patch.setTextColor(stale?GOLD:DIM); patch.setTextSize(9); patch.setPadding(2,0,2,8);
        root.addView(patch);

        // detail card for the currently selected champion
        if(svc.buildSel!=null){
            final int cost=Pool.costOf(svc.buildSel);
            ChampItemData.Build b=ChampItemData.get(svc.buildSel);
            LinearLayout card=new LinearLayout(svc); card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(svc.ui.box(CARD,10, b!=null?GOLD:EDGE, 2)); card.setPadding(14,12,14,12);
            LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,-2); cl.setMargins(0,2,0,10); card.setLayoutParams(cl);

            LinearLayout hdr=new LinearLayout(svc); hdr.setOrientation(LinearLayout.HORIZONTAL); hdr.setGravity(Gravity.CENTER_VERTICAL);
            TextView nm=new TextView(svc); nm.setText(svc.buildSel);
            nm.setTextColor(BONE); nm.setTextSize(17); nm.setTypeface(null,android.graphics.Typeface.BOLD);
            nm.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
            hdr.addView(nm);
            TextView pip=new TextView(svc); pip.setText(cost+"◈");
            pip.setTextColor(COSTC[cost]); pip.setTextSize(14); pip.setTypeface(null,android.graphics.Typeface.BOLD);
            hdr.addView(pip);
            String selTier=ChampItemData.tierOf(svc.buildSel);
            if(!selTier.isEmpty()){
                TextView tb=new TextView(svc); tb.setText(selTier);
                tb.setTextColor(0xFF000000); tb.setTextSize(12); tb.setTypeface(null,android.graphics.Typeface.BOLD);
                tb.setGravity(Gravity.CENTER);
                tb.setBackground(svc.ui.box(svc.tierColor(selTier),5,svc.tierColor(selTier),0)); tb.setPadding(13,4,13,4);
                LinearLayout.LayoutParams tbl=new LinearLayout.LayoutParams(-2,-2); tbl.setMargins(10,0,0,0); tb.setLayoutParams(tbl);
                hdr.addView(tb);
            }
            card.addView(hdr);

            if(b!=null){
                TextView role=new TextView(svc); role.setText(b.role+"  ·  "+b.comp);
                role.setTextColor(GOLD); role.setTextSize(11); role.setTypeface(null,android.graphics.Typeface.BOLD);
                role.setPadding(0,4,0,9); card.addView(role);

                for(int i=0;i<b.items.length;i++){
                    boolean bis=(i==0);
                    LinearLayout irow=new LinearLayout(svc); irow.setOrientation(LinearLayout.HORIZONTAL); irow.setGravity(Gravity.CENTER_VERTICAL);
                    irow.setBackground(svc.ui.box(bis?0xFF1A1400:VOID,6,bis?GOLD:EDGE,bis?2:1)); irow.setPadding(11,10,11,10);
                    LinearLayout.LayoutParams irl=new LinearLayout.LayoutParams(-1,-2); irl.setMargins(0,0,0,4); irow.setLayoutParams(irl);
                    TextView it=new TextView(svc); it.setText("◆  "+b.items[i]);
                    it.setTextColor(bis?GOLD:BONE); it.setTextSize(13);
                    it.setTypeface(null, bis?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);
                    it.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
                    irow.addView(it);
                    if(bis){
                        TextView tag=new TextView(svc); tag.setText("BIS");
                        tag.setTextColor(0xFF000000); tag.setTextSize(9); tag.setTypeface(null,android.graphics.Typeface.BOLD);
                        tag.setBackground(svc.ui.box(GOLD,4,GOLD,0)); tag.setPadding(8,3,8,3); irow.addView(tag);
                    }
                    card.addView(irow);
                }
                if(b.note!=null && !b.note.isEmpty()){
                    TextView note=new TextView(svc); note.setText("✦  "+b.note);
                    note.setTextColor(ASH); note.setTextSize(10); note.setLineSpacing(3,1f); note.setPadding(0,7,0,0);
                    card.addView(note);
                }
            } else {
                TextView fb=new TextView(svc);
                String tip = cost<=2
                    ? "No meta build this patch — at 1-2 cost it's usually a trait-bot or reroll piece. Hold your items for your comp's marked carry (✦). If it must tank, slam Warmog's / Bramble / Gargoyle."
                    : "No meta build this patch. Itemize your comp's marked carry (✦) instead. AP backline flexes Blue Buff / Jeweled Gauntlet / Deathcap; frontline wants Warmog's / Bramble / Gargoyle.";
                fb.setText(tip);
                fb.setTextColor(ASH); fb.setTextSize(11); fb.setLineSpacing(3,1f); fb.setPadding(0,8,0,2);
                card.addView(fb);
            }
            root.addView(card);
        } else {
            TextView pick=new TextView(svc);
            pick.setText("— pick a champion below —");
            pick.setTextColor(DIM); pick.setTextSize(10); pick.setGravity(Gravity.CENTER); pick.setPadding(0,4,0,8);
            root.addView(pick);
        }

        // champion picker, grouped by cost
        for(int cost=1;cost<SetData.CHAMPS.length;cost++){
            if(SetData.CHAMPS[cost].length==0) continue;
            int metaCt=0; for(String n:SetData.CHAMPS[cost]) if(ChampItemData.has(n)) metaCt++;
            svc.ui.addSecHdr(root, cost+"-COST"+(metaCt>0?"  ("+metaCt+" meta)":""), COSTC[cost]);
            LinearLayout row=null; String[] arr=SetData.CHAMPS[cost];
            for(int j=0;j<arr.length;j++){
                if(j%3==0){ row=new LinearLayout(svc); root.addView(row); }
                final String name=arr[j];
                boolean meta=ChampItemData.has(name);
                boolean sel=name.equals(svc.buildSel);
                String tier=ChampItemData.tierOf(name);
                TextView chip=new TextView(svc);
                String label=(meta?"✦ ":"")+name+(tier.isEmpty()?"":"  "+tier);
                if(!tier.isEmpty() && !sel){
                    android.text.SpannableString ss=new android.text.SpannableString(label);
                    int st=label.length()-tier.length();
                    ss.setSpan(new android.text.style.ForegroundColorSpan(svc.tierColor(tier)), st, label.length(), 0);
                    ss.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), st, label.length(), 0);
                    chip.setText(ss);
                } else {
                    chip.setText(label);
                }
                chip.setTextColor(sel?0xFF000000:(meta?BONE:ASH));
                chip.setTextSize(13); chip.setGravity(Gravity.CENTER); chip.setPadding(8,16,8,16);
                chip.setTypeface(null, (sel||meta)?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);
                chip.setBackground(svc.ui.box(sel?GOLD:CARD,6, sel?0xFFFFFFFF:(meta?GOLD:EDGE), (sel||meta)?2:1));
                LinearLayout.LayoutParams chl=new LinearLayout.LayoutParams(0,-2,1f); chl.setMargins(3,3,3,3); chip.setLayoutParams(chl);
                chip.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ svc.buildSel=name; svc.buzz(); svc.showPanel(); } });
                svc.ui.pressFeedback(chip);
                row.addView(chip);
            }
            if(row!=null){ int fillN=(3-(arr.length%3))%3; for(int k=0;k<fillN;k++){ View sp=new View(svc); sp.setLayoutParams(new LinearLayout.LayoutParams(0,1,1f)); row.addView(sp);} }
        }

        Button done=new Button(svc); done.setText("DONE"); done.setAllCaps(false);
        done.setBackground(svc.ui.box(BLOOD,6,BLOODL,2)); done.setTextColor(BONE); done.setTextSize(15); done.setTypeface(null, android.graphics.Typeface.BOLD);
        done.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ svc.itemA=-1; svc.itemB=-1; svc.closePanel(); } });
        LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-1,-2); dl.setMargins(0,14,0,0); done.setLayoutParams(dl);
        root.addView(done);
    }

    // A big two-line "rite" button: bold title over a small subtitle. These are
    // the primary controls of the overlay — everything else is correction.

    // Builds one champ cell: [ chip: name(+1) | count(-1) ][ opp badge ]
    // Used by both the RECENT row and the cost grid.
    // Record the inverse of a "copies seen" change as the pending undo, but only
    // if the count actually moved (pool.add floors at 0, so a -1 at 0 is a no-op
    // and must NOT arm an undo that would wrongly add a copy back).
    // Toggle the in-place undo bar to match the pending undo (no panel rebuild).

    void recordSeenUndo(final String name, int before){
        int applied = svc.pool.seenCount(name) - before;
        if(applied == 0) return;
        final int inv = -applied;
        svc.undoAction = new Runnable(){ public void run(){ svc.pool.add(name, inv); }};
        svc.undoLabel = (inv>0?"+":"") + inv + " " + name;
    }

    LinearLayout buildChipCell(final String name, final int fc){
        LinearLayout cell=new LinearLayout(svc);
        cell.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cellLp=new LinearLayout.LayoutParams(0,-2,1f);
        cellLp.setMargins(3,3,3,3); cell.setLayoutParams(cellLp);

        final LinearLayout chip=new LinearLayout(svc);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams chipLp=new LinearLayout.LayoutParams(0,-2,1f);
        chip.setLayoutParams(chipLp);

        final TextView nameTv=new TextView(svc);
        final TextView countTv=new TextView(svc);

        nameTv.setOnClickListener(new View.OnClickListener(){
            public void onClick(View v){ int b=svc.pool.seenCount(name); svc.pool.add(name,1); recordSeenUndo(name,b); svc.buzz(); paintChipPair(chip,nameTv,countTv,name,fc); svc.refreshUndoBar(); }
        });
        // hold a name to mark/unmark it as prey for THE HUNT (auto-buy)
        nameTv.setOnLongClickListener(new View.OnLongClickListener(){
            public boolean onLongClick(View v){
                if(!svc.pool.toggleHunt(name)){
                    Toast.makeText(svc,"The hunt tracks at most 5 marks",Toast.LENGTH_SHORT).show();
                    return true;
                }
                svc.buzz();
                Toast.makeText(svc,
                    svc.pool.isHunted(name)?("✦ "+name+" marked — THE HUNT will buy it on sight")
                                       :(name+" unmarked"),Toast.LENGTH_SHORT).show();
                svc.showPanel(); // refresh the hunt button subtitle + chip mark
                return true;
            }
        });
        countTv.setOnClickListener(new View.OnClickListener(){
            public void onClick(View v){ int b=svc.pool.seenCount(name); svc.pool.add(name,-1); recordSeenUndo(name,b); svc.buzz(); paintChipPair(chip,nameTv,countTv,name,fc); svc.refreshUndoBar(); }
        });

        chip.addView(nameTv);
        chip.addView(countTv);
        paintChipPair(chip, nameTv, countTv, name, fc);

        final TextView oppBadge=new TextView(svc);
        paintOpp(oppBadge, name);
        oppBadge.setOnClickListener(new View.OnClickListener(){
            public void onClick(View v){ svc.pool.addOpp(name,1); svc.buzz(); paintOpp(oppBadge,name); }
        });
        oppBadge.setOnLongClickListener(new View.OnLongClickListener(){
            public boolean onLongClick(View v){ svc.pool.addOpp(name,-1); svc.buzz(); paintOpp(oppBadge,name); return true; }
        });
        LinearLayout.LayoutParams oppLp=new LinearLayout.LayoutParams(70,-1);
        oppLp.setMargins(4,0,0,0); oppBadge.setLayoutParams(oppLp);

        cell.addView(chip); cell.addView(oppBadge);
        return cell;
    }

    // paints the chip as: [ name area (+1) ][ count area (-1) ]
    // count area only appears when seen>0, and is a single-tap decrement (no hold)
    void paintChipPair(LinearLayout chip, TextView nameTv, TextView countTv, String name, int cost){
        int seen=svc.pool.seenCount(name);
        if(seen>0){
            // active: cost-colored, name on left, tappable count box on right
            chip.setBackground(svc.ui.box(COSTC[cost],6,0xFFFFFFFF,2));
            nameTv.setText((svc.pool.isHunted(name)?"✦ ":"")+name);
            nameTv.setTextColor(0xFF000000);
            nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
            nameTv.setTextSize(svc.ui.ts(15));
            nameTv.setGravity(Gravity.CENTER);
            nameTv.setPadding(10,22,4,22);
            LinearLayout.LayoutParams nlp=new LinearLayout.LayoutParams(0,-2,1f); nameTv.setLayoutParams(nlp);

            // count shows the number with a tiny minus hint; tapping it = -1
            countTv.setText(seen+" \u2212");
            countTv.setTextColor(0xFF000000);
            countTv.setTypeface(null, android.graphics.Typeface.BOLD);
            countTv.setTextSize(svc.ui.ts(15));
            countTv.setGravity(Gravity.CENTER);
            countTv.setPadding(8,22,10,22);
            countTv.setBackground(svc.ui.box(0x33000000,0,0,0)); // subtle darken to show it's a separate tap zone
            countTv.setVisibility(View.VISIBLE);
            LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-2,-2); countTv.setLayoutParams(clp);
        } else {
            // inactive: just the name, full width, tap to +1
            chip.setBackground(svc.ui.box(CARD,6,svc.pool.isHunted(name)?GOLD:EDGE,1));
            nameTv.setText((svc.pool.isHunted(name)?"✦ ":"")+name);
            nameTv.setTextColor(BONE);
            nameTv.setTypeface(null, android.graphics.Typeface.NORMAL);
            nameTv.setTextSize(15);
            nameTv.setGravity(Gravity.CENTER);
            nameTv.setPadding(10,22,8,22);
            LinearLayout.LayoutParams nlp=new LinearLayout.LayoutParams(0,-2,1f); nameTv.setLayoutParams(nlp);
            countTv.setText("");
            countTv.setVisibility(View.GONE);
        }
    }

    // opponent badge: shows a circle glyph, or the count when >0
    void paintOpp(TextView badge, String name){
        int n=svc.pool.oppCount(name);
        badge.setGravity(Gravity.CENTER);
        badge.setTextSize(13);
        if(n>0){
            badge.setText(n+"p");
            // color ramps with pressure: 1-2 gold, 3+ blood
            int c = n>=3 ? BLOOD : GOLD;
            badge.setBackground(svc.ui.box(c,6,n>=3?BLOODL:GOLD,2));
            badge.setTextColor(n>=3?BONE:0xFF000000);
            badge.setTypeface(null, android.graphics.Typeface.BOLD);
        } else {
            badge.setText("\u25C9");
            badge.setBackground(svc.ui.box(CARD,6,EDGE,1));
            badge.setTextColor(ASH);
            badge.setTypeface(null, android.graphics.Typeface.NORMAL);
        }
    }

    // 3-star feasibility note. A 3-star needs 9 copies total.
    // rem = copies still in the pool, s = copies you've marked seen/out.
    // This is a rough guide on sparse input, framed honestly.
    String threeStarNote(int cost, int rem, int s){
        // only really meaningful to show for units people chase to 3
        if(rem<=0) return "3-star: impossible, pool empty";
        if(rem < 9) {
            // fewer than 9 copies left in the whole pool -> nobody can 3-star from here
            return "3-star: not enough copies left (" + rem + ")";
        }
        // plenty left; only nudge for expensive units where it's a real question
        if(cost>=4) return "3-star: possible, needs 9 (" + rem + " left)";
        return null; // 1-3 cost with healthy pool: no need to clutter
    }

    // rounds a percentage to a coarse band so we never imply false precision.
    // (the estimate is only as good as what the user tapped)
    int roundBand(int pct){
        if(pct<=0) return 0;
        if(pct>=95) return 95;
        return Math.round(pct/5f)*5; // nearest 5%
    }

    // extracts the champion name from an auto-scan results entry
    // (entries are "Name" plus an optional " ≈" visual-ID or " bench" marker)


    // next trait breakpoint at or above count, from TraitData ("2 / 4 / 6 / 9").
    // 0 = trait unknown or already at/above the top breakpoint.
    static int nextBreakpoint(String trait, int count){
        for(String[] tr : TraitData.TRAITS){
            if(!tr[0].equals(trait)) continue;
            int best=0;
            for(String part : tr[1].split("/")){
                try{
                    int bp=Integer.parseInt(part.trim());
                    if(bp>=count){ best=bp; break; }
                }catch(Exception e){}
            }
            return best;
        }
        return 0;
    }

    // AUGMENTS TAB: per-augment tier list + comp priorities + exclusions + mechanics.
    void buildAugments(LinearLayout root){
        // augment round context banner
        int augStg=svc.pool.getStageNum(), augRnd=svc.pool.getRoundNum();
        boolean isAugRound=(augStg==2&&augRnd==1)||(augStg==3&&augRnd==2)||(augStg==4&&augRnd==2);
        if(isAugRound){
            int augNum=(augStg==2)?1:(augStg==3)?2:3;
            TextView augBanner=new TextView(svc);
            augBanner.setText("★ AUGMENT OFFER NOW ("+augNum+"/3)  ·  pick S or A tier");
            augBanner.setTextColor(0xFF0A0800); augBanner.setTextSize(12);
            augBanner.setTypeface(null,android.graphics.Typeface.BOLD);
            augBanner.setGravity(android.view.Gravity.CENTER);
            augBanner.setBackground(svc.ui.box(GOLD,6,0xFFE8C030,2)); augBanner.setPadding(10,10,10,10);
            LinearLayout.LayoutParams abl=new LinearLayout.LayoutParams(-1,-2); abl.setMargins(0,0,0,10); augBanner.setLayoutParams(abl);
            root.addView(augBanner);
        }
        // set label
        TextView lbl=new TextView(svc);
        boolean augStale=metaStale(AugmentData.SET_LABEL, AugmentData.PATCH);
        lbl.setText(AugmentData.SET_LABEL+(augStale?" \u2014 OUTDATED: live is "+SetData.SET_NAME.split(" - ")[0]+(SetData.PATCH.isEmpty()?"":" patch "+SetData.PATCH)+", treat as rough guide":""));
        lbl.setTextColor(augStale?GOLD:DIM); lbl.setTextSize(9); lbl.setPadding(2,0,0,8); root.addView(lbl);

        // ✦ YOUR AUGMENTS — remembered from scans that spotted them on screen
        java.util.List<String> mine=svc.pool.getMyAugments();
        if(!mine.isEmpty()){
            svc.ui.addSecHdr(root, "YOUR AUGMENTS  ("+mine.size()+")", GOLD);
            LinearLayout myCard=new LinearLayout(svc); myCard.setOrientation(LinearLayout.VERTICAL);
            myCard.setBackground(svc.ui.box(CARD,6,GOLD,2)); myCard.setPadding(12,10,12,10);
            LinearLayout.LayoutParams mcl=new LinearLayout.LayoutParams(-1,-2); mcl.setMargins(0,2,0,10); myCard.setLayoutParams(mcl);
            for(String a:mine){
                String tier=""; String comps="";
                for(AugmentData.AugmentEntry ae:AugmentData.AUGMENTS){
                    if(ae.name.equals(a)){ tier=ae.tier; comps=ae.comps; break; }
                }
                TextView at=new TextView(svc);
                at.setText((tier.isEmpty()?"":("["+tier+"]  "))+a+(comps.isEmpty()?"":("  ·  "+comps)));
                at.setTextColor(BONE); at.setTextSize(11); at.setPadding(0,2,0,2);
                myCard.addView(at);
            }
            root.addView(myCard);
        }

        // ---- tier-grouped augment list ----
        int augVisCount=0; for(AugmentData.AugmentEntry a:AugmentData.AUGMENTS) if(augFilter.isEmpty()||augFilter.equals(a.tier)) augVisCount++;
        // count only — the active filter is already shown by the pickRow below and
        // the per-tier subheaders, so don't repeat the tier name here
        svc.ui.addSecHdr(root, "AUGMENTS  ("+augVisCount+")", GOLD);
        // compare row: up to 3 pinned augments shown at the top; tap an aug card below to pin/unpin
        if(!augCompare.isEmpty()){
            LinearLayout cmpRow=new LinearLayout(svc); cmpRow.setOrientation(LinearLayout.HORIZONTAL); cmpRow.setPadding(0,0,0,8);
            for(String ca:augCompare){
                String ct=""; int cClr=EDGE;
                for(AugmentData.AugmentEntry ae:AugmentData.AUGMENTS){ if(ae.name.equals(ca)){ct=ae.tier;break;} }
                if(ct.equals("S"))cClr=GOLD; else if(ct.equals("A"))cClr=GREEN; else if(ct.equals("B"))cClr=ASH;
                TextView cc=new TextView(svc); cc.setText((ct.isEmpty()?"":("["+ct+"]  "))+ca);
                cc.setTextColor(BONE); cc.setTextSize(11); cc.setGravity(Gravity.CENTER);
                cc.setBackground(svc.ui.box(CARD,6,cClr,2)); cc.setPadding(10,6,10,6);
                LinearLayout.LayoutParams ccl=new LinearLayout.LayoutParams(-2,-2); ccl.setMargins(0,0,6,4); cc.setLayoutParams(ccl);
                cmpRow.addView(cc);
            }
            TextView clrCmp=new TextView(svc); clrCmp.setText("✕");
            clrCmp.setTextColor(BLOODL); clrCmp.setTextSize(12); clrCmp.setGravity(Gravity.CENTER);
            clrCmp.setBackground(svc.ui.box(CARD,6,EDGE,1)); clrCmp.setPadding(10,6,10,6);
            clrCmp.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ augCompare.clear(); svc.showPanel(); }});
            cmpRow.addView(clrCmp);
            root.addView(cmpRow);
        }
        int augFIdx=augFilter.isEmpty()?0:augFilter.equals("S")?1:augFilter.equals("A")?2:augFilter.equals("B")?3:4;
        svc.ui.pickRow(root, new String[]{"ALL","S","A","B","C"}, new int[]{0,1,2,3,4}, augFIdx, 8,
            new Ui.PickSetter(){ public void pick(int v){ String[] ts={"","S","A","B","C"}; augFilter=ts[v]; svc.showPanel(); }});

        String[] tiers   = {"S",   "A",    "B",  "C"};
        int[]    tierClr = {GOLD, GREEN,   ASH,  DIM};
        int[]    tierCts = new int[tiers.length];
        for(AugmentData.AugmentEntry a:AugmentData.AUGMENTS) for(int ti=0;ti<tiers.length;ti++) if(a.tier.equals(tiers[ti])){ tierCts[ti]++; break; }
        java.util.List<String> takenAugs=svc.pool.getMyAugments();
        for(int t=0;t<tiers.length;t++){
            if(!augFilter.isEmpty() && !augFilter.equals(tiers[t])) continue;
            boolean headerAdded=false;
            for(AugmentData.AugmentEntry aug : AugmentData.AUGMENTS){
                if(!aug.tier.equals(tiers[t])) continue;
                if(!headerAdded){
                    TextView th=new TextView(svc); th.setText(tiers[t]+"-Tier  ("+tierCts[t]+")");
                    th.setTextColor(tierClr[t]); th.setTextSize(10);
                    th.setTypeface(null, android.graphics.Typeface.BOLD);
                    th.setPadding(2,8,0,4); root.addView(th);
                    headerAdded=true;
                }
                boolean pinned=augCompare.contains(aug.name);
                boolean taken=takenAugs.contains(aug.name);
                LinearLayout card=new LinearLayout(svc); card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(svc.ui.box(taken?0xFF0D2210:CARD,6,taken?GREEN:pinned?tierClr[t]:EDGE,(taken||pinned)?2:1)); card.setPadding(10,8,10,8);
                LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,-2); cl.setMargins(0,0,0,4); card.setLayoutParams(cl);
                final String augName=aug.name; final int tClr=tierClr[t];
                card.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
                    if(augCompare.contains(augName)){ augCompare.remove(augName); }
                    else { if(augCompare.size()>=3) augCompare.remove(0); augCompare.add(augName); }
                    svc.showPanel();
                }});
                card.setOnLongClickListener(new View.OnLongClickListener(){ public boolean onLongClick(View v){
                    svc.pool.addMyAugment(augName); svc.buzz(); svc.showPanel(); return true;
                }});

                LinearLayout row=new LinearLayout(svc); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                // tier badge
                TextView badge=new TextView(svc); badge.setText(tiers[t]);
                badge.setTextColor(0xFF000000); badge.setTextSize(10);
                badge.setTypeface(null, android.graphics.Typeface.BOLD); badge.setGravity(android.view.Gravity.CENTER);
                badge.setBackground(svc.ui.box(tierClr[t],4,0,0)); badge.setPadding(10,4,10,4);
                LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,-2); bl.setMargins(0,0,8,0); badge.setLayoutParams(bl);
                // name
                TextView nm=new TextView(svc); nm.setText((taken?"✓ ":"")+aug.name);
                nm.setTextColor(taken?GREEN:BONE); nm.setTextSize(13); nm.setTypeface(null, android.graphics.Typeface.BOLD);
                nm.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
                row.addView(badge); row.addView(nm); card.addView(row);
                // comps
                if(!aug.comps.isEmpty()){
                    TextView cv=new TextView(svc); cv.setText("→ "+aug.comps);
                    cv.setTextColor(ASH); cv.setTextSize(11); cv.setPadding(0,2,0,0); card.addView(cv);
                }
                root.addView(card);
            }
        }

        // divider before existing reference sections
        TextView adiv=new TextView(svc);
        adiv.setText("❦ · ⋆ · ❦ · ⋆ · ❦ · ⋆ · ❦");
        adiv.setTextColor(EDGE); adiv.setTextSize(9); adiv.setGravity(android.view.Gravity.CENTER); adiv.setPadding(0,10,0,4);
        root.addView(adiv);

        // comp priorities
        svc.ui.addSecHdr(root, "COMP PRIORITIES", GOLD);
        for(String[] c : AugmentData.COMP_PRIORITIES){
            LinearLayout row=new LinearLayout(svc); row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(svc.ui.box(CARD,6,EDGE,1)); row.setPadding(12,9,12,9);
            LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,-2); rl.setMargins(0,0,0,5); row.setLayoutParams(rl);
            TextView nm=new TextView(svc); nm.setText(c[0]); nm.setTextColor(BONE); nm.setTextSize(13); nm.setTypeface(null, android.graphics.Typeface.BOLD);
            TextView pr=new TextView(svc); pr.setText(c[1]); pr.setTextColor(ASH); pr.setTextSize(11); pr.setLineSpacing(3,1f);
            row.addView(nm); row.addView(pr); root.addView(row);
        }

        // exclusions
        svc.ui.addSecHdr(root, "KEY EXCLUSIONS", GOLD);
        for(String ex : AugmentData.EXCLUSIONS){
            TextView e=new TextView(svc); e.setText("\u2022  "+ex);
            e.setTextColor(BONE); e.setTextSize(11); e.setLineSpacing(3,1f); e.setPadding(2,0,2,5); root.addView(e);
        }

        // mechanics
        svc.ui.addSecHdr(root, "MECHANICS", GOLD);
        for(String m : AugmentData.MECHANICS){
            TextView mv=new TextView(svc); mv.setText("\u2022  "+m);
            mv.setTextColor(ASH); mv.setTextSize(11); mv.setLineSpacing(3,1f); mv.setPadding(2,0,2,5); root.addView(mv);
        }

        // fallback principle
        TextView fb=new TextView(svc); fb.setText(AugmentData.FALLBACK);
        fb.setTextColor(DIM); fb.setTextSize(10); fb.setLineSpacing(3,1f); fb.setPadding(2,14,2,2); root.addView(fb);
    }

    void buildSummary(LinearLayout root){
        if(svc.pool.isEmpty()){
            LinearLayout emptyCard=new LinearLayout(svc); emptyCard.setOrientation(LinearLayout.VERTICAL);
            emptyCard.setBackground(svc.ui.box(CARD,8,EDGE,1)); emptyCard.setPadding(18,16,18,16);
            LinearLayout.LayoutParams ecl=new LinearLayout.LayoutParams(-1,-2); ecl.setMargins(0,4,0,0); emptyCard.setLayoutParams(ecl);
            TextView emptyTitle=new TextView(svc); emptyTitle.setText("\u29BF  Nothing tracked yet");
            emptyTitle.setTextColor(BONE); emptyTitle.setTextSize(14); emptyTitle.setTypeface(null,android.graphics.Typeface.BOLD);
            emptyTitle.setPadding(0,0,0,10); emptyCard.addView(emptyTitle);
            String[] steps={
                "1. Go to the POOL tab",
                "2. Tap each champion you are playing or chasing",
                "3. Come back here for roll odds and contest pressure"
            };
            for(String s:steps){
                TextView sv=new TextView(svc); sv.setText(s);
                sv.setTextColor(ASH); sv.setTextSize(12); sv.setLineSpacing(3,1f); sv.setPadding(0,3,0,3);
                emptyCard.addView(sv);
            }
            root.addView(emptyCard);
            return;
        }
        List<String> names=svc.pool.seenSorted();
        String pin=svc.pool.getPinned();
        if(!pin.isEmpty() && names.contains(pin)){ names.remove(pin); names.add(0, pin); }

        // tiny hint: long-press a card to pin your carry
        TextView pinTip=new TextView(svc);
        pinTip.setText("long-press a unit to \u2605 pin it as your carry");
        pinTip.setTextColor(DIM); pinTip.setTextSize(9); pinTip.setPadding(2,0,2,8); root.addView(pinTip);

        // bench-thinning: junk units held shrink the pool and nudge odds up
        svc.ui.addSecHdr(root, "JUNK ON BENCH (thins the pool)", GOLD);
        LinearLayout thinRow=new LinearLayout(svc); thinRow.setOrientation(LinearLayout.HORIZONTAL);
        for(int co=1;co<SetData.CHAMPS.length;co++){
            if(SetData.CHAMPS[co].length==0) continue;
            final int fcost=co; int jv=svc.pool.getJunk(co);
            LinearLayout jb=new LinearLayout(svc); jb.setOrientation(LinearLayout.VERTICAL); jb.setGravity(Gravity.CENTER);
            jb.setBackground(svc.ui.box(CARD,5,jv>0?GOLD:EDGE,jv>0?2:1)); jb.setPadding(0,8,0,8);
            LinearLayout.LayoutParams jl=new LinearLayout.LayoutParams(0,-2,1f); jl.setMargins(3,0,3,0); jb.setLayoutParams(jl);
            TextView ct=new TextView(svc); ct.setText(fcost+"c"); ct.setTextColor(COSTC[fcost]); ct.setTextSize(11); ct.setGravity(Gravity.CENTER);
            TextView nt=new TextView(svc); nt.setText(""+jv); nt.setTextColor(jv>0?GOLD:ASH); nt.setTextSize(15); nt.setTypeface(null, android.graphics.Typeface.BOLD); nt.setGravity(Gravity.CENTER);
            jb.addView(ct); jb.addView(nt);
            jb.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ svc.pool.addJunk(fcost,1); svc.buzz(); svc.showPanel(); } });
            jb.setOnLongClickListener(new View.OnLongClickListener(){ public boolean onLongClick(View v){ svc.pool.addJunk(fcost,-1); svc.buzz(); svc.showPanel(); return true; } });
            thinRow.addView(jb);
        }
        root.addView(thinRow);
        TextView thinHint=new TextView(svc); thinHint.setText("tap +1 junk of a cost, long-press \u22121 \u00b7 auto-filled by scrying your bench");
        thinHint.setTextColor(DIM); thinHint.setTextSize(9); thinHint.setPadding(2,4,2,10); root.addView(thinHint);

        // \u2726 SYNERGIES \u2014 computed from your last board scry, using the champ\u2192trait
        // mapping the overlay learns from unit popups. Unknown until scryed once.
        if(!svc.autoScanResults.isEmpty()){
            java.util.LinkedHashMap<String,Integer> traitCounts=new java.util.LinkedHashMap<>();
            java.util.List<String> unlearned=new java.util.ArrayList<>();
            java.util.Set<String> boardNames=new java.util.LinkedHashSet<>();
            for(String e:svc.autoScanResults) boardNames.add(scanEntryName(e));
            for(String n:boardNames){
                java.util.List<String> ts=svc.pool.traitsOf(n);
                if(ts.isEmpty()){ if(!unlearned.contains(n)) unlearned.add(n); continue; }
                for(String t:ts){
                    Integer c=traitCounts.get(t);
                    traitCounts.put(t, c==null?1:c+1);
                }
            }
            if(!traitCounts.isEmpty() || !unlearned.isEmpty()){
                svc.ui.addSecHdr(root, "SYNERGIES \u00b7 LAST SCRY", GOLD);
                if(!traitCounts.isEmpty()){
                    StringBuilder syn=new StringBuilder();
                    for(java.util.Map.Entry<String,Integer> e:traitCounts.entrySet()){
                        int next=nextBreakpoint(e.getKey(), e.getValue());
                        if(syn.length()>0) syn.append("   ");
                        syn.append(e.getKey()).append(" ").append(e.getValue());
                        if(next>0) syn.append("/").append(next);
                    }
                    TextView synTv=new TextView(svc); synTv.setText(syn.toString());
                    synTv.setTextColor(BONE); synTv.setTextSize(12); synTv.setLineSpacing(4,1f);
                    synTv.setPadding(2,0,2,2); root.addView(synTv);
                    // 1-more gap: traits where adding 1 unit hits the next breakpoint
                    java.util.List<String> gapList=new java.util.ArrayList<>();
                    for(java.util.Map.Entry<String,Integer> ge:traitCounts.entrySet()){
                        int nb=nextBreakpoint(ge.getKey(),ge.getValue());
                        if(nb>0 && nb==ge.getValue()+1) gapList.add(ge.getKey()+" →"+nb);
                    }
                    if(!gapList.isEmpty()){
                        TextView gapTv=new TextView(svc);
                        gapTv.setText("1 more: "+android.text.TextUtils.join("  ·  ",gapList));
                        gapTv.setTextColor(GOLD); gapTv.setTextSize(12);
                        gapTv.setTypeface(null,android.graphics.Typeface.BOLD);
                        gapTv.setPadding(2,3,2,4); root.addView(gapTv);
                    }
                }
                if(!unlearned.isEmpty()){
                    TextView un=new TextView(svc);
                    un.setText("traits not yet learned: "+joinNames(unlearned)+" \u2014 scry them once with a tap");
                    un.setTextColor(DIM); un.setTextSize(9); un.setPadding(2,2,2,8); root.addView(un);
                }
            }
        }

        // tier totals (pool remaining per cost, minus junk) for the rolldown sim
        int[] tierTotal=new int[SetData.CHAMPS.length];
        for(int co=1;co<SetData.CHAMPS.length;co++){
            if(SetData.CHAMPS[co].length==0) continue;
            int t=0; for(String n:SetData.CHAMPS[co]) t+=svc.pool.remaining(n);
            t-=svc.pool.getJunk(co); tierTotal[co]=Math.max(0,t);
        }
        int rollGold=Math.min(60, svc.pool.getGold());

        for(final String name:names){
            int co=Pool.costOf(name); int s=svc.pool.seenCount(name); int rem=svc.pool.remaining(name);
            int players=svc.pool.oppCount(name);
            int poolSize=co>0&&co<SetData.SIZE.length?SetData.SIZE[co]:0;
            double takenFrac = poolSize>0 ? (double)s/poolSize : 0;
            final boolean pinned = svc.pool.isPinned(name);

            int accent; boolean clean=false;
            if(rem<=0){ accent=BLOODL; }
            else if(takenFrac>=0.55 || players>=3){ accent=BLOODL; }
            else if(takenFrac>=0.35 || players==2){ accent=GOLD; }
            else { accent=EDGE; clean=true; }
            if(pinned) accent=GOLD; // pinned carry always stands out

            LinearLayout card=new LinearLayout(svc); card.setGravity(Gravity.CENTER_VERTICAL);
            int bw = (clean && !pinned) ? 1 : 2;
            card.setBackground(svc.ui.box(CARD,6,accent,bw)); card.setPadding(12,12,10,12);
            LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,-2); cl.setMargins(0,0,0,7); card.setLayoutParams(cl);
            // long-press a card to pin/unpin it as your carry
            card.setOnLongClickListener(new View.OnLongClickListener(){
                public boolean onLongClick(View v){ svc.pool.setPinned(pinned?"":name); svc.buzz(); svc.showPanel(); return true; }
            });

            TextView dot=new TextView(svc); dot.setText(""+co); dot.setTextColor(0xFF000000); dot.setTextSize(11); dot.setGravity(Gravity.CENTER);
            dot.setBackground(svc.ui.box(COSTC[co],4,0,0)); dot.setWidth(44); dot.setHeight(44); card.addView(dot);

            LinearLayout mid=new LinearLayout(svc); mid.setOrientation(LinearLayout.VERTICAL); mid.setPadding(12,0,0,0);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
            TextView nm=new TextView(svc); nm.setText((pinned?"\u2605 ":"")+name); nm.setTextColor(pinned?GOLD:BONE); nm.setTextSize(15); nm.setTypeface(null, android.graphics.Typeface.BOLD);
            // facts line: copies left + players contesting
            String line = rem+" / "+poolSize+" left";
            if(players>0) line += "  \u00b7  "+players+(players==1?" player":" players");
            TextView sub=new TextView(svc); sub.setText(line); sub.setTextColor(ASH); sub.setTextSize(11);
            mid.addView(nm); mid.addView(sub);

            // 3-star feasibility: a 3-star needs 9 copies. show only if relevant.
            String feas = threeStarNote(co, rem, s);
            if(feas!=null){
                TextView f=new TextView(svc); f.setText(feas);
                f.setTextColor(rem < (9 - 0) ? GOLD : ASH); f.setTextSize(10); mid.addView(f);
            }
            // ⛧ rolldown forecast: P(finding 1/2/3 copies) spending current gold.
            // Monte Carlo over the real shop process, so the shrinking pool and
            // tier totals are modeled exactly.
            if(rem>0 && rollGold>=2 && svc.level>=1 && svc.level<=10 && tierTotal[co]>0){
                double[] hc=RollMath.hitChances(svc.level, co, Math.min(rem,tierTotal[co]), tierTotal[co], rollGold, 3);
                StringBuilder rd=new StringBuilder(rollGold+"g rolldown:");
                rd.append("  ≥1 ").append(Math.round(hc[0]*100)).append("%");
                if(rem>=2) rd.append("  ≥2 ").append(Math.round(hc[1]*100)).append("%");
                if(rem>=3) rd.append("  ≥3 ").append(Math.round(hc[2]*100)).append("%");
                int eg=RollMath.expectedGoldToFirst(svc.level, co, Math.min(rem,tierTotal[co]), tierTotal[co], 80);
                if(eg>0) rd.append("  ·  1st ≈").append(eg).append("g");
                TextView rdTv=new TextView(svc); rdTv.setText(rd.toString());
                rdTv.setTextColor(hc[0]>=0.7?GREEN:hc[0]>=0.4?GOLD:ASH); rdTv.setTextSize(10);
                mid.addView(rdTv);
            }
            card.addView(mid);

            // right side: rough "per roll" estimate, rounded to a band (no false
            // precision, since it's computed only from what you've tapped).
            LinearLayout vbox=new LinearLayout(svc); vbox.setOrientation(LinearLayout.VERTICAL); vbox.setGravity(Gravity.CENTER);
            vbox.setPadding(8,0,8,0);
            double perRoll = rem<=0 ? 0 : svc.rerollChance(name)*100.0;
            TextView pct=new TextView(svc);
            pct.setText(rem<=0 ? "--" : "~"+roundBand((int)Math.round(perRoll))+"%");
            // color tells the story at a glance: green = good roll, gold = ok, bone = thin
            pct.setTextColor(rem<=0?DIM:(perRoll>=50?GREEN:perRoll>=25?GOLD:BONE));
            pct.setTextSize(17); pct.setTypeface(null, android.graphics.Typeface.BOLD); pct.setGravity(Gravity.CENTER);
            TextView pl=new TextView(svc); pl.setText(rem<=0?"gone":"per shop"); pl.setTextColor(ASH); pl.setTextSize(9); pl.setGravity(Gravity.CENTER);
            vbox.addView(pct); vbox.addView(pl); card.addView(vbox);

            TextView minus=new TextView(svc); minus.setText("\u2212"); minus.setTextColor(BLOODL); minus.setTextSize(20); minus.setGravity(Gravity.CENTER);
            minus.setBackground(svc.ui.box(0xFF1A0C0E,5,BLOOD,1)); minus.setWidth(50); minus.setHeight(44);
            minus.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ svc.pool.add(name,-1); svc.buzz(); svc.showPanel(); } });
            card.addView(minus);
            root.addView(card);
        }
        // legend
        TextView legend=new TextView(svc);
        legend.setText("% = roll hit odds at this level");
        legend.setTextColor(DIM); legend.setTextSize(10); legend.setPadding(2,8,2,0); root.addView(legend);

        // death-return reminder: eliminated players' units go back to the pool
        TextView deathTip=new TextView(svc);
        deathTip.setText("\u2620 tap a count down when a player dies to release their units");
        deathTip.setTextColor(GOLD); deathTip.setTextSize(10); deathTip.setPadding(2,6,2,0); root.addView(deathTip);

        final Button wipe=new Button(svc); wipe.setText("RESET ALL"); wipe.setAllCaps(false);
        wipe.setBackground(svc.ui.box(0xFF1A0C0E,6,BLOOD,2)); wipe.setTextColor(BLOODL); wipe.setTextSize(13);
        // two-tap confirm so a stray tap can't wipe the game mid-match: first tap
        // arms the button (label changes, auto-disarms after 3s); second tap wipes.
        final boolean[] armed={false};
        final Runnable disarm=new Runnable(){ public void run(){
            armed[0]=false; wipe.setText("RESET ALL");
            wipe.setBackground(svc.ui.box(0xFF1A0C0E,6,BLOOD,2)); wipe.setTextColor(BLOODL);
        }};
        wipe.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
            if(armed[0]){ wipe.removeCallbacks(disarm); svc.pool.reset(); svc.undoAction=null; svc.undoLabel=null; svc.econUndoAction=null; svc.econUndoLabel=null; svc.refreshHud(); svc.showPanel(); return; }
            armed[0]=true; wipe.setText("TAP AGAIN TO WIPE");
            wipe.setBackground(svc.ui.box(BLOOD,6,BLOODL,2)); wipe.setTextColor(BONE); svc.buzz();
            wipe.postDelayed(disarm, 3000);
        } });
        LinearLayout.LayoutParams wl=new LinearLayout.LayoutParams(-1,-2); wl.setMargins(0,12,0,0); wipe.setLayoutParams(wl);
        root.addView(wipe);
        TextView credit=new TextView(svc); credit.setText("@xanfiend"); credit.setTextColor(DIM); credit.setTextSize(10); credit.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams crl=new LinearLayout.LayoutParams(-1,-2); crl.setMargins(0,14,0,0); credit.setLayoutParams(crl);
        root.addView(credit);

        // version + get-latest link. opens GitHub in the browser (no INTERNET
        // permission needed: the browser does the network, not this app).
        TextView ver=new TextView(svc);
        ver.setText(APP_VERSION + "  \u00b7  tap for the latest on GitHub");
        ver.setTextColor(GOLD); ver.setTextSize(10); ver.setGravity(Gravity.CENTER);
        ver.setPadding(0,8,0,0);
        LinearLayout.LayoutParams vrl=new LinearLayout.LayoutParams(-1,-2); vrl.setMargins(0,4,0,0); ver.setLayoutParams(vrl);
        ver.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ svc.openLatest(); } });
        root.addView(ver);
    }

}
