package br.com.emcasa.pausa;

import android.content.*;
import android.content.pm.*;
import android.telecom.TelecomManager;
import java.text.Collator;
import java.util.*;

/** Descobre quais aplicativos existem e quais nunca sao bloqueados. */
final class Apps {
    static final class Item { String pkg, name; }

    /** Partes do sistema necessarias para ligar, atender, despertar, desbloquear e anexar arquivos. */
    private static final List<String> SYSTEM = Arrays.asList(
        "android", "com.android.systemui", "com.android.intentresolver",
        "com.android.phone", "com.android.server.telecom", "com.android.incallui",
        "com.samsung.android.incallui", "com.android.dialer", "com.google.android.dialer", "com.samsung.android.dialer",
        "com.android.contacts", "com.google.android.contacts", "com.samsung.android.app.contacts",
        "com.android.emergency", "com.google.android.apps.safetyhub", "com.sec.android.app.safetyassurance",
        "com.samsung.android.emergency", "com.android.cellbroadcastreceiver", "com.google.android.cellbroadcastreceiver",
        "com.android.cellbroadcastreceiver.module", "com.google.android.cellbroadcastreceiver.module",
        "com.android.deskclock", "com.google.android.deskclock", "com.sec.android.app.clockpackage",
        "com.android.permissioncontroller", "com.google.android.permissioncontroller", "com.lbe.security.miui",
        "com.samsung.android.biometrics.app.setting", "com.google.android.gms",
        "com.android.documentsui", "com.google.android.documentsui",
        "com.android.providers.media.module", "com.google.android.providers.media.module");
    private static final List<String> WHATS = Arrays.asList("com.whatsapp", "com.whatsapp.w4b");
    private static final Set<String> SUGGESTED = new HashSet<String>(Arrays.asList(
        "com.nu.production", "com.itau", "com.bradesco", "br.com.bb.android", "br.com.gabba.Caixa",
        "com.santander.app", "br.com.intermedium", "com.c6bank.app", "com.mercadopago.wallet", "com.picpay",
        "br.com.uol.ps.myaccount", "com.google.android.apps.walletnfcrel",
        "com.google.android.apps.maps", "com.waze", "com.ubercab", "com.taxis99",
        "com.spotify.music", "com.google.android.apps.youtube.music", "deezer.android.app", "com.amazon.mp3"));

    private Apps() {}

    static boolean isWhats(String p) { return WHATS.contains(p); }

    /** Permitem desligar ou remover o bloqueio, por isso nao entram na lista de liberados. */
    static boolean forbidden(String p) {
        return p.equals("com.android.settings") || p.contains("packageinstaller") || p.equals("com.android.vending")
            || p.equals("com.miui.securitycenter");
    }

    static List<Item> all(Context c) {
        PackageManager pm = c.getPackageManager();
        Map<String, Item> m = new HashMap<String, Item>();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
            String p = r.activityInfo.packageName;
            if (p.equals(c.getPackageName()) || m.containsKey(p)) continue;
            Item x = new Item();
            x.pkg = p;
            x.name = String.valueOf(r.activityInfo.applicationInfo.loadLabel(pm));
            m.put(p, x);
        }
        List<Item> l = new ArrayList<Item>(m.values());
        final Collator col = Collator.getInstance(new Locale("pt", "BR"));
        Collections.sort(l, new Comparator<Item>() {
            public int compare(Item a, Item b) { return col.compare(a.name, b.name); }
        });
        return l;
    }

    static String resolve(Context c, Intent i) {
        ResolveInfo r = c.getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        String p = r == null ? null : r.activityInfo.packageName;
        return p == null || p.equals("android") || forbidden(p) ? null : p;
    }
    static String dialer(Context c) {
        TelecomManager t = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
        String p = t == null ? null : t.getDefaultDialerPackage();
        return p != null ? p : resolve(c, new Intent(Intent.ACTION_DIAL));
    }
    static String clock(Context c) { return resolve(c, new Intent("android.intent.action.SHOW_ALARMS")); }

    static Set<String> suggested(Context c) {
        Set<String> s = new HashSet<String>(SUGGESTED);
        String cam = resolve(c, new Intent("android.media.action.STILL_IMAGE_CAMERA"));
        if (cam != null) s.add(cam);
        return s;
    }

    /** Liberados fixos: sistema essencial, telefone, relogio, WhatsApp e tela inicial. */
    static Set<String> essential(Context c) {
        Set<String> s = new HashSet<String>(SYSTEM);
        s.addAll(WHATS);
        s.add(c.getPackageName());
        s.add(dialer(c));
        s.add(clock(c));
        s.add(resolve(c, new Intent("com.android.phone.EmergencyDialer.DIAL")));
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo r : c.getPackageManager().queryIntentActivities(home, 0)) {
            if (!forbidden(r.activityInfo.packageName)) s.add(r.activityInfo.packageName);
        }
        s.remove(null);
        return s;
    }

    static boolean serviceOn(Context c) {
        String v = android.provider.Settings.Secure.getString(c.getContentResolver(), "enabled_accessibility_services");
        if (v == null) return false;
        ComponentName me = new ComponentName(c, BlockService.class);
        for (String s : v.split(":")) if (me.equals(ComponentName.unflattenFromString(s))) return true;
        return false;
    }
}
