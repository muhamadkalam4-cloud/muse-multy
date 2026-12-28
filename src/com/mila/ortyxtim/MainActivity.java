package com.mila.ortyxtim;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.text.Editable;
import android.text.TextWatcher;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Collections;
import java.util.Comparator;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    private List<Staff> staff;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private static final int REQ_PHOTO = 55;
    private static final int REQ_EXPORT = 56;
    private static final int REQ_IMPORT = 57;
    private String searchQuery = "";
    private String sortMode = "recent"; // recent | manual
    private LinearLayout gridBox;
    private boolean unlocked = false;
    private long pendingPhotoId = -1;
    private boolean inChat = false;
    private String chatMode = "Diskusi";
    private LinearLayout chatBox;
    private ScrollView chatScroll;
    private final List<String[]> messages = new ArrayList<>(); // sender, text
    private static final int[] COLORS = {0xFF283593,0xFF00A86B,0xFF7B1FA2,0xFFF59E0B,
        0xFF00838F,0xFFC2185B,0xFF1565C0,0xFF558B2F};

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        staff = Store.load(this);
        sortMode = prefs().getString("sort_mode", "recent");
        loadChat();
        if (pinIsSet()) showPinLock(); else { unlocked = true; showHome(); }
    }
    @Override public void onBackPressed() {
        if (!unlocked) finish(); else if (inChat) showHome(); else super.onBackPressed();
    }

    // ---------- helpers ----------
    int dp(int v){ return Math.round(v*getResources().getDisplayMetrics().density); }
    TextView tv(String t,float size,int color,boolean bold){
        TextView v=new TextView(this); v.setText(t); v.setTextSize(size);
        v.setTextColor(color); if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
    GradientDrawable round(int fill,int stroke,float r){
        GradientDrawable g=new GradientDrawable(); g.setColor(fill);
        g.setCornerRadius(dp((int)r)); if(stroke!=0)g.setStroke(dp(1),stroke);
        return g;
    }
    GradientDrawable grad(int c1,int c2,int stroke,float r){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{c1,c2}); g.setCornerRadius(dp((int)r));
        if(stroke!=0)g.setStroke(dp(1),stroke); return g;
    }
    Button compact(Button b){
        b.setMinWidth(0); b.setMinimumWidth(0);
        b.setMinHeight(0); b.setMinimumHeight(0);
        b.setSingleLine(true);
        return b;
    }
    LinearLayout.LayoutParams lp(int w,int h){ return new LinearLayout.LayoutParams(w,h); }
    LinearLayout.LayoutParams lpw(){ return lp(ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT); }
    LinearLayout.LayoutParams lpm(){ return lp(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); }

    class BgView extends View {
        BgView(){ super(MainActivity.this); }
        @Override protected void onDraw(Canvas c){
            int w=getWidth(),h=getHeight(); if(w==0||h==0)return;
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0,0,w,h,0xFF3B0F6E,0xFF0057D9,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p); p.setShader(null);
            p.setColor(0x22FFFFFF); p.setStrokeWidth(1);
            for(int x=0;x<w;x+=dp(36))c.drawLine(x,0,x,h,p);
            for(int y=0;y<h;y+=dp(36))c.drawLine(0,y,w,y,p);
            Random r=new Random(42); p.setColor(0xAAFFFFFF);
            for(int i=0;i<90;i++){ float x=r.nextFloat()*w,y=r.nextFloat()*h;
                c.drawCircle(x,y,r.nextFloat()*2f+0.6f,p); }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            for(int k=0;k<3;k++){
                p.setColor(k==0?0xCCBFEFFF:0x661E90FF);
                Path path=new Path(); float base=h-dp(70)-k*dp(26);
                path.moveTo(0,base);
                for(int x=0;x<=w;x+=dp(16)){
                    float y=base+(float)Math.sin((x/(float)w)*Math.PI*2.2+k)*dp(34);
                    path.lineTo(x,y);
                }
                c.drawPath(path,p);
            }
        }
    }
    class AvatarView extends View {
        final Staff s; AvatarView(Staff s){ super(MainActivity.this); this.s=s; }
        @Override protected void onDraw(Canvas c){
            int w=getWidth(),h=getHeight(),r=Math.min(w,h)/2;
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            Bitmap bmp=null;
            if(s.photo!=null && !s.photo.isEmpty()){
                File f=new File(s.photo); if(f.exists()) bmp=BitmapFactory.decodeFile(s.photo);
            }
            if(bmp!=null){
                c.save(); Path clip=new Path();
                clip.addCircle(w/2f,h/2f,r,Path.Direction.CW); c.clipPath(clip);
                int side=Math.min(bmp.getWidth(),bmp.getHeight());
                Bitmap sq=Bitmap.createBitmap(bmp,(bmp.getWidth()-side)/2,(bmp.getHeight()-side)/2,side,side);
                c.drawBitmap(Bitmap.createScaledBitmap(sq,w,h,true),0,0,p); c.restore();
            } else {
                p.setShader(new LinearGradient(0,0,w,h,lighten(s.color),s.color,Shader.TileMode.CLAMP));
                c.drawCircle(w/2f,h/2f,r,p); p.setShader(null);
                p.setColor(0x55FFFFFF);
                c.drawCircle(w*0.36f,h*0.30f,r*0.42f,p);
                p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(r*0.78f);
                Paint.FontMetrics fm=p.getFontMetrics();
                c.drawText(s.initials(),w/2f,h/2f-(fm.ascent+fm.descent)/2f,p);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2)); p.setColor(0xFF4DD8FF);
            c.drawCircle(w/2f,h/2f,r-dp(1),p);
        }
        int lighten(int col){
            int r=Math.min(255,Color.red(col)+70),g=Math.min(255,Color.green(col)+70),
                b=Math.min(255,Color.blue(col)+70);
            return Color.rgb(r,g,b);
        }
    }
    FrameLayout screen(ScrollView scroll){
        FrameLayout f=new FrameLayout(this);
        f.addView(new BgView(),new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        f.addView(scroll,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        return f;
    }
    TextView pill(String t,int textColor,int stroke){
        TextView v=tv(t,12,textColor,false);
        v.setPadding(dp(12),dp(5),dp(12),dp(5));
        v.setBackground(round(0x3300B0FF,stroke,20));
        return v;
    }

    // ---------- home ----------
    void showHome(){
        inChat=false;
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(18),dp(16),dp(90));
        scroll.addView(root);

        // header
        LinearLayout head=new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo=tv("★",32,0xFF29D8FF,true); logo.setPadding(0,0,dp(8),0);
        head.addView(logo);
        LinearLayout titles=new LinearLayout(this); titles.setOrientation(LinearLayout.VERTICAL);
        TextView app=new TextView(this); app.setTextSize(27); app.setTypeface(Typeface.DEFAULT_BOLD);
        app.setText(android.text.Html.fromHtml("<font color=\"#FFFFFF\">MUSE </font><font color=\"#29D8FF\">MULTY</font>"));
        app.setSingleLine(true); app.setEllipsize(android.text.TextUtils.TruncateAt.END); titles.addView(app);
        titles.addView(tv("Bersama, kita lebih kuat",13,0xFFBFE9FF,false));
        head.addView(titles,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
        Button vpn=new Button(this); compact(vpn); vpn.setText("🛡️ VPN"); vpn.setAllCaps(false);
        vpn.setTextColor(Color.WHITE); vpn.setBackground(round(0x331E90FF,0xFF4DD8FF,22));
        vpn.setOnClickListener(v->{
            try{ startActivity(new Intent(Settings.ACTION_VPN_SETTINGS)); }
            catch(Exception e){
                try{ startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                catch(Exception e2){ toast("Pengaturan VPN tidak bisa dibuka di HP ini."); }
            }
        });
        head.addView(vpn);
        Button appGear=new Button(this); appGear.setText("⚙"); appGear.setTextSize(17);
        appGear.setTextColor(0xFFBFE9FF); appGear.setBackground(round(0x331E90FF,0xFF4DD8FF,22));
        appGear.setPadding(0,0,0,0);
        LinearLayout.LayoutParams agl=lp(dp(46),dp(46)); agl.setMargins(dp(8),0,0,0);
        head.addView(appGear,agl);
        appGear.setOnClickListener(v->showAppSettings());
        root.addView(head);

        // welcome card
        LinearLayout welcome=new LinearLayout(this);
        welcome.setOrientation(LinearLayout.VERTICAL);
        welcome.setPadding(dp(18),dp(16),dp(18),dp(16));
        welcome.setBackground(grad(0xCC2A1470,0xCC0B3D91,0xFF4DD8FF,24));
        LinearLayout.LayoutParams wp=lpm(); wp.setMargins(0,dp(18),0,0); welcome.setLayoutParams(wp);
        welcome.addView(tv("👋 Halo, Bos",24,Color.WHITE,true));
        TextView sub=tv("Login akun AI kamu dan kelola tim\ndalam satu tempat.",15,0xFFE3F4FF,false);
        sub.setPadding(0,dp(6),0,dp(10)); welcome.addView(sub);
        LinearLayout pr=new LinearLayout(this);
        pr.addView(pill("●  Sesi login terpisah",0xFF7CFFB2,0xFF2ECC71));
        TextView ver=pill("v2.1",0xFFBFE9FF,0xFF4DD8FF);
        LinearLayout.LayoutParams vl=lpw(); vl.setMargins(dp(8),0,0,0); pr.addView(ver,vl);
        welcome.addView(pr);
        root.addView(welcome);

        // group chat card
        LinearLayout gc=new LinearLayout(this);
        gc.setOrientation(LinearLayout.HORIZONTAL); gc.setGravity(Gravity.CENTER_VERTICAL);
        gc.setPadding(dp(18),dp(16),dp(14),dp(16));
        gc.setBackground(grad(0xE60B2A6B,0xE6051233,0xFF4DD8FF,26));
        LinearLayout.LayoutParams gp=lpm(); gp.setMargins(0,dp(14),0,0); gc.setLayoutParams(gp);
        gc.addView(tv("👥",30,Color.WHITE,false));
        LinearLayout gt=new LinearLayout(this); gt.setOrientation(LinearLayout.VERTICAL);
        gt.setPadding(dp(12),0,dp(8),0);
        gt.addView(tv("Grup Chat Tim",20,Color.WHITE,true));
        gt.addView(tv(staff.size()+" Agent aktif • @mention & diskusi",13,0xFFBFE9FF,false));
        gc.addView(gt,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
        Button buka=new Button(this); compact(buka); buka.setText("Buka  ›"); buka.setAllCaps(false);
        buka.setTextColor(Color.WHITE); buka.setTypeface(Typeface.DEFAULT_BOLD);
        buka.setBackground(round(0xFF12B5F5,0,24));
        buka.setOnClickListener(v->showChat());
        gc.addView(buka);
        gc.setOnClickListener(v->showChat());
        root.addView(gc);

        // staff header
        LinearLayout sh=new LinearLayout(this);
        sh.setOrientation(LinearLayout.HORIZONTAL); sh.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams shp=lpm(); shp.setMargins(0,dp(22),0,dp(10)); sh.setLayoutParams(shp);
        LinearLayout st=new LinearLayout(this); st.setOrientation(LinearLayout.VERTICAL);
        st.addView(tv("👥  Staff Tim",22,Color.WHITE,true));
        st.addView(tv("Ketuk ⚙ untuk ubah nama, logo, dan tugas",13,0xFFBFE9FF,false));
        sh.addView(st,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
        sh.addView(pill("● "+staff.size()+" Anggota",0xFF7CFFB2,0xFF2ECC71));
        root.addView(sh);

        // pencarian + urutan
        EditText search=new EditText(this);
        search.setHint("🔎 Cari staff (nama, jenis, atau tugas)…");
        search.setText(searchQuery);
        search.setTextColor(Color.WHITE); search.setHintTextColor(0xFF9FD8F5);
        search.setSingleLine(true);
        search.setBackground(round(0xCC16266B,0xFF4DD8FF,22));
        search.setPadding(dp(16),dp(11),dp(16),dp(11));
        root.addView(search,lpm());
        LinearLayout sortRow=new LinearLayout(this);
        sortRow.setPadding(0,dp(10),0,dp(12));
        sortRow.addView(tv("Urut: ",13,0xFFBFE9FF,true));
        for(final String[] sm:new String[][]{{"recent","🕘 Terakhir dibuka"},{"manual","✋ Manual"}}){
            Button b=compact(new Button(this)); b.setText(sm[1]); b.setPadding(dp(12),dp(8),dp(12),dp(8)); b.setAllCaps(false);
            b.setTextColor(Color.WHITE); b.setTextSize(13);
            b.setBackground(round(sm[0].equals(sortMode)?0xFF12B5F5:0x55335599,0xFF4DD8FF,20));
            LinearLayout.LayoutParams bp=lpw(); bp.setMargins(dp(6),0,0,0);
            sortRow.addView(b,bp);
            b.setOnClickListener(v->{ sortMode=sm[0];
                prefs().edit().putString("sort_mode",sortMode).apply(); showHome(); });
        }
        TextView favNote=tv("⭐ = favorit, selalu di atas",12,0xFFBFE9FF,false);
        favNote.setPadding(dp(10),dp(8),0,0); favNote.setMaxLines(2);
        sortRow.addView(favNote,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
        root.addView(sortRow);

        // grid 2 kolom
        gridBox=new LinearLayout(this);
        gridBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(gridBox,lpm());
        renderGrid();
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){
                searchQuery=s.toString(); renderGrid();
            }
            public void afterTextChanged(Editable s){}
        });

        // add buttons dashed
        LinearLayout add=new LinearLayout(this); add.setOrientation(LinearLayout.HORIZONTAL);
        String[][] kinds={{"+ Muse","Muse","0xFF4DD8FF"},{"+ AGY","AGY","0xFFFFB84D"},{"+ GPT","GPT","0xFF2ECC71"}};
        for(int i=0;i<kinds.length;i++){
            final String type=kinds[i][1];
            Button b=new Button(this); b.setText(kinds[i][0]); b.setAllCaps(false);
            int col=(int)Long.parseLong(kinds[i][2].substring(2),16);
            b.setTextColor(col); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextSize(16);
            GradientDrawable g=new GradientDrawable(); g.setColor(0x221E90FF);
            g.setCornerRadius(dp(24)); g.setStroke(dp(2),col,dp(7),dp(6));
            b.setBackground(g);
            b.setOnClickListener(v->addStaff(type));
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(56),1f);
            if(i>0)bp.setMargins(dp(10),0,0,0);
            add.addView(b,bp);
        }
        root.addView(add);

        TextView note=tv("Ketuk kartu staff untuk membuka sesi loginnya sendiri — tiap staff tetap login terpisah, tidak perlu bolak-balik. Aplikasi ini tidak menyimpan password; login langsung di situs resmi.",
            12,0xFFBFE9FF,false);
        note.setPadding(dp(4),dp(16),dp(4),0); root.addView(note);

        FrameLayout scr=screen(scroll);
        setContentView(scr);
        root.setAlpha(0f); root.setTranslationY(dp(14));
        root.animate().alpha(1f).translationY(0).setDuration(260).start();
    }

    List<Staff> visibleStaff(){
        String q=searchQuery.trim().toLowerCase();
        List<Staff> out=new ArrayList<>();
        for(Staff s:staff){
            if(q.isEmpty() || s.name.toLowerCase().contains(q)
                || s.type.toLowerCase().contains(q) || s.task.toLowerCase().contains(q))
                out.add(s);
        }
        final List<Staff> orig=new ArrayList<>(staff);
        Collections.sort(out,new Comparator<Staff>(){
            public int compare(Staff a,Staff b){
                if(a.favorite!=b.favorite) return a.favorite?-1:1;
                if("recent".equals(sortMode) && a.lastOpened!=b.lastOpened)
                    return Long.compare(b.lastOpened,a.lastOpened);
                return Integer.compare(orig.indexOf(a),orig.indexOf(b));
            }
        });
        return out;
    }
    void renderGrid(){
        if(gridBox==null)return;
        gridBox.removeAllViews();
        List<Staff> vis=visibleStaff();
        if(vis.isEmpty()){
            TextView e=tv(staff.isEmpty()
                ? "Belum ada staff. Tambah pakai tombol di bawah ya, Bos."
                : "Tidak ada staff yang cocok dengan \""+searchQuery+"\". Coba kata kunci lain ya, Bos.",
                15,Color.WHITE,false);
            e.setGravity(Gravity.CENTER); e.setPadding(0,dp(16),0,dp(16));
            gridBox.addView(e); return;
        }
        for(int i=0;i<vis.size();i+=2){
            LinearLayout row=new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(staffCard(vis.get(i)),
                new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
            View sp=new View(this); row.addView(sp,lp(dp(12),1));
            if(i+1<vis.size())
                row.addView(staffCard(vis.get(i+1)),
                    new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
            else
                row.addView(new View(this),
                    new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
            LinearLayout.LayoutParams rp=lpm(); rp.setMargins(0,0,0,dp(12)); row.setLayoutParams(rp);
            gridBox.addView(row);
        }
    }
    String lastOpenedText(Staff s){
        if(s.lastOpened<=0) return "Belum pernah dibuka";
        Calendar now=Calendar.getInstance(), then=Calendar.getInstance();
        then.setTimeInMillis(s.lastOpened);
        String jam=new SimpleDateFormat("HH:mm",new Locale("id","ID")).format(then.getTime());
        if(now.get(Calendar.YEAR)==then.get(Calendar.YEAR)
            && now.get(Calendar.DAY_OF_YEAR)==then.get(Calendar.DAY_OF_YEAR))
            return "Terakhir dibuka: hari ini "+jam;
        now.add(Calendar.DAY_OF_YEAR,-1);
        if(now.get(Calendar.YEAR)==then.get(Calendar.YEAR)
            && now.get(Calendar.DAY_OF_YEAR)==then.get(Calendar.DAY_OF_YEAR))
            return "Terakhir dibuka: kemarin "+jam;
        return "Terakhir dibuka: "+new SimpleDateFormat("d MMM yyyy HH:mm",
            new Locale("id","ID")).format(then.getTime());
    }

    View staffCard(final Staff s){
        FrameLayout card=new FrameLayout(this);
        int dark=darken(s.color);
        card.setBackground(grad(dark,0xE6051233,0xFF3FA9D9,24));
        LinearLayout inner=new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(16),dp(16),dp(16),dp(16));
        AvatarView av=new AvatarView(s);
        inner.addView(av,lp(dp(72),dp(72)));
        TextView name=tv(s.name,19,Color.WHITE,true);
        name.setPadding(0,dp(12),0,dp(4)); name.setMaxLines(2);
        inner.addView(name);
        TextView sub=tv(s.subtitle(),13,0xFFD6F0FF,false);
        sub.setMaxLines(2); inner.addView(sub);
        TextView status=tv("● Sesi siap",12,0xFF7CFFB2,true);
        status.setPadding(0,dp(8),0,0); inner.addView(status);
        TextView last=tv(lastOpenedText(s),11,0xFFBFE9FF,false);
        last.setMaxLines(2); inner.addView(last);
        card.addView(inner);
        Button gear=new Button(this); gear.setText("⚙"); gear.setTextSize(17);
        gear.setTextColor(0xFFBFE9FF); gear.setBackground(round(0x331E90FF,0xFF4DD8FF,22));
        gear.setPadding(0,0,0,0);
        FrameLayout.LayoutParams gl=new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.TOP|Gravity.END);
        gl.setMargins(0,dp(12),dp(12),0); card.addView(gear,gl);
        gear.setOnClickListener(v->showSettings(s));
        Button fav=new Button(this); fav.setText(s.favorite?"⭐":"☆"); fav.setTextSize(17);
        fav.setTextColor(s.favorite?0xFFFFD54F:0xFFBFE9FF);
        fav.setBackground(round(0x331E90FF,0xFF4DD8FF,22));
        fav.setPadding(0,0,0,0);
        FrameLayout.LayoutParams fl=new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.TOP|Gravity.END);
        fl.setMargins(0,dp(64),dp(12),0); card.addView(fav,fl);
        fav.setOnClickListener(v->{ s.favorite=!s.favorite; Store.save(this,staff); renderGrid();
            toast(s.favorite?("⭐ "+s.name+" jadi favorit, selalu tampil di atas.")
                            :(s.name+" tidak lagi favorit.")); });
        card.setOnClickListener(v->{
            card.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90)
                .withEndAction(()->{ card.setScaleX(1f); card.setScaleY(1f); openStaff(s); }).start();
        });
        card.setMinimumHeight(dp(215));
        return card;
    }
    int darken(int col){
        return Color.rgb(Color.red(col)/3,Color.green(col)/3,Math.min(255,Color.blue(col)/2+30));
    }
    void toast(String t){ Toast.makeText(this,t,Toast.LENGTH_LONG).show(); }

    void openStaff(Staff s){
        String url=s.url==null?"":s.url.trim();
        if(url.isEmpty()){
            new AlertDialog.Builder(this).setTitle("URL staff kosong")
                .setMessage("Alamat situs "+s.name+" belum diisi, Bos. Isi dulu lewat ⚙ di kartunya ya.")
                .setNegativeButton("Nanti",null)
                .setPositiveButton("Buka ⚙",(d,w)->showSettings(s)).show();
            return;
        }
        if(!url.startsWith("http://") && !url.startsWith("https://")) url="https://"+url;
        try{ new java.net.URL(url); }
        catch(Exception e){
            new AlertDialog.Builder(this).setTitle("URL tidak valid")
                .setMessage("Alamat \""+s.url+"\" sepertinya salah ketik, Bos. Perbaiki lewat ⚙ di kartunya ya.")
                .setNegativeButton("Nanti",null)
                .setPositiveButton("Buka ⚙",(d,w)->showSettings(s)).show();
            return;
        }
        s.url=url; s.lastOpened=System.currentTimeMillis();
        Store.save(this,staff);
        try{
            Class<?> cls=Class.forName("com.mila.ortyxtim.Staff"+s.slot+"Activity");
            Intent i=new Intent(this,cls);
            i.putExtra("name",s.name); i.putExtra("url",s.url);
            startActivity(i);
        }catch(Exception e){ toast("Sesi staff ini tidak bisa dibuka, Bos. Coba lagi ya."); }
    }
    void addStaff(String type){
        int slot=Store.freeSlot(staff);
        if(slot<0){
            new AlertDialog.Builder(this).setTitle("Slot sesi penuh")
                .setMessage("Maksimal 12 staff bersesi terpisah. Hapus salah satu staff dulu lewat ⚙ untuk menambah yang baru.")
                .setPositiveButton("Oke",null).show();
            return;
        }
        long id=System.currentTimeMillis();
        Staff s=new Staff(id,"Staff "+(staff.size()+1),type,
            "AGY".equals(type)?"Coding":"Staff "+(staff.size()+1),
            Store.defaultUrl(type),COLORS[(slot-1)%COLORS.length],slot,"");
        staff.add(s); Store.save(this,staff); showHome();
        toast(type+" baru ditambah. Atur nama & tugasnya di ⚙ ya, Bos.");
        showSettings(s);
    }

    // ---------- settings ----------
    EditText field(String label,String val,LinearLayout parent){
        TextView l=tv(label,13,0xFF333333,true); l.setPadding(0,dp(10),0,dp(2));
        parent.addView(l);
        EditText e=new EditText(this); e.setText(val); e.setSingleLine(true);
        parent.addView(e,lpm()); return e;
    }
    void showSettings(final Staff s){
        ScrollView sv=new ScrollView(this);
        LinearLayout form=new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),dp(8));
        sv.addView(form);
        LinearLayout avRow=new LinearLayout(this); avRow.setGravity(Gravity.CENTER_VERTICAL);
        avRow.addView(new AvatarView(s),lp(dp(64),dp(64)));
        Button photo=new Button(this); compact(photo); photo.setText("🖼 Ganti logo/foto"); photo.setAllCaps(false);
        LinearLayout.LayoutParams pp=lpw(); pp.setMargins(dp(14),0,0,0); avRow.addView(photo,pp);
        form.addView(avRow);
        final EditText name=field("Nama staff",s.name,form);
        TextView tl=tv("Jenis",13,0xFF333333,true); tl.setPadding(0,dp(10),0,dp(2)); form.addView(tl);
        final Spinner type=new Spinner(this);
        type.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,Store.TYPES));
        for(int i=0;i<Store.TYPES.length;i++) if(Store.TYPES[i].equals(s.type)) type.setSelection(i);
        form.addView(type,lpm());
        final EditText task=field("Tugas / peran",s.task,form);
        final EditText url=field("URL situs (sesi login staff ini)",s.url,form);
        url.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        TextView cl=tv("Warna avatar",13,0xFF333333,true); cl.setPadding(0,dp(12),0,dp(6)); form.addView(cl);
        LinearLayout colors=new LinearLayout(this); colors.setOrientation(LinearLayout.HORIZONTAL);
        final int[] chosen={s.color};
        for(final int col:COLORS){
            Button b=new Button(this); b.setText(col==s.color?"✓":"");
            b.setTextColor(Color.WHITE);
            GradientDrawable g=new GradientDrawable(); g.setShape(GradientDrawable.OVAL);
            g.setColor(col); g.setStroke(dp(2),0xFF999999); b.setBackground(g);
            LinearLayout.LayoutParams bp=lp(dp(38),dp(38)); bp.setMargins(0,0,dp(8),0);
            colors.addView(b,bp);
            b.setOnClickListener(v->{ chosen[0]=col;
                for(int i=0;i<colors.getChildCount();i++)((Button)colors.getChildAt(i)).setText("");
                b.setText("✓"); });
        }
        form.addView(colors);
        TextView note=tv("🔒 Aplikasi ini tidak menyimpan password. Login dilakukan langsung di situs resmi pada sesi staff ini (slot "+s.slot+").",
            12,0xFF555555,false);
        note.setPadding(0,dp(14),0,0); form.addView(note);
        Button del=new Button(this); del.setText("🗑 Hapus staff ini"); del.setAllCaps(false);
        del.setTextColor(0xFFC62828);
        LinearLayout.LayoutParams dl=lpm(); dl.setMargins(0,dp(14),0,0); form.addView(del,dl);

        final AlertDialog dlg=new AlertDialog.Builder(this)
            .setTitle("⚙ Pengaturan "+s.name).setView(sv)
            .setNegativeButton("Batal",null)
            .setPositiveButton("Simpan",null).create();
        dlg.setOnShowListener(d->{
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String n=name.getText().toString().trim();
                if(n.isEmpty()){ toast("Nama staff jangan kosong ya, Bos."); return; }
                String newType=Store.TYPES[type.getSelectedItemPosition()];
                String u=url.getText().toString().trim();
                if(!newType.equals(s.type) && (u.isEmpty()||u.equals(Store.defaultUrl(s.type))))
                    u=Store.defaultUrl(newType);
                s.name=n; s.type=newType; s.task=task.getText().toString().trim();
                s.url=u; s.color=chosen[0];
                Store.save(this,staff); dlg.dismiss(); showHome();
                toast("Pengaturan "+n+" tersimpan ⭐");
            });
        });
        photo.setOnClickListener(v->{
            // simpan dulu isian agar tidak hilang
            s.name=name.getText().toString().trim().isEmpty()?s.name:name.getText().toString().trim();
            s.task=task.getText().toString().trim();
            s.url=url.getText().toString().trim(); s.color=chosen[0];
            Store.save(this,staff);
            pendingPhotoId=s.id; dlg.dismiss();
            Intent i=new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            try{ startActivityForResult(Intent.createChooser(i,"Pilih logo/foto staff"),REQ_PHOTO); }
            catch(Exception e){ toast("Galeri tidak bisa dibuka di HP ini."); }
        });
        del.setOnClickListener(v->{
            new AlertDialog.Builder(this).setTitle("Hapus "+s.name+"?")
                .setMessage("Kartu staff ini dihapus dan slot sesinya (slot "+s.slot+") bebas untuk staff baru. Sesi login di slot itu akan dipakai staff berikutnya, jadi keluar sesi dulu dari dalam kartunya bila perlu.")
                .setNegativeButton("Batal",null)
                .setPositiveButton("Hapus",(dd,w)->{
                    staff.remove(s); Store.save(this,staff);
                    dlg.dismiss(); showHome(); toast(s.name+" sudah dihapus.");
                }).show();
        });
        dlg.show();
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==REQ_EXPORT && res==RESULT_OK && data!=null && data.getData()!=null){
            try{
                java.io.OutputStream os=getContentResolver().openOutputStream(data.getData());
                os.write(Store.exportJson(staff).getBytes("UTF-8")); os.close();
                toast("Cadangan "+staff.size()+" staff tersimpan ⭐ (sesi login tidak ikut tercadangkan)");
            }catch(Exception e){ toast("Cadangan gagal disimpan, Bos. Coba lokasi lain ya."); }
            return;
        }
        if(req==REQ_IMPORT && res==RESULT_OK && data!=null && data.getData()!=null){
            try{
                InputStream in=getContentResolver().openInputStream(data.getData());
                java.io.ByteArrayOutputStream bos=new java.io.ByteArrayOutputStream();
                byte[] buf=new byte[8192]; int n;
                while((n=in.read(buf))>0) bos.write(buf,0,n);
                in.close();
                final List<Staff> imported=Store.importJson(new String(bos.toByteArray(),"UTF-8"));
                new AlertDialog.Builder(this).setTitle("Impor "+imported.size()+" staff?")
                    .setMessage("Daftar staff sekarang ("+staff.size()+" staff) akan diganti dengan isi file cadangan. Sesi login tidak ikut dari file; staff dengan slot yang sama tetap memakai sesi yang sudah login di HP ini.")
                    .setNegativeButton("Batal",null)
                    .setPositiveButton("Impor",(d,w)->{
                        staff=imported; Store.save(this,staff); showHome();
                        toast("Impor berhasil ⭐ "+imported.size()+" staff siap dipakai.");
                    }).show();
            }catch(Exception e){
                toast("Impor gagal: "+(e.getMessage()==null?"file tidak bisa dibaca":e.getMessage()));
            }
            return;
        }
        if(req==REQ_PHOTO && res==RESULT_OK && data!=null && data.getData()!=null && pendingPhotoId>0){
            Staff target=null;
            for(Staff s:staff) if(s.id==pendingPhotoId) target=s;
            if(target!=null){
                try{
                    InputStream in=getContentResolver().openInputStream(data.getData());
                    File out=new File(getFilesDir(),"avatar_"+target.id+".img");
                    FileOutputStream fos=new FileOutputStream(out);
                    byte[] buf=new byte[8192]; int n;
                    while((n=in.read(buf))>0) fos.write(buf,0,n);
                    fos.close(); in.close();
                    target.photo=out.getAbsolutePath();
                    Store.save(this,staff); showHome();
                    toast("Logo "+target.name+" sudah diganti 🖼");
                    showSettings(target);
                }catch(Exception e){ toast("Foto gagal disimpan, coba foto lain ya."); }
            }
            pendingPhotoId=-1;
        }
    }

    // ---------- group chat ----------
    void showChat(){
        inChat=true;
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head=new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(10),dp(12),dp(14),dp(10));
        head.setBackgroundColor(0xCC0B2A6B);
        Button back=new Button(this); back.setText("‹"); back.setTextSize(20);
        back.setTextColor(Color.WHITE); back.setBackground(round(0x331E90FF,0xFF4DD8FF,20));
        back.setOnClickListener(v->showHome());
        head.addView(back,lp(dp(46),dp(46)));
        LinearLayout ht=new LinearLayout(this); ht.setOrientation(LinearLayout.VERTICAL);
        ht.setPadding(dp(12),0,0,0);
        ht.addView(tv("👥 Grup Chat Tim",19,Color.WHITE,true));
        StringBuilder names=new StringBuilder();
        for(Staff s:staff){ if(names.length()>0)names.append(", "); names.append(s.name); }
        TextView members=tv(names.length()==0?"Belum ada staff":names.toString(),12,0xFFBFE9FF,false);
        members.setMaxLines(1); members.setEllipsize(android.text.TextUtils.TruncateAt.END); ht.addView(members);
        head.addView(ht,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
        root.addView(head);

        LinearLayout modes=new LinearLayout(this);
        modes.setPadding(dp(14),dp(10),dp(14),dp(2));
        for(final String m:new String[]{"Diskusi","Bagi tugas"}){
            Button b=compact(new Button(this)); b.setPadding(dp(14),dp(9),dp(14),dp(9)); b.setText(m.equals("Diskusi")?"💬 Diskusi":"🛠️ Bagi tugas");
            b.setAllCaps(false); b.setTextColor(Color.WHITE);
            b.setBackground(round(m.equals(chatMode)?0xFF12B5F5:0x55335599,0xFF4DD8FF,20));
            LinearLayout.LayoutParams bp=lpw(); bp.setMargins(0,0,dp(8),0);
            modes.addView(b,bp);
            b.setOnClickListener(v->{ chatMode=m; showChat(); });
        }
        root.addView(modes);

        chatScroll=new ScrollView(this);
        chatBox=new LinearLayout(this);
        chatBox.setOrientation(LinearLayout.VERTICAL);
        chatBox.setPadding(dp(14),dp(10),dp(14),dp(14));
        chatScroll.addView(chatBox);
        root.addView(chatScroll,new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,0,1f));
        if(messages.isEmpty())
            addBubble("MUSE MULTY","Halo, Bos! 👋 Semua staff sudah kumpul di sini. Ketik pesan atau sebut @nama staff, nanti kami balas bergantian.",false,false);
        else for(String[] m:messages) addBubble(m[0],m[1],"Bos".equals(m[0]),m[0].startsWith("⭐"));

        LinearLayout input=new LinearLayout(this);
        input.setOrientation(LinearLayout.HORIZONTAL); input.setGravity(Gravity.CENTER_VERTICAL);
        input.setPadding(dp(12),dp(8),dp(12),dp(12));
        input.setBackgroundColor(0xCC0B2A6B);
        final EditText et=new EditText(this);
        et.setHint(chatMode.equals("Diskusi")?"Tulis pesan buat tim… (@nama untuk mention)":"Tulis tugas buat dibagi ke tim…");
        et.setTextColor(Color.WHITE); et.setHintTextColor(0xFF9FD8F5);
        et.setBackground(round(0xFF16266B,0xFF4DD8FF,22));
        et.setPadding(dp(16),dp(10),dp(16),dp(10));
        input.addView(et,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
        Button send=new Button(this); compact(send); send.setText("Kirim"); send.setAllCaps(false);
        send.setTextColor(Color.WHITE); send.setTypeface(Typeface.DEFAULT_BOLD);
        send.setBackground(round(0xFF12B5F5,0,22));
        LinearLayout.LayoutParams sp=lpw(); sp.setMargins(dp(8),0,0,0); input.addView(send,sp);
        root.addView(input);
        send.setOnClickListener(v->{
            String t=et.getText().toString().trim();
            if(t.isEmpty())return;
            et.setText(""); sendToTeam(t);
        });

        FrameLayout f=new FrameLayout(this);
        f.addView(new BgView(),new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        f.addView(root,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(f);
        scrollChat();
    }
    void scrollChat(){ if(chatScroll!=null) chatScroll.post(()->chatScroll.fullScroll(View.FOCUS_DOWN)); }
    Staff findStaff(String name){
        for(Staff s:staff) if(s.name.equals(name)) return s; return null;
    }
    void addBubble(String sender,String text,boolean mine,boolean summary){
        if(chatBox==null)return;
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(mine?Gravity.END:Gravity.START);
        Staff s=findStaff(sender);
        if(!mine && s!=null){
            AvatarView av=new AvatarView(s);
            LinearLayout.LayoutParams ap=lp(dp(38),dp(38)); ap.setMargins(0,0,dp(8),0);
            row.addView(av,ap);
        }
        LinearLayout bub=new LinearLayout(this);
        bub.setOrientation(LinearLayout.VERTICAL);
        bub.setPadding(dp(14),dp(9),dp(14),dp(9));
        bub.setBackground(summary?grad(0xE60B3D91,0xE62A1470,0xFFFFD54F,18)
            :round(mine?0xFF0E7CC4:0xE616266B,mine?0:0xFF3FA9D9,18));
        if(!mine) bub.addView(tv(sender,12,0xFF7CE7FF,true));
        bub.addView(tv(text,15,Color.WHITE,false));
        row.addView(bub,new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams rp=lpm(); rp.setMargins(0,0,0,dp(10)); row.setLayoutParams(rp);
        chatBox.addView(row); scrollChat();
    }
    void postMsg(String sender,String text){
        messages.add(new String[]{sender,text}); saveChat();
        addBubble(sender,text,"Bos".equals(sender),sender.startsWith("⭐"));
    }
    void sendToTeam(final String text){
        postMsg("Bos",text);
        if(staff.isEmpty()){
            handler.postDelayed(()->postMsg("MUSE MULTY","Timnya masih kosong, Bos. Tambah staff dulu di halaman utama ya."),600);
            return;
        }
        List<Staff> order=new ArrayList<>();
        String low=text.toLowerCase();
        for(Staff s:staff){
            String first=s.name.split("\\s+")[0].toLowerCase();
            if(low.contains("@"+first)||low.contains("@"+s.name.toLowerCase())) order.add(s);
        }
        for(Staff s:staff) if(!order.contains(s)) order.add(s);
        boolean task=chatMode.equals("Bagi tugas");
        int count=task?order.size():Math.min(order.size(),low.contains("@")?2:3);
        long delay=700;
        if(task){
            final Staff lead=order.get(0);
            handler.postDelayed(()->typingThen(lead,
                "Siap, Bos! Tugas \""+shorten(text)+"\" aku bagi ke tim ya. Semua kerja sesuai tugasnya masing-masing. 🧭"),delay);
            delay+=1600;
        }
        for(int i=0;i<count;i++){
            final Staff s=order.get(i);
            final String reply=task?taskReply(s,text,i):discussReply(s,text,i);
            final long d=delay; delay+=1700;
            handler.postDelayed(()->typingThen(s,reply),d);
        }
        if(task){
            final long d=delay;
            handler.postDelayed(()->postMsg("⭐ Hasil kerja tim",
                "Tugas \""+shorten(text)+"\" sudah dibagi ke "+count+" staff dan semua sudah menyumbang bagiannya. Langkah berikutnya: Bos cek hasilnya, lalu bilang bagian mana yang mau dilanjutkan atau diubah. 💪"),d);
        }
    }
    void typingThen(final Staff s,final String reply){
        if(!inChat){ postMsg(s.name,reply); return; }
        final int idx=chatBox.getChildCount();
        addBubble(s.name,"lagi ngetik…",false,false);
        handler.postDelayed(()->{
            if(chatBox!=null && idx<chatBox.getChildCount()) chatBox.removeViewAt(idx);
            postMsg(s.name,reply);
        },900);
    }
    String shorten(String t){ return t.length()>60?t.substring(0,57)+"…":t; }
    String discussReply(Staff s,String text,int i){
        String low=text.toLowerCase();
        String topic=shorten(text);
        if(low.contains("video")||low.contains("tiktok")||low.contains("konten"))
            return pick(i,new String[]{
                "Buat \""+topic+"\", hook 3 detik pertama harus nendang, Bos. Aku ("+s.name+") siap bantu di bagian "+s.task+". 🎬",
                "Setuju! Tambahkan teks besar dan cover yang jelas biar orang berhenti scroll. Bagian "+s.task+" biar aku yang pegang.",
                "Jangan lupa caption + komentar pertama buat mancing diskusi. Aku rapikan dari sisi "+s.task+" ya."});
        if(low.contains("caption")||low.contains("tulis")||low.contains("naskah"))
            return "Siap, Bos. Buat \""+topic+"\" aku usulkan kalimat pembuka yang singkat, ajakan komen, lalu hashtag secukupnya. Nanti "+s.name+" bantu poles dari sisi "+s.task+". ✍️";
        if(low.contains("halo")||low.contains("hai")||low.contains("pagi")||low.contains("malam"))
            return pick(i,new String[]{
                "Halo, Bos! 👋 "+s.name+" hadir, siap kerja di bagian "+s.task+".",
                "Hai, Bos! Tim lengkap nih. Mau mulai dari mana?",
                "Halo juga, Bos! Aku standby ya."});
        if(low.contains("login")||low.contains("akun")||low.contains("sesi"))
            return "Soal akun, tiap staff di aplikasi ini punya sesi login terpisah, Bos — ketuk kartu kami di halaman utama, login sekali, seterusnya tetap masuk. 🔐";
        return pick(i,new String[]{
            "Menarik, Bos. Soal \""+topic+"\", dari sisi "+s.task+" aku ("+s.name+") bisa mulai kerjakan sekarang.",
            "Aku setuju sama arahnya. Biar rapi, kita pecah jadi langkah kecil dulu ya, Bos.",
            "Siap! Aku catat poinnya. Kalau Bos mau, mode Bagi tugas bisa membagi ini ke semua staff."});
    }
    String taskReply(Staff s,String text,int i){
        return pick(i,new String[]{
            "Bagianku ("+s.task+"): aku siapkan kerangka dan langkah awalnya, Bos. ✅",
            "Aku pegang sisi "+s.task+": bahan dan contohnya aku kumpulkan dulu. 🔎",
            "Dari "+s.name+": drafnya aku buat, nanti tinggal Bos pilih yang paling cocok. ✍️",
            "Aku cek ulang hasil tim dari sisi "+s.task+" biar tidak ada yang kelewat. ✂️"});
    }
    String pick(int i,String[] a){ return a[Math.abs(i)%a.length]; }

    // ---------- pengaturan aplikasi, PIN, cadangan ----------
    SharedPreferences prefs(){ return getSharedPreferences("muse_multy",MODE_PRIVATE); }
    boolean pinIsSet(){ return prefs().contains("pin_hash"); }
    boolean pinMatches(String pin){
        String salt=prefs().getString("pin_salt","");
        String hash=prefs().getString("pin_hash","");
        return hash.equals(Store.sha256Hex(salt+":"+pin));
    }
    void savePin(String pin){
        String salt=Store.newSalt();
        prefs().edit().putString("pin_salt",salt)
            .putString("pin_hash",Store.sha256Hex(salt+":"+pin)).apply();
    }
    EditText pinField(String hint){
        EditText e=new EditText(this); e.setHint(hint); e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        return e;
    }
    void showPinLock(){
        unlocked=false;
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setGravity(Gravity.CENTER);
        root.setPadding(dp(32),dp(32),dp(32),dp(32));
        root.addView(tv("★",54,0xFF29D8FF,true));
        TextView title=tv("MUSE MULTY",30,Color.WHITE,true); root.addView(title);
        TextView sub=tv("Masukkan PIN untuk membuka aplikasi, Bos 🔐",15,0xFFBFE9FF,false);
        sub.setPadding(0,dp(8),0,dp(20)); root.addView(sub);
        final EditText pin=pinField("PIN 4–6 digit");
        pin.setTextColor(Color.WHITE); pin.setHintTextColor(0xFF9FD8F5);
        pin.setBackground(round(0xCC16266B,0xFF4DD8FF,22));
        pin.setPadding(dp(16),dp(12),dp(16),dp(12));
        root.addView(pin,lpm());
        Button open=new Button(this); open.setText("Buka 🔓"); open.setAllCaps(false);
        open.setTextColor(Color.WHITE); open.setTypeface(Typeface.DEFAULT_BOLD); open.setTextSize(17);
        open.setBackground(round(0xFF12B5F5,0,24));
        LinearLayout.LayoutParams ol=lpm(); ol.setMargins(0,dp(16),0,0);
        root.addView(open,ol);
        open.setOnClickListener(v->{
            if(pinMatches(pin.getText().toString().trim())){
                unlocked=true; showHome();
            } else {
                toast("PIN-nya salah, Bos. Coba lagi ya 🔑");
                pin.setText("");
            }
        });
        FrameLayout f=new FrameLayout(this);
        f.addView(new BgView(),new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        f.addView(root,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(f);
    }
    void showAppSettings(){
        LinearLayout form=new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(10),dp(20),dp(10));
        form.addView(tv("★ MUSE MULTY v2.1",18,0xFF0B2A6B,true));
        TextView note=tv("Penampung banyak akun AI dengan sesi login terpisah per staff. Akun dan sesi tersimpan lokal di HP ini; aplikasi tidak menyimpan password.",
            13,0xFF555555,false);
        note.setPadding(0,dp(6),0,dp(14)); form.addView(note);
        final AlertDialog[] holder=new AlertDialog[1];
        String[][] items={
            {"pin", pinIsSet()?"🔐 Kunci PIN: aktif (ganti / matikan)":"🔐 Aktifkan kunci PIN"},
            {"export","💾 Ekspor cadangan staff (JSON)"},
            {"import","📥 Impor cadangan staff (JSON)"},
            {"about","ℹ️ Tentang aplikasi"}};
        for(final String[] it:items){
            Button b=new Button(this); b.setText(it[1]); b.setAllCaps(false);
            b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams bp=lpm(); bp.setMargins(0,0,0,dp(8));
            form.addView(b,bp);
            b.setOnClickListener(v->{
                if(holder[0]!=null)holder[0].dismiss();
                if(it[0].equals("pin")) showPinSettings();
                else if(it[0].equals("export")) showExport();
                else if(it[0].equals("import")) startImport();
                else showAbout();
            });
        }
        TextView warn=tv("Cadangan hanya berisi konfigurasi staff (nama, jenis, tugas, URL, warna, slot). Sesi login dan password tidak ikut tercadangkan.",
            12,0xFF555555,false);
        warn.setPadding(0,dp(6),0,0); form.addView(warn);
        holder[0]=new AlertDialog.Builder(this).setTitle("⚙ Pengaturan")
            .setView(form).setNegativeButton("Tutup",null).create();
        holder[0].show();
    }
    void showAbout(){
        new AlertDialog.Builder(this).setTitle("★ MUSE MULTY")
            .setMessage("Versi 2.1\n\nBersama, kita lebih kuat.\n\nSatu aplikasi untuk menampung banyak akun AI sebagai Staff Tim, masing-masing dengan sesi login terpisah yang tetap tersimpan di HP ini.\n\nAplikasi ini tidak menyimpan password; login dilakukan langsung di situs resmi. Sesi login tidak ikut dalam file cadangan.")
            .setPositiveButton("Oke",null).show();
    }
    void showPinSettings(){
        if(!pinIsSet()){
            LinearLayout form=new LinearLayout(this);
            form.setOrientation(LinearLayout.VERTICAL);
            form.setPadding(dp(20),dp(8),dp(20),dp(8));
            form.addView(tv("Buat PIN 4–6 digit untuk membuka MUSE MULTY.",14,0xFF333333,false));
            final EditText p1=pinField("PIN baru"); form.addView(p1,lpm());
            final EditText p2=pinField("Ulangi PIN"); form.addView(p2,lpm());
            final AlertDialog dlg=new AlertDialog.Builder(this).setTitle("🔐 Aktifkan kunci PIN")
                .setView(form).setNegativeButton("Batal",null)
                .setPositiveButton("Aktifkan",null).create();
            dlg.setOnShowListener(d->dlg.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v->{
                    String a=p1.getText().toString().trim(), b=p2.getText().toString().trim();
                    if(a.length()<4||a.length()>6){ toast("PIN harus 4–6 digit ya, Bos."); return; }
                    if(!a.equals(b)){ toast("PIN ulangan tidak sama, Bos."); return; }
                    savePin(a); dlg.dismiss();
                    toast("Kunci PIN aktif 🔐 Aplikasi akan meminta PIN saat dibuka.");
                }));
            dlg.show();
        } else {
            new AlertDialog.Builder(this).setTitle("🔐 Kunci PIN aktif")
                .setMessage("Mau ganti PIN atau matikan kunci PIN?")
                .setNegativeButton("Batal",null)
                .setNeutralButton("Matikan",(d,w)->verifyPinThen("Matikan kunci PIN",()->{
                    prefs().edit().remove("pin_hash").remove("pin_salt").apply();
                    toast("Kunci PIN dimatikan.");
                }))
                .setPositiveButton("Ganti PIN",(d,w)->verifyPinThen("Ganti PIN",()->{
                    prefs().edit().remove("pin_hash").remove("pin_salt").apply();
                    showPinSettings();
                })).show();
        }
    }
    interface PinOk{ void run(); }
    void verifyPinThen(String title,final PinOk ok){
        LinearLayout form=new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),dp(8));
        final EditText p=pinField("PIN saat ini"); form.addView(p,lpm());
        final AlertDialog dlg=new AlertDialog.Builder(this).setTitle(title)
            .setView(form).setNegativeButton("Batal",null)
            .setPositiveButton("Lanjut",null).create();
        dlg.setOnShowListener(d->dlg.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v->{
                if(pinMatches(p.getText().toString().trim())){ dlg.dismiss(); ok.run(); }
                else toast("PIN-nya salah, Bos 🔑");
            }));
        dlg.show();
    }
    void showExport(){
        new AlertDialog.Builder(this).setTitle("💾 Ekspor cadangan staff")
            .setMessage("File JSON berisi konfigurasi "+staff.size()+" staff (nama, jenis, tugas, URL, warna, slot). Sesi login dan password TIDAK ikut tercadangkan.")
            .setNegativeButton("Batal",null)
            .setNeutralButton("Bagikan teks",(d,w)->{
                try{
                    Intent i=new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_SUBJECT,"Cadangan staff MUSE MULTY");
                    i.putExtra(Intent.EXTRA_TEXT,Store.exportJson(staff));
                    startActivity(Intent.createChooser(i,"Bagikan cadangan staff"));
                }catch(Exception e){ toast("Cadangan gagal dibuat, Bos."); }
            })
            .setPositiveButton("Simpan ke file",(d,w)->{
                Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE,"muse-multy-staff.json");
                try{ startActivityForResult(i,REQ_EXPORT); }
                catch(Exception e){ toast("Penyimpanan file tidak bisa dibuka di HP ini."); }
            }).show();
    }
    void startImport(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","*/*"});
        try{ startActivityForResult(i,REQ_IMPORT); }
        catch(Exception e){ toast("Pemilih file tidak bisa dibuka di HP ini."); }
    }

    void loadChat(){
        try{
            File f=new File(getFilesDir(),"chat.json");
            if(!f.exists())return;
            JSONArray a=new JSONArray(Store.read(f));
            for(int i=0;i<a.length();i++){
                JSONObject o=a.getJSONObject(i);
                messages.add(new String[]{o.optString("s",""),o.optString("t","")});
            }
        }catch(Exception ignored){}
    }
    void saveChat(){
        try{
            JSONArray a=new JSONArray();
            int from=Math.max(0,messages.size()-200);
            for(int i=from;i<messages.size();i++){
                JSONObject o=new JSONObject();
                o.put("s",messages.get(i)[0]); o.put("t",messages.get(i)[1]); a.put(o);
            }
            Store.write(new File(getFilesDir(),"chat.json"),a.toString());
        }catch(Exception ignored){}
    }
}
