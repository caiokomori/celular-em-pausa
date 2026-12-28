package br.com.emcasa.pausa;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.widget.*;

/** Pecas de tela e pedido de senha. */
final class Ui {
    static final int TXT = 0xFFF1EDE4, SOFT = 0xFFA9B4BF, GOLD = 0xFFE8B45A, CARD = 0xFF1D2630, BG = 0xFF12181F;
    interface Ok { void run(); }
    private Ui() {}

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static LinearLayout page(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(a, 24), dp(a, 32), dp(a, 24), dp(a, 32));
        ScrollView s = new ScrollView(a);
        s.setBackgroundColor(BG);
        s.setFitsSystemWindows(true);
        s.addView(l);
        a.setContentView(s);
        return l;
    }
    static TextView text(LinearLayout l, String s, float sp, int color, int top) {
        TextView t = new TextView(l.getContext());
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.15f);
        if (sp >= 20) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        l.addView(t, lp(l, top));
        return t;
    }
    static Button button(LinearLayout l, String s, boolean main, int top, View.OnClickListener on) {
        Button b = new Button(l.getContext());
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(main ? BG : TXT);
        GradientDrawable g = new GradientDrawable();
        g.setColor(main ? GOLD : CARD);
        g.setCornerRadius(dp(l.getContext(), 12));
        b.setBackground(g);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(l.getContext(), 52));
        b.setOnClickListener(on);
        l.addView(b, lp(l, top));
        return b;
    }
    static LinearLayout.LayoutParams lp(View v, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(v.getContext(), top);
        return p;
    }
    static EditText field(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }
    static LinearLayout form(Context c, View... vs) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), 0);
        for (View v : vs) l.addView(v);
        return l;
    }
    static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); }

    static void askPassword(final Activity a, final Ok ok) {
        final Store s = new Store(a);
        if (s.waitMinutes() > 0) { toast(a, "Muitas tentativas. Aguarde " + s.waitMinutes() + " min."); return; }
        final EditText e = field(a, "Senha de emergência");
        new AlertDialog.Builder(a).setTitle("Senha de emergência").setView(form(a, e))
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    try {
                        if (s.waitMinutes() > 0) toast(a, "Muitas tentativas. Aguarde.");
                        else if (s.check(e.getText().toString())) ok.run();
                        else toast(a, s.waitMinutes() > 0 ? "Senha incorreta. Aguarde " + s.waitMinutes() + " min." : "Senha incorreta.");
                    } catch (Exception x) { toast(a, "Não foi possível verificar a senha."); }
                }
            }).show();
    }
}
