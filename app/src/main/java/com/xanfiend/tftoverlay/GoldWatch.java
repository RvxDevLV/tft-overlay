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

/** Always-on gold/XP reader. Moved out of OverlayService unchanged; state it shares stays on the service (s). */
final class GoldWatch {
    private final OverlayService s;
    GoldWatch(OverlayService s){ this.s = s; }

    private boolean goldWatchOn = false;
    private boolean goldWatchBusy = false;
    private int goldWatchIdle = 0; // consecutive no-change reads — backs off the poll rate
    private Runnable goldWatchRunnable;
    private final android.os.Handler goldWatchHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    // ---- always-on gold/XP reader ----

    void startGoldWatch(){
        if(goldWatchOn) return;
        if(Build.VERSION.SDK_INT<31) return;
        goldWatchOn=true;
        goldWatchBusy=false;
        goldWatchIdle=0;
        addScanLog("gold watch: on");
        goldWatchRunnable=new Runnable(){ public void run(){
            if(!goldWatchOn) return;
            goldWatchTick();
            // back off to 6s once the numbers have been static for a while, so a
            // parked screen between rounds barely costs anything; snap back to 2.5s
            // the moment a value changes
            goldWatchHandler.postDelayed(this, goldWatchIdle>=4 ? 6000 : 2500);
        }};
        goldWatchHandler.postDelayed(goldWatchRunnable, 1500);
    }
    void stopGoldWatch(){
        goldWatchOn=false;
        if(goldWatchRunnable!=null){ goldWatchHandler.removeCallbacks(goldWatchRunnable); goldWatchRunnable=null; }
        goldWatchBusy=false;
    }
    @SuppressWarnings("NewApi")
    void goldWatchTick(){
        // yield while any capture-heavy mode is running so we don't fight the
        // screenshot rate limit or interrupt a hunt/scan
        if(goldWatchBusy||s.huntMode||s.autoScanPending) return;
        if(s.panel!=null) return; // panel covers the game — nothing useful to read
        TFTAccessibilityService svc=TFTAccessibilityService.instance;
        if(svc==null) return;
        // landscape only: after leaving TFT (home screen, other apps, portrait)
        // the frames still contain digits — score bubbles, clocks — which were
        // read as "gold" and overwrote the tracked values (gold and
        // level kept resetting when exiting the game)
        android.util.DisplayMetrics gwdm=new android.util.DisplayMetrics();
        s.wm.getDefaultDisplay().getRealMetrics(gwdm);
        if(gwdm.heightPixels>gwdm.widthPixels) return;
        long sinceShot=android.os.SystemClock.uptimeMillis()-s.lastShotMs;
        if(sinceShot<MIN_SHOT_GAP_MS) return;
        goldWatchBusy=true;
        s.lastShotMs=android.os.SystemClock.uptimeMillis();
        // pin the gold-read region to the user's gold HUD pill: read the band just
        // below it (the pill is parked above the game's gold counter). If the HUD is
        // off, pass -1 so the scanner falls back to its corner heuristic.
        final int gCx, gBandTop;
        if(s.hudGoldView!=null && s.hudGoldLp!=null && s.hudGoldView.getHeight()>0){
            gCx = s.hudGoldLp.x + s.hudGoldView.getWidth()/2;
            gBandTop = s.hudGoldLp.y + s.hudGoldView.getHeight();
        } else { gCx=-1; gBandTop=-1; }
        try{
            svc.takeScreenshot(android.view.Display.DEFAULT_DISPLAY, s.getMainExecutor(),
                new AccessibilityService.TakeScreenshotCallback(){
                    @Override public void onSuccess(AccessibilityService.ScreenshotResult result){
                        try{
                            android.hardware.HardwareBuffer hb=result.getHardwareBuffer();
                            Bitmap hw=Bitmap.wrapHardwareBuffer(hb,null);
                            hb.close();
                            Bitmap bmp=hw.copy(Bitmap.Config.ARGB_8888,false);
                            hw.recycle();
                            new ScreenScanner(s,null).scanGoldXp(bmp, gCx, gBandTop,
                                new ScreenScanner.ScanCallback(){
                                    public void onResult(ScreenScanner.ScanResult r){ goldWatchBusy=false; applyHudOnly(r); }
                                    public void onError(String msg){ goldWatchBusy=false; }
                                });
                        }catch(Exception e){ goldWatchBusy=false; }
                    }
                    @Override public void onFailure(int errorCode){ goldWatchBusy=false; }
                });
        }catch(Exception e){ goldWatchBusy=false; }
    }
    // apply ONLY the gold/level/XP from a full scan — never touches pool champs,
    // bench or augments, and never reopens the panel or toasts
    void applyHudOnly(ScreenScanner.ScanResult r){
        boolean changed=false;
        // only write + repaint when a value actually moved — saves a SharedPreferences
        // commit and a HUD redraw on every static frame, and drives the idle backoff
        if(r.gold>=0) s.lastGoldWatchOkMs=android.os.SystemClock.uptimeMillis();
        if(r.gold>=0 && r.gold!=s.pool.getGold()){ s.pool.setGold(r.gold); changed=true; }
        if(r.level>=0 && r.level!=s.level){ s.level=r.level; s.pool.setLevel(r.level); changed=true; }
        if(r.xpNeed>0 && (r.xpCur!=s.pool.getXpCur() || r.xpNeed!=s.pool.getXpNeed())){ s.pool.setXp(r.xpCur, r.xpNeed); changed=true; }
        if(!r.stageRound.isEmpty() && !r.stageRound.equals(s.pool.getStageRound())){ s.pool.setStageRound(r.stageRound); changed=true; }
        if(changed){ goldWatchIdle=0; s.refreshHud(); if(s.panel!=null && s.mode==3) s.refreshEcon(); }
        else goldWatchIdle++;
    }

    // Where the shop strip sits, honoring the SHOP POSITION override (0=auto,
    // 1=top, 2=bottom). Auto = top in landscape, bottom in portrait.
    boolean shopAtTop(boolean portrait){
        int pos=s.pool.getShopPos();
        if(pos==1) return true;
        if(pos==2) return false;
        return !portrait;
    }

}
