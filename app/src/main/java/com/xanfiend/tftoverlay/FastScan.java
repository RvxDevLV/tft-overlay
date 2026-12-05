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

/** Optional persistent screen-capture for Board/Opp Scan. Moved out of OverlayService unchanged; state it shares stays on the service (s). */
final class FastScan {
    private final OverlayService s;
    FastScan(OverlayService s){ this.s = s; }

    private android.media.projection.MediaProjection scanProjection;
    private android.hardware.display.VirtualDisplay scanVd;
    private android.media.ImageReader scanReader;
    // ---- fast scan: optional persistent screen-recording capture for Board/Opp Scan ----

    void startFastScanSetup(){
        try{
            ScanPermActivity.scanRequest=true;
            Intent si=new Intent(s,ScanPermActivity.class);
            si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); s.startActivity(si);
        }catch(Exception e){
            ScanPermActivity.scanRequest=false;
            onScanCaptureDenied();
        }
    }


    void onScanCaptureGranted(android.media.projection.MediaProjection mp){
        scanProjection=mp;
        try{
            android.util.DisplayMetrics dm=new android.util.DisplayMetrics();
            s.wm.getDefaultDisplay().getRealMetrics(dm);
            int w=dm.widthPixels, h=dm.heightPixels;
            scanProjection.registerCallback(new android.media.projection.MediaProjection.Callback(){}, s.boardHandler);
            scanReader=android.media.ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);
            scanVd=scanProjection.createVirtualDisplay("scryer-fastscan",w,h,dm.densityDpi,
                android.hardware.display.DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                scanReader.getSurface(),null,null);
            s.scanFastReady=true;
            addScanLog("fast scan: ready "+w+"x"+h);
            Toast.makeText(s,"⛧ Fast scan enabled — Board/Opp Scan now poll instantly",Toast.LENGTH_LONG).show();
        }catch(Exception e){
            addScanLog("ERR fast scan setup: "+e.getMessage());
            releaseScanCapture();
            Toast.makeText(s,"Fast scan setup failed — scans stay on the 1-second path",Toast.LENGTH_LONG).show();
        }
        s.mode=4; s.showPanel();
    }
    void onScanCaptureDenied(){
        Toast.makeText(s,"Fast scan permission denied — scans stay on the 1-second path",Toast.LENGTH_LONG).show();
        s.mode=4; s.showPanel();
    }
    void releaseScanCapture(){
        s.scanFastReady=false;
        try{ if(scanVd!=null) scanVd.release(); }catch(Exception e){}
        scanVd=null;
        try{ if(scanReader!=null) scanReader.close(); }catch(Exception e){}
        scanReader=null;
        try{ if(scanProjection!=null) scanProjection.stop(); }catch(Exception e){}
        scanProjection=null;
        ScanService.stop(s);
    }
    // grab the latest streamed frame, full-screen, no rate limit — null if none ready yet
    Bitmap captureScanFrame(){
        if(!s.scanFastReady||scanReader==null) return null;
        android.media.Image img=null;
        try{
            img=scanReader.acquireLatestImage();
            if(img==null) return null;
            android.media.Image.Plane plane=img.getPlanes()[0];
            int w=img.getWidth(), h=img.getHeight();
            int pixStride=plane.getPixelStride();
            int rowPadding=plane.getRowStride()-pixStride*w;
            Bitmap full=Bitmap.createBitmap(w+rowPadding/pixStride,h,Bitmap.Config.ARGB_8888);
            full.copyPixelsFromBuffer(plane.getBuffer());
            return full;
        }catch(Exception e){
            return null;
        }finally{
            if(img!=null){ try{ img.close(); }catch(Exception e2){} }
        }
    }

    // A scan's full-screen gold parse yields to the gold watch when the watch has
    // read the pinned HUD band recently — the watch zone is verified per-device,
    // the scan zone is a whole-screen guess that has latched wrong numbers.
    void applyScanGold(int scanGold){
        if(scanGold<0) return;
        if(android.os.SystemClock.uptimeMillis()-s.lastGoldWatchOkMs<15000){
            addScanLog("scan gold "+scanGold+" ignored — gold watch has a fresher read");
            return;
        }
        s.pool.setGold(scanGold);
    }

}
