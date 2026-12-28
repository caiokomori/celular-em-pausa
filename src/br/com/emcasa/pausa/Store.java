package br.com.emcasa.pausa;

import android.content.*;
import android.util.Base64;
import java.security.SecureRandom;
import java.util.*;

/** Configuracoes guardadas so neste celular. */
final class Store {
    private final SharedPreferences p;
    Store(Context c) { p = c.getSharedPreferences("pausa", Context.MODE_PRIVATE); }

    int start() { return p.getInt("inicio", 22 * 60); }
    int end() { return p.getInt("fim", 11 * 60); }
    void hours(int s, int e) { p.edit().putInt("inicio", s).putInt("fim", e).commit(); }

    boolean appsChosen() { return p.contains("apps"); }
    Set<String> apps() { return new HashSet<String>(p.getStringSet("apps", new HashSet<String>())); }
    void apps(Set<String> s) { p.edit().putStringSet("apps", new HashSet<String>(s)).commit(); }

    boolean hasPassword() { return p.contains("hash"); }
    void password(String s) throws Exception {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        p.edit().putString("sal", b64(salt)).putString("hash", b64(Rules.hash(s, salt)))
            .putInt("erros", 0).putLong("espera", 0).commit();
    }
    boolean check(String s) throws Exception {
        boolean ok = Rules.same(Rules.hash(s, un(p.getString("sal", ""))), un(p.getString("hash", "")));
        int n = ok ? 0 : p.getInt("erros", 0) + 1;
        long pen = Rules.penalty(n);
        p.edit().putInt("erros", n).putLong("espera", pen == 0 ? 0 : System.currentTimeMillis() + pen).commit();
        return ok;
    }
    int waitMinutes() {
        long d = p.getLong("espera", 0) - System.currentTimeMillis();
        return d <= 0 ? 0 : (int) (d / Rules.MIN) + 1;
    }

    /** app vazio = libera tudo. */
    void grant(String app, long minutes) {
        long now = System.currentTimeMillis();
        p.edit().putString("libApp", app).putLong("libDe", now).putLong("libAte", now + minutes * Rules.MIN).commit();
    }
    private boolean grantActive() {
        return Rules.grantActive(System.currentTimeMillis(), p.getLong("libDe", 0), p.getLong("libAte", 0));
    }
    String grantedApp() { return grantActive() ? p.getString("libApp", "") : ""; }

    static int nowMinutes() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }
    /** Bloqueio em vigor agora. So vale depois de a senha existir. */
    boolean locked() {
        if (!hasPassword() || !appsChosen()) return false;
        if (!Rules.inWindow(nowMinutes(), start(), end())) return false;
        return !(grantActive() && p.getString("libApp", "").isEmpty());
    }

    private static String b64(byte[] b) { return Base64.encodeToString(b, Base64.NO_WRAP); }
    private static byte[] un(String s) { return Base64.decode(s, Base64.NO_WRAP); }
}
