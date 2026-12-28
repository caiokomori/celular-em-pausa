package br.com.emcasa.pausa;

import android.app.*;
import android.content.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Tela mostrada no lugar de um aplicativo bloqueado. */
public class BlockActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private Store store;
    private TextView left;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!store.locked()) { finish(); return; }
            left.setText("Faltam " + Rules.duration(Rules.minutesUntil(Store.nowMinutes(), store.end())));
            h.postDelayed(this, 10000);
        }
    };

    @Override protected void onResume() {
        super.onResume();
        store = new Store(this);
        draw();
        h.post(tick);
    }
    @Override protected void onPause() { h.removeCallbacks(tick); super.onPause(); }

    private void draw() {
        LinearLayout l = Ui.page(this);
        Ui.text(l, "Celular em pausa", 30, Ui.TXT, 24);
        Ui.text(l, "Liberação às " + Rules.hhmm(store.end()), 18, Ui.GOLD, 8);
        left = Ui.text(l, "", 15, Ui.SOFT, 4);
        Ui.text(l, "Disponíveis agora", 15, Ui.SOFT, 32);
        Set<String> ok = store.apps();
        ok.add(Apps.dialer(this));
        ok.add(Apps.clock(this));
        if (!store.grantedApp().isEmpty()) ok.add(store.grantedApp());
        List<Apps.Item> first = new ArrayList<Apps.Item>(), rest = new ArrayList<Apps.Item>();
        for (Apps.Item i : Apps.all(this)) {
            if (Apps.isWhats(i.pkg)) first.add(i);
            else if (ok.contains(i.pkg)) rest.add(i);
        }
        first.addAll(rest);
        for (final Apps.Item i : first) {
            Button b = Ui.button(l, i.name, false, 8, new View.OnClickListener() {
                public void onClick(View v) { open(i.pkg); }
            });
            b.setGravity(android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
            try {
                Drawable d = getPackageManager().getApplicationIcon(i.pkg);
                d.setBounds(0, 0, Ui.dp(this, 28), Ui.dp(this, 28));
                b.setCompoundDrawables(d, null, null, null);
                b.setCompoundDrawablePadding(Ui.dp(this, 14));
            } catch (Exception x) { /* sem icone */ }
        }
        Ui.button(l, "Senha de emergência", true, 32, new View.OnClickListener() {
            public void onClick(View v) {
                Ui.askPassword(BlockActivity.this, new Ui.Ok() { public void run() { choose(); } });
            }
        });
    }

    private void open(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) startActivity(i);
    }

    private void choose() {
        final int rest = Rules.minutesUntil(Store.nowMinutes(), store.end());
        String[] o = {"Tudo, por 15 minutos", "Tudo, por 1 hora", "Tudo, até o próximo bloqueio (" + Rules.hhmm(store.start()) + ")", "Só um aplicativo, por 1 hora"};
        new AlertDialog.Builder(this).setTitle("O que liberar?").setItems(o, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 3) { chooseApp(); return; }
                store.grant("", w == 0 ? 15 : w == 1 ? 60 : rest);
                finish();
            }
        }).setNegativeButton("Cancelar", null).show();
    }

    private void chooseApp() {
        final List<Apps.Item> l = new ArrayList<Apps.Item>();
        Set<String> ess = Apps.essential(this);
        for (Apps.Item i : Apps.all(this))
            if (!Apps.forbidden(i.pkg) && !store.apps().contains(i.pkg) && !ess.contains(i.pkg)) l.add(i);
        String[] n = new String[l.size()];
        for (int k = 0; k < n.length; k++) n[k] = l.get(k).name;
        new AlertDialog.Builder(this).setTitle("Qual aplicativo?").setItems(n, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                store.grant(l.get(w).pkg, 60);
                open(l.get(w).pkg);
            }
        }).setNegativeButton("Cancelar", null).show();
    }

    @Override public void onBackPressed() {
        startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
