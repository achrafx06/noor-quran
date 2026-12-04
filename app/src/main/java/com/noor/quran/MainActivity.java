package com.noor.quran;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import org.json.*;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity {

    int green=Color.rgb(7,59,50);
    int gold=Color.rgb(214,181,104);
    int cream=Color.rgb(248,244,233);
    int dark=Color.rgb(16,42,37);

    ArrayList<Surah> surahs=new ArrayList<>();
    ArrayList<PageStart> pages=new ArrayList<>();
    android.content.SharedPreferences prefs;

    static class Surah {
        String name;
        int number;
        ArrayList<Verse> verses=new ArrayList<>();
    }

    static class Verse {
        int number;
        String text;
    }

    static class PageStart {
        int page,surah,ayah;
        PageStart(int p,int s,int a) {
            page=p; surah=s; ayah=a;
        }
    }

    GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    TextView text(String value,int size,int color) {
        TextView t=new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.SERIF);
        return t;
    }

    Button button(String value) {
        Button b=new Button(this);
        b.setText(value);
        b.setTextSize(15);
        b.setTextColor(green);
        b.setAllCaps(false);
        b.setBackground(shape(Color.WHITE,18));
        return b;
    }

    LinearLayout vertical() {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(12,12,12,12);
        l.setBackgroundColor(cream);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    void animate(View v) {
        v.setAlpha(0f);
        v.setTranslationY(28f);
        v.animate().alpha(1f).translationY(0f)
            .setDuration(400)
            .setInterpolator(new DecelerateInterpolator())
            .start();
    }

    String readAsset(String name) throws Exception {
        InputStream in=getAssets().open(name);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[4096];
        int n;
        while((n=in.read(buffer))!=-1) out.write(buffer,0,n);
        in.close();
        return out.toString("UTF-8");
    }

    void loadQuran() throws Exception {
        XmlPullParser parser=Xml.newPullParser();
        parser.setInput(
            getAssets().open("quran/quran-uthmani.xml"),"UTF-8"
        );

        Surah current=null;
        int event;

        while((event=parser.next())!=XmlPullParser.END_DOCUMENT) {
            if(event==XmlPullParser.START_TAG) {
                String tag=parser.getName();

                if("sura".equals(tag)) {
                    current=new Surah();
                    current.number=Integer.parseInt(
                        parser.getAttributeValue(null,"index")
                    );
                    current.name=parser.getAttributeValue(null,"name");
                    surahs.add(current);
                } else if("aya".equals(tag) && current!=null) {
                    Verse v=new Verse();
                    v.number=Integer.parseInt(
                        parser.getAttributeValue(null,"index")
                    );
                    v.text=parser.getAttributeValue(null,"text");
                    current.verses.add(v);
                }
            }
        }
    }

    void loadPages() throws Exception {
        JSONArray arr=new JSONArray(
            readAsset("quran/page-map.json")
        );

        if(arr.length()!=604)
            throw new Exception("خريطة الصفحات غير مكتملة");

        for(int i=0;i<arr.length();i++) {
            JSONObject o=arr.getJSONObject(i);
            pages.add(new PageStart(
                o.getInt("page"),
                o.getInt("sura"),
                o.getInt("aya")
            ));
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(green);
        getWindow().setNavigationBarColor(green);

        prefs=getSharedPreferences("noor_reading",MODE_PRIVATE);

        try {
            loadQuran();
            loadPages();
            showHome();
        } catch(Exception e) {
            TextView error=text(
                "تعذر تحميل بيانات المصحف:\n"+e.getMessage(),
                16,Color.RED
            );
            setContentView(error);
        }
    }

    void showHome() {
        LinearLayout root=vertical();

        TextView header=text("۞ نُورُ القُرآن ۞",30,gold);
        header.setBackground(shape(green,26));
        header.setPadding(8,35,8,35);
        root.addView(header);

        TextView welcome=text(
            "السلام عليكم ورحمة الله",23,green
        );
        LinearLayout.LayoutParams wp=
            new LinearLayout.LayoutParams(-1,-2);
        wp.topMargin=30;
        root.addView(welcome,wp);

        root.addView(text(
            "رفيقك في تلاوة القرآن الكريم",17,green
        ));

        Button start=button("📖 ابدأ القراءة");
        LinearLayout.LayoutParams p=
            new LinearLayout.LayoutParams(-1,62);
        p.topMargin=35;
        root.addView(start,p);
        start.setOnClickListener(v->showSurahs());

        Button resume=button("↩ متابعة آخر موضع قراءة");
        LinearLayout.LayoutParams rp=
            new LinearLayout.LayoutParams(-1,58);
        rp.topMargin=12;
        root.addView(resume,rp);
        resume.setOnClickListener(v->
            goToPage(prefs.getInt("page",1))
        );

        TextView count=text(
            "114 سورة  •  6236 آية",16,green
        );
        LinearLayout.LayoutParams cp=
            new LinearLayout.LayoutParams(-1,-2);
        cp.topMargin=25;
        root.addView(count,cp);

        setContentView(root);
        animate(header);
    }

    void showSurahs() {
        LinearLayout root=vertical();

        Button back=button("‹ الرئيسية");
        root.addView(back);
        back.setOnClickListener(v->showHome());

        TextView title=text("فهرس السور",26,green);
        root.addView(title);

        ScrollView scroll=new ScrollView(this);
        LinearLayout list=vertical();

        for(Surah s:surahs) {
            Button b=button(
                s.number+" • "+s.name+" | "+
                s.verses.size()+" آيات"
            );

            LinearLayout.LayoutParams bp=
                new LinearLayout.LayoutParams(-1,60);
            bp.topMargin=6;
            list.addView(b,bp);

            b.setOnClickListener(v->{
                animate(b);
                goToPage(pageFor(s.number,1));
            });
        }

        scroll.addView(list);
        root.addView(scroll,new LinearLayout.LayoutParams(
            -1,0,1
        ));

        setContentView(root);
        animate(title);
    }

    int compare(int s1,int a1,int s2,int a2) {
        if(s1!=s2) return s1-s2;
        return a1-a2;
    }

    int pageFor(int surah,int ayah) {
        int result=1;

        for(PageStart p:pages) {
            if(compare(p.surah,p.ayah,surah,ayah)<=0)
                result=p.page;
            else
                break;
        }
        return result;
    }

    void goToPage(int page) {
        page=Math.max(1,Math.min(604,page));
        showReader(page);
    }


    void showReader(int page) {
        if(page<1 || page>604) return;

        PageStart start=pages.get(page-1);
        PageStart end=page<604 ? pages.get(page) : null;

        LinearLayout main=new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(8,8,8,8);
        main.setBackgroundColor(cream);
        main.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER);
        header.setPadding(8,10,8,10);
        header.setBackground(shape(green,18));

        TextView title=text("صفحة "+page,20,gold);
        header.addView(title,new LinearLayout.LayoutParams(-1,-2));
        main.addView(header);

        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout content=new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(8,15,8,25);
        content.setBackgroundColor(cream);

        int lastSurah=-1;
        int displayed=0;

        for(Surah surah:surahs) {
            StringBuilder paragraph=new StringBuilder();

            for(Verse verse:surah.verses) {
                boolean afterStart=
                    compare(surah.number,verse.number,
                        start.surah,start.ayah)>=0;

                boolean beforeEnd=end==null ||
                    compare(surah.number,verse.number,
                        end.surah,end.ayah)<0;

                if(afterStart && beforeEnd) {
                    if(lastSurah!=-1 && lastSurah!=surah.number) {
                        TextView heading=text(
                            "سورة "+surah.name,21,gold
                        );
                        heading.setPadding(4,15,4,10);
                        content.addView(heading);
                    }

                    paragraph.append(verse.text)
                        .append("  ۞")
                        .append(verse.number)
                        .append("۞  ");

                    lastSurah=surah.number;
                    displayed++;
                }
            }

            if(paragraph.length()>0) {
                TextView ayat=text(paragraph.toString(),24,green);
                ayat.setGravity(Gravity.RIGHT);
                ayat.setTextDirection(View.TEXT_DIRECTION_RTL);
                ayat.setLineSpacing(12,1.15f);
                ayat.setPadding(7,12,7,18);
                content.addView(ayat);
            }
        }

        if(displayed==0) {
            content.addView(text(
                "لم يتم العثور على آيات لهذه الصفحة",
                17,Color.RED
            ));
        }

        scroll.addView(content);
        main.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout toolbar=new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER);
        toolbar.setPadding(2,8,2,5);
        toolbar.setBackground(shape(green,18));

        Button save=readerButton("★\nحفظ علامة");
        Button saved=readerButton("↩\nالانتقال للعلامة");
        Button pagesButton=readerButton("▤\nالصفحات");
        Button juzButton=readerButton("۞\nالأجزاء");
        Button index=readerButton("☰\nالفهرس");

        Button[] buttons={save,saved,pagesButton,juzButton,index};
        for(Button b:buttons) {
            LinearLayout.LayoutParams bp=
                new LinearLayout.LayoutParams(0,65,1);
            bp.setMargins(2,0,2,0);
            toolbar.addView(b,bp);
        }

        main.addView(toolbar);

        setContentView(main);

        save.setOnClickListener(v->{
            prefs.edit().putInt("bookmark_page",page).apply();
            Toast.makeText(this,"تم حفظ العلامة",Toast.LENGTH_SHORT).show();
        });

        saved.setOnClickListener(v->{
            int mark=prefs.getInt("bookmark_page",-1);
            if(mark>=1 && mark<=604) goToPage(mark);
            else Toast.makeText(
                this,"لا توجد علامة محفوظة",
                Toast.LENGTH_SHORT
            ).show();
        });

        pagesButton.setOnClickListener(v->pageDialog(page));

        juzButton.setOnClickListener(v->
            new AlertDialog.Builder(this)
                .setTitle("الأجزاء")
                .setMessage("فهرس الأجزاء غير متوفر في بيانات التطبيق الحالية.")
                .setPositiveButton("حسنًا",null)
                .show()
        );

        index.setOnClickListener(v->showSurahs());

        final float[] down={0,0};

        View.OnTouchListener swipe=new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if(e.getAction()==MotionEvent.ACTION_DOWN) {
                    down[0]=e.getX();
                    down[1]=e.getY();
                    return true;
                }

                if(e.getAction()==MotionEvent.ACTION_UP) {
                    float dx=e.getX()-down[0];
                    float dy=e.getY()-down[1];

                    if(Math.abs(dx)>75 && Math.abs(dx)>Math.abs(dy)) {
                        if(dx<0 && page<604) {
                            goToPage(page+1);
                        } else if(dx>0 && page>1) {
                            goToPage(page-1);
                        }
                        return true;
                    }
                }
                return true;
            }
        };

        scroll.setOnTouchListener(swipe);
        content.setOnTouchListener(swipe);

        main.setTranslationX(35);
        main.setAlpha(0.8f);
        main.animate()
            .translationX(0)
            .alpha(1f)
            .setDuration(220)
            .start();
    }

    Button readerButton(String value) {
        Button b=new Button(this);
        b.setText(value);
        b.setTextSize(11);
        b.setTextColor(gold);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setPadding(1,2,1,2);
        b.setMinWidth(0);
        b.setBackground(shape(dark,13));
        return b;
    }

    void pageDialog(int current) {
        EditText input=new EditText(this);
        input.setInputType(2);
        input.setHint("رقم الصفحة");
        input.setText(String.valueOf(current));

        new AlertDialog.Builder(this)
            .setTitle("الانتقال إلى صفحة")
            .setView(input)
            .setNegativeButton("إلغاء",null)
            .setPositiveButton("انتقال",(d,w)->{
                try {
                    int n=Integer.parseInt(
                        input.getText().toString().trim()
                    );

                    if(n>=1 && n<=604)
                        goToPage(n);
                    else
                        Toast.makeText(
                            this,"اختر صفحة من 1 إلى 604",
                            Toast.LENGTH_SHORT
                        ).show();
                } catch(Exception e) {
                    Toast.makeText(
                        this,"أدخل رقم صفحة صحيحًا",
                        Toast.LENGTH_SHORT
                    ).show();
                }
            }).show();
    }

    @Override
    public void onBackPressed() {
        showHome();
    }
}
