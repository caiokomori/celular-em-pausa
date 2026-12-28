package br.com.emcasa.pausa;
public class T {
    static int n; static void ok(boolean b, String s){ n++; if(!b) throw new AssertionError(s); }
    public static void main(String[] x) throws Exception {
        int s=1320,e=660;
        for(int m=0;m<1440;m++) ok(Rules.inWindow(m,s,e)==(m>=1320||m<660),"w"+m);
        ok(!Rules.inWindow(600,500,500),"igual"); ok(Rules.inWindow(600,500,700)&&!Rules.inWindow(700,500,700),"dia");
        ok(Rules.minutesUntil(1320,660)==780,"780"); ok(Rules.minutesUntil(659,660)==1,"1");
        ok(Rules.grantActive(10,5,20)&&!Rules.grantActive(20,5,20)&&!Rules.grantActive(4,5,20)&&!Rules.grantActive(4,0,0),"g");
        ok(Rules.penalty(4)==0&&Rules.penalty(5)==300000&&Rules.penalty(6)==600000&&Rules.penalty(50)==4800000,"p");
        byte[] a={1,2},b={3,4};
        ok(Rules.same(Rules.hash("Segredo1",a),Rules.hash("Segredo1",a)),"h");
        ok(!Rules.same(Rules.hash("Segredo1",a),Rules.hash("segredo1",a)),"h2"); ok(!Rules.same(Rules.hash("Segredo1",a),Rules.hash("Segredo1",b)),"h3");
        ok(Rules.hhmm(660).equals("11:00")&&Rules.duration(780).equals("13 h")&&Rules.duration(61).equals("1 h 1 min"),"f");
        System.out.println("OK "+n);
    }
}
