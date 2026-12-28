package br.com.emcasa.pausa;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.os.*;
import android.view.accessibility.*;
import java.util.*;

/** Observa qual aplicativo esta aberto e cobre com a tela de bloqueio quando necessario. */
public class BlockService extends AccessibilityService {
    private final Handler h = new Handler(Looper.getMainLooper());
    private Store store;
    private Set<String> essential = new HashSet<String>();
    private long essentialAt, lastBlock;

    private final Runnable poll = new Runnable() {
        public void run() {
            check();
            h.removeCallbacks(this);
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm.isInteractive()) h.postDelayed(this, 3000);
        }
    };
    private final Runnable soon = new Runnable() { public void run() { check(); } };
    private final BroadcastReceiver screen = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { h.post(poll); }
    };
    private boolean registered;

    @Override protected void onServiceConnected() {
        store = new Store(this);
        if (!registered) {
            IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
            f.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(screen, f);
            registered = true;
        }
        h.post(poll);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (store == null) return;
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && e.getPackageName() != null
                && e.getClassName() != null && store.locked()) {
            String p = e.getPackageName().toString();
            if (!allowed(p) && isActivity(p, e.getClassName().toString())) { block(); return; }
        }
        check();
        h.removeCallbacks(soon);
        h.postDelayed(soon, 300);
    }

    private boolean isActivity(String p, String cls) {
        try {
            getPackageManager().getActivityInfo(new ComponentName(p, cls), 0);
            return true;
        } catch (Exception x) { return false; }
    }

    private boolean allowed(String p) {
        long now = SystemClock.elapsedRealtime();
        if (essential.isEmpty() || now - essentialAt > 30000) {
            essential = Apps.essential(this);
            essentialAt = now;
        }
        return essential.contains(p) || store.apps().contains(p) || p.equals(store.grantedApp());
    }

    private void check() {
        if (store == null || !store.locked()) return;
        List<AccessibilityWindowInfo> ws = getWindows();
        boolean seen = false;
        for (AccessibilityWindowInfo w : ws) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION || floating(w)) continue;
            seen = true;
            AccessibilityNodeInfo r = w.getRoot();
            if (r != null && r.getPackageName() != null && !allowed(r.getPackageName().toString())) { block(); return; }
        }
        if (!seen && ws.isEmpty()) {
            AccessibilityNodeInfo r = getRootInActiveWindow();
            if (r != null && r.getPackageName() != null && !allowed(r.getPackageName().toString())) block();
        }
    }

    /** Janela flutuante de video (API 26). */
    private static boolean floating(AccessibilityWindowInfo w) {
        try {
            return (Boolean) AccessibilityWindowInfo.class.getMethod("isInPictureInPictureMode").invoke(w);
        } catch (Exception x) { return false; }
    }

    private void block() {
        long now = SystemClock.elapsedRealtime(), d = now - lastBlock;
        if (d < 1500) return;
        // Ainda visivel logo depois de cobrir (tela dividida): volta para a tela inicial.
        if (d < 6000) performGlobalAction(GLOBAL_ACTION_HOME);
        lastBlock = now;
        startActivity(new Intent(this, BlockActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    @Override public void onInterrupt() {}
    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (registered) unregisterReceiver(screen);
        super.onDestroy();
    }
}
