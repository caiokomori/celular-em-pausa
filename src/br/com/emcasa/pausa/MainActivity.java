package br.com.emcasa.pausa;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Configuracao em tres passos e situacao atual. */
public class MainActivity extends Activity {
    private Store store;

    @Override protected void onResume() { super.onResume(); store = new Store(this); draw(); }

    private void draw() {
        boolean apps = store.appsChosen(), pass = store.hasPassword(), on = Apps.serviceOn(this);
        LinearLayout l = Ui.page(this);
        Ui.text(l, "Celular em Pausa", 30, Ui.TXT, 0);
        String when = "das " + Rules.hhmm(store.start()) + " às " + Rules.hhmm(store.end()) + ", todos os dias";
        boolean ready = apps && pass && on;
        Ui.text(l, ready ? "Ativo " + when : "Configuração incompleta", 18, Ui.GOLD, 8);
        if (!ready) Ui.text(l, "O bloqueio funciona " + when + ". Faltam os passos sem a marca \"Feito\".", 15, Ui.SOFT, 8);

        step(l, "1. Aplicativos liberados", apps, "WhatsApp, telefone e relógio já ficam liberados. Marque também banco, mapas, câmera e música.",
            apps ? "Alterar aplicativos" : "Escolher aplicativos", new Ui.Ok() { public void run() { pickApps(); } }, true);
        step(l, "2. Senha de emergência", pass, "Para outra pessoa cadastrar, sem contar qual é. Depois disso, qualquer mudança aqui pede a senha.",
            pass ? "Trocar senha" : "Cadastrar senha", new Ui.Ok() { public void run() { newPassword(); } }, true);
        step(l, "3. Permissão de acessibilidade", on, "Na tela seguinte, abra Celular em Pausa e ative. Se aparecer \"configuração restrita\", use o botão de informações abaixo, toque nos três pontos e em \"Permitir configurações restritas\".",
            on ? null : "Abrir acessibilidade", new Ui.Ok() { public void run() { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } }, false);
        if (!on) Ui.button(l, "Informações do aplicativo", false, 8, new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        });
        Ui.text(l, "Horário", 20, Ui.TXT, 32);
        guarded(l, "Alterar horário", new Ui.Ok() { public void run() { pickHours(); } }, 12);
    }

    private void step(LinearLayout l, String title, boolean done, String body, String label, final Ui.Ok act, boolean guard) {
        Ui.text(l, title, 20, Ui.TXT, 32);
        if (done) Ui.text(l, "Feito", 15, Ui.GOLD, 2);
        else Ui.text(l, body, 15, Ui.SOFT, 4);
        if (label == null) return;
        if (guard) guarded(l, label, act, 12);
        else Ui.button(l, label, true, 12, new View.OnClickListener() { public void onClick(View v) { act.run(); } });
    }

    private void guarded(LinearLayout l, String label, final Ui.Ok act, int top) {
        Ui.button(l, label, false, top, new View.OnClickListener() {
            public void onClick(View v) {
                if (store.hasPassword()) Ui.askPassword(MainActivity.this, act); else act.run();
            }
        });
    }

    private void pickApps() {
        final List<Apps.Item> l = new ArrayList<Apps.Item>();
        Set<String> ess = Apps.essential(this);
        for (Apps.Item i : Apps.all(this)) if (!Apps.forbidden(i.pkg) && !ess.contains(i.pkg)) l.add(i);
        Set<String> cur = store.appsChosen() ? store.apps() : Apps.suggested(this);
        String[] n = new String[l.size()];
        final boolean[] on = new boolean[n.length];
        for (int k = 0; k < n.length; k++) { n[k] = l.get(k).name; on[k] = cur.contains(l.get(k).pkg); }
        new AlertDialog.Builder(this).setTitle("Sempre liberados")
            .setMultiChoiceItems(n, on, new DialogInterface.OnMultiChoiceClickListener() {
                public void onClick(DialogInterface d, int w, boolean c) { on[w] = c; }
            })
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    Set<String> s = new HashSet<String>();
                    for (int k = 0; k < on.length; k++) if (on[k]) s.add(l.get(k).pkg);
                    store.apps(s);
                    draw();
                }
            }).show();
    }

    private void newPassword() {
        final EditText a = Ui.field(this, "Nova senha (mínimo 6 caracteres)"), b = Ui.field(this, "Repetir a senha");
        new AlertDialog.Builder(this).setTitle("Senha de emergência").setView(Ui.form(this, a, b))
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    String s = a.getText().toString();
                    if (s.length() < 6) { Ui.toast(MainActivity.this, "A senha precisa de pelo menos 6 caracteres."); return; }
                    if (!s.equals(b.getText().toString())) { Ui.toast(MainActivity.this, "As senhas não são iguais."); return; }
                    try { store.password(s); draw(); Ui.toast(MainActivity.this, "Senha salva."); }
                    catch (Exception x) { Ui.toast(MainActivity.this, "Não foi possível salvar a senha."); }
                }
            }).show();
    }

    private void pickHours() {
        time("Início do bloqueio", store.start(), new Got() { public void at(final int s) {
            time("Fim do bloqueio", store.end(), new Got() { public void at(int e) {
                if (s == e) { Ui.toast(MainActivity.this, "Início e fim precisam ser diferentes."); return; }
                store.hours(s, e);
                draw();
            } });
        } });
    }
    private interface Got { void at(int m); }
    private void time(String title, int m, final Got g) {
        TimePickerDialog d = new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            public void onTimeSet(TimePicker v, int hh, int mm) { g.at(hh * 60 + mm); }
        }, m / 60, m % 60, true);
        d.setTitle(title);
        d.show();
    }
}
