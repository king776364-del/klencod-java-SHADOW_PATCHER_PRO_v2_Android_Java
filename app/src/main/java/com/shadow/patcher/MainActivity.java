package com.shadow.patcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int CREATE_APK = 701;
    private static final int PICK_APP = 702;
    private static final int GOLD = Color.rgb(212, 175, 55);
    private static final int BG = Color.rgb(12, 12, 14);
    private static final int PANEL = Color.rgb(25, 24, 23);
    private LinearLayout root, content;
    private final ArrayList<AppEntry> apps = new ArrayList<>();
    private AppEntry pendingExport;

    static class AppEntry {
        String label, pkg, apk;
        boolean system;
        AppEntry(String l, String p, String a, boolean s) {
            label=l; pkg=p; apk=a; system=s;
        }
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        showHome();
    }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(14));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size);
        t.setTextColor(color); t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(dp(8), dp(5), dp(8), dp(5)); return t;
    }
    private Button button(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.BLACK);
        b.setAllCaps(false); b.setTextSize(14); b.setBackground(shape(GOLD, GOLD));
        b.setOnClickListener(v -> action.run()); return b;
    }
    private void begin(String title, String subtitle) {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        setContentView(root);
        LinearLayout header = new LinearLayout(this); header.setPadding(dp(18),dp(18),dp(18),dp(12));
        header.setOrientation(LinearLayout.VERTICAL); header.setBackgroundColor(Color.BLACK);
        TextView brand = text("◆  SHADOW PATCHER", 21, GOLD, true);
        header.addView(brand);
        header.addView(text(title, 18, Color.WHITE, true));
        header.addView(text(subtitle, 12, Color.LTGRAY, false));
        root.addView(header);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this); content.setPadding(dp(14),dp(14),dp(14),dp(24));
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content); root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        TextView footer = text("SHADOW PATCHER  •  أدوات محلية آمنة", 11, GOLD, false);
        footer.setGravity(Gravity.CENTER); footer.setPadding(4,dp(10),4,dp(10)); root.addView(footer);
    }
    private void card(String title, String desc, View actionView) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12),dp(10),dp(12),dp(10)); box.setBackground(shape(PANEL,0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(10);
        content.addView(box,lp);
        box.addView(text(title,16,GOLD,true));
        box.addView(text(desc,13,Color.LTGRAY,false));
        if(actionView!=null) {
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1,-2);
            ap.topMargin=dp(8); box.addView(actionView,ap);
        }
    }
    private void showHome() {
        begin("لوحة التحكم", "إدارة التطبيقات • تحليل الأذونات • نسخ APK • مختبر تجريبي");
        card("تطبيقاتي المثبتة", "استعراض التطبيقات المثبتة واختيار تطبيق لعرض معلوماته أو حفظ ملف APK.",
                button("فتح مدير التطبيقات", this::showApps));
        card("تحليل أذونات تطبيق", "يعرض الأذونات المعلنة في ملف التطبيق، دون تعديل التطبيق أو تجاوز حمايته.",
                button("اختيار تطبيق للتحليل", this::chooseForPermissions));
        card("مختبر اختبار المشتريات", "محاكاة محلية للتدفق التجريبي فقط. لا ينفذ شراءً حقيقياً ولا يفتح مشتريات مدفوعة.",
                button("فتح المختبر التجريبي", this::showLab));
        card("حول التطبيق", "الإصدار 1.0 • Android Java • يعمل دون اتصال بعد التثبيت.",
                button("عرض معلومات المشروع", () -> info("SHADOW PATCHER\nنسخة أولية لإدارة التطبيقات وتحليلها محلياً.\nلا يتضمن تجاوز الفوترة أو إزالة الإعلانات أو تعطيل التحقق من التراخيص.")));
    }

    private ArrayList<AppEntry> loadApps() {
        ArrayList<AppEntry> out = new ArrayList<>();
        PackageManager pm = getPackageManager();
        try {
            List<PackageInfo> list = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);
            for(PackageInfo p:list) {
                ApplicationInfo ai=p.applicationInfo;
                if(ai==null) continue;
                String label=pm.getApplicationLabel(ai).toString();
                out.add(new AppEntry(label,p.packageName,ai.sourceDir,
                        (ai.flags & ApplicationInfo.FLAG_SYSTEM)!=0));
            }
        } catch(Exception e) { info("تعذر قراءة التطبيقات: "+e.getMessage()); }
        Collections.sort(out,(a,b)->a.label.compareToIgnoreCase(b.label));
        return out;
    }
    private void showApps() {
        begin("مدير التطبيقات", "اضغط على تطبيق لعرض التفاصيل أو تصدير APK");
        apps.clear(); apps.addAll(loadApps());
        EditText search = new EditText(this); search.setSingleLine(true);
        search.setHint("ابحث باسم التطبيق أو الحزمة"); search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.GRAY); search.setBackground(shape(PANEL,GOLD));
        content.addView(search,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        Runnable render = () -> {
            list.removeAllViews();
            String q=search.getText().toString().toLowerCase(Locale.ROOT);
            int count=0;
            for(AppEntry a:apps) {
                if(!a.label.toLowerCase(Locale.ROOT).contains(q) && !a.pkg.toLowerCase(Locale.ROOT).contains(q)) continue;
                count++;
                TextView row=text((a.system?"⚙ ":"● ")+a.label+"\n"+a.pkg,14,Color.WHITE,true);
                row.setBackground(shape(PANEL,0)); row.setPadding(dp(12),dp(12),dp(12),dp(12));
                LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.topMargin=dp(7);
                list.addView(row,rp); row.setOnClickListener(v->appDetails(a));
            }
            if(count==0) list.addView(text("لا توجد نتائج.",14,Color.LTGRAY,false));
        };
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int af){}
            public void onTextChanged(CharSequence s,int st,int before,int count){render.run();}
            public void afterTextChanged(android.text.Editable e){}
        });
        render.run();
        content.addView(button("تحديث القائمة",this::showApps));
    }

    private String sha256File(String path) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            InputStream in = new FileInputStream(path);
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            in.close();
            byte[] digest = md.digest();
            StringBuilder out = new StringBuilder();
            for (byte b : digest) out.append(String.format(Locale.ROOT, "%02X", b));
            return out.toString();
        } catch (Exception e) { return "غير متاح: " + e.getMessage(); }
    }

    private void appDetails(AppEntry a) {
        String ver="غير معروف";
        try { ver=getPackageManager().getPackageInfo(a.pkg,0).versionName; } catch(Exception ignored){}
        String details="الاسم: "+a.label+"\nالحزمة: "+a.pkg+"\nالإصدار: "+ver+
                "\nالنوع: "+(a.system?"تطبيق نظام":"تطبيق مستخدم")+"\nمسار APK: "+a.apk;
        new AlertDialog.Builder(this).setTitle("تفاصيل التطبيق").setMessage(details)
            .setPositiveButton("تصدير APK",(d,w)->exportApk(a))
            .setNeutralButton("الأذونات",(d,w)->showPermissions(a))
            .setNegativeButton("إغلاق",null).show();
    }
    private void exportApk(AppEntry a) {
        File f=new File(a.apk);
        if(!f.exists()){info("ملف APK غير متاح لهذا التطبيق.");return;}
        pendingExport=a;
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/vnd.android.package-archive");
        i.putExtra(Intent.EXTRA_TITLE,a.label.replaceAll("[^a-zA-Z0-9._-]","_")+".apk");
        startActivityForResult(i,CREATE_APK);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK || data==null) return;
        if(requestCode==CREATE_APK && pendingExport!=null) {
            copyUri(new File(pendingExport.apk),data.getData());
        } else if(requestCode==PICK_APP) {
            String pkg=data.getStringExtra("pkg");
            for(AppEntry a:apps) if(a.pkg.equals(pkg)){showPermissions(a);break;}
        }
    }
    private void copyUri(File source, Uri target) {
        try(InputStream in=new FileInputStream(source); OutputStream out=getContentResolver().openOutputStream(target)) {
            byte[] buf=new byte[8192]; int n; while((n=in.read(buf))>0) out.write(buf,0,n);
            info("تم حفظ نسخة APK بنجاح.");
        } catch(Exception e){info("فشل التصدير: "+e.getMessage());}
    }
    private void chooseForPermissions() { showApps(); }
    private void showPermissions(AppEntry a) {
        try {
            PackageInfo p=getPackageManager().getPackageInfo(a.pkg,PackageManager.GET_PERMISSIONS);
            StringBuilder sb=new StringBuilder();
            if(p.requestedPermissions!=null) for(String perm:p.requestedPermissions) sb.append("• ").append(perm).append("\n");
            if(sb.length()==0) sb.append("لم يعلن التطبيق عن أذونات في البيان.");
            new AlertDialog.Builder(this).setTitle("الأذونات: "+a.label).setMessage(sb.toString())
                .setPositiveButton("حسناً",null).show();
        } catch(Exception e){info("تعذر تحليل الأذونات: "+e.getMessage());}
    }
    private void showLab() {
        begin("مختبر المشتريات التجريبي", "محاكاة تعليمية محلية — لا توجد معاملة مالية حقيقية");
        card("بيئة الاختبار", "هذا المختبر لا يتصل بمتجر Google Play ولا يمنح منتجات مدفوعة. استخدمه لاختبار واجهة تطبيق تملكه.",
                null);
        final TextView state=text("الحالة: لم يبدأ الاختبار",14,Color.WHITE,true);
        state.setBackground(shape(PANEL,0)); content.addView(state);
        content.addView(button("1. بدء جلسة اختبار",()->state.setText("الحالة: بدأت جلسة اختبار محلية")));
        content.addView(button("2. محاكاة نجاح الشراء",()->state.setText("الحالة: نجاح تجريبي فقط — لم يتم الدفع")));
        content.addView(button("3. محاكاة إلغاء العملية",()->state.setText("الحالة: ألغى المستخدم العملية تجريبياً")));
        content.addView(button("4. إعادة ضبط المختبر",()->state.setText("الحالة: لم يبدأ الاختبار")));
        card("ملاحظة للمطور", "للاختبار الحقيقي استخدم حسابات اختبار Google Play Billing وبيئة تطبيقك التجريبية، ولا تستخدم هذا المحاكي لتزوير إيصالات أو فتح مشتريات في تطبيقات الآخرين.",null);
    }
    private void info(String s) {
        new AlertDialog.Builder(this).setTitle("SHADOW PATCHER").setMessage(s).setPositiveButton("موافق",null).show();
    }
}