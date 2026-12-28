package br.com.emcasa.pausa;

import java.security.MessageDigest;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Regras puras, sem dependencia do Android (testaveis no computador). */
final class Rules {
    static final long MIN = 60000L;
    private Rules() {}

    /** Minutos do dia. Suporta intervalo que cruza a meia-noite. Inicio igual ao fim = sem bloqueio. */
    static boolean inWindow(int now, int start, int end) {
        if (start == end) return false;
        return start < end ? now >= start && now < end : now >= start || now < end;
    }

    /** Minutos ate o fim do bloqueio atual. */
    static int minutesUntil(int now, int target) {
        int d = target - now;
        return d <= 0 ? d + 1440 : d;
    }

    /** Liberacao valida; se o relogio voltar para antes da concessao, ela deixa de valer. */
    static boolean grantActive(long now, long from, long until) {
        return until > 0 && now >= from && now < until;
    }

    /** Espera apos erros: nada ate 4; 5 min no 5o; dobra a cada novo erro, ate 80 min. */
    static long penalty(int failures) {
        if (failures < 5) return 0;
        return 5 * MIN << Math.min(failures - 5, 4);
    }

    static byte[] hash(String password, byte[] salt) throws Exception {
        PBEKeySpec s = new PBEKeySpec(password.toCharArray(), salt, 120000, 256);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(s).getEncoded();
    }

    static boolean same(byte[] a, byte[] b) { return MessageDigest.isEqual(a, b); }

    static String hhmm(int m) { return String.format(java.util.Locale.ROOT, "%02d:%02d", m / 60, m % 60); }

    static String duration(int m) {
        if (m < 60) return m + " min";
        return m / 60 + " h" + (m % 60 == 0 ? "" : " " + m % 60 + " min");
    }
}
