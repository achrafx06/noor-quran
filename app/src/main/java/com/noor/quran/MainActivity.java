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
    Typeface uthmanicFont;
    ParallaxDrawable readingBackground;
    android.hardware.SensorManager sensorManager;
    android.hardware.SensorEventListener tiltListener;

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
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        getWindow().setStatusBarColor(green);
        getWindow().setNavigationBarColor(green);

        prefs=getSharedPreferences("noor_reading",MODE_PRIVATE);

        try {
            loadQuran();
            loadPages();
            int lastPage = prefs.getInt("page", 1);
            if (prefs.contains("page") && lastPage >= 1 && lastPage <= 604) {
                showReader(lastPage);
            } else {
                showHome();
            }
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
        prefs.edit().putInt("page",page).apply();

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
        try {
            if (readingBackground == null) {
                Bitmap bitmap = BitmapFactory.decodeStream(
                    getAssets().open("images/reading-bg.jpg")
                );
                readingBackground = new ParallaxDrawable(bitmap);
                readingBackground.setAlpha(65);
            }
            content.setBackground(readingBackground);
            setupTilt();
        } catch (Exception e) {
            content.setBackgroundColor(cream);
        }

        int lastSurah=-1;
        int displayed=0;

                loadPageLayout(page,content);

        scroll.addView(content);
        main.addView(scroll,new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,0,1
        ));


        

        LinearLayout toolbar=new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER);
        toolbar.setPadding(2,8,2,5);
        toolbar.setBackgroundColor(Color.TRANSPARENT);

        Button save=readerButton("★\nحفظ علامة");
        Button saved=readerButton("↩\nالانتقال للعلامة");
        Button pagesButton=readerButton("▤\nالصفحات");
        Button juzButton=readerButton("۞\nالأجزاء");
        Button index=readerButton("☰\nالفهرس");

        Button[] buttons={save,saved,pagesButton,juzButton,index};
        for(Button b:buttons) {
            LinearLayout.LayoutParams bp=
                new LinearLayout.LayoutParams(0,65,1);
            bp.setMargins(3,0,3,0);
            toolbar.addView(b,bp);

            android.graphics.drawable.GradientDrawable glass =
                new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{
                        Color.argb(115,105,165,139),
                        Color.argb(75,31,105,87),
                        Color.argb(205,4,40,34)
                    }
                );
            float d=getResources().getDisplayMetrics().density;
            glass.setCornerRadius(18*d);
            glass.setStroke(Math.max(1,(int)(1.2f*d)),Color.argb(175,214,181,104));
            b.setBackground(glass);
            b.setElevation(7*d);
            b.setTextColor(Color.rgb(226,197,125));
            b.setPadding(2,3,2,3);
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
        final boolean[] controlsShown={true};

        View.OnTouchListener pageTouch=new View.OnTouchListener() {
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
                        if(dx>0 && page<604) goToPage(page+1);
                        else if(dx<0 && page>1) goToPage(page-1);
                    } else if(Math.abs(dx)<20 && Math.abs(dy)<20) {
                        controlsShown[0]=!controlsShown[0];
                        header.setVisibility(controlsShown[0] ? View.VISIBLE : View.GONE);
                        toolbar.setVisibility(controlsShown[0] ? View.VISIBLE : View.GONE);
                    }
                    return true;
                }
                return true;
            }
        };

        scroll.setOnTouchListener(pageTouch);
        content.setOnTouchListener(pageTouch);

        main.setTranslationX(90);
        main.setAlpha(0.45f);
        main.animate()
            .translationX(0)
            .alpha(1f)
            .setDuration(360)
            .setInterpolator(new android.view.animation.DecelerateInterpolator())
            .start();
    }



    String westernDigits(String value) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '٠' && c <= '٩')
                c = (char)('0' + c - '٠');
            else if (c >= '۰' && c <= '۹')
                c = (char)('0' + c - '۰');
            result.append(c);
        }
        return result.toString();
    }

    void addQuranTextRow(LinearLayout content, String value, int page, int pad) {
        if (value.trim().isEmpty()) return;
        TextView row = new TextView(this);
        row.setText(westernDigits(value));
        row.setGravity(Gravity.CENTER);
        row.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        row.setTextDirection(View.TEXT_DIRECTION_RTL);
        row.setIncludeFontPadding(false);
        if (uthmanicFont == null) {
            try {
                uthmanicFont = Typeface.createFromAsset(
                    getAssets(), "fonts/UthmanicHafs.ttf"
                );
            } catch (Exception e) {
                uthmanicFont = Typeface.SERIF;
            }
        }
        row.setTypeface(uthmanicFont);
        row.setTextSize(page == 1 ? 30 : 29);
        row.setTextColor(Color.rgb(20, 75, 48));
        row.setShadowLayer(1.0f,0f,1.0f,Color.argb(65,8,67,45));
        row.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        row.setLineSpacing(3, 1.08f);
        row.setPadding(pad, pad * 2, pad, pad * 2);
        content.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    void loadPageLayout(int page, LinearLayout content) {
        content.removeAllViews();
        content.setGravity(Gravity.CENTER_VERTICAL);

        try {
            String number = (page < 10 ? "00" : page < 100 ? "0" : "") + page;
            String file = "quran/layout/page-" + number + ".json";

            InputStream in = getAssets().open(file);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            in.close();

            JSONObject data = new JSONObject(new String(out.toByteArray(), "UTF-8"));
            JSONArray lines = data.getJSONArray("lines");
            int pad = (int)(getResources().getDisplayMetrics().density * 5);

            StringBuilder joinedVerses = new StringBuilder();

            for (int i = 0; i < lines.length(); i++) {
                JSONObject line = lines.getJSONObject(i);
                String type = line.optString("type", "text");
                String value = line.optString("text", "");

                if ("text".equals(type)) {
                    if (!value.trim().isEmpty()) {
                        if (joinedVerses.length() > 0) joinedVerses.append(" ");
                        joinedVerses.append(value.trim());
                    }
                    continue;
                }

                if (joinedVerses.length() > 0) {
                    addQuranTextRow(content, joinedVerses.toString(), page, pad);
                    joinedVerses.setLength(0);
                }

                if ("basmala".equals(type)) {
                    value = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ";
                }
                if (value.trim().isEmpty()) continue;

                TextView row = new TextView(this);
                row.setText(westernDigits(value));
                row.setGravity(Gravity.CENTER);
                row.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
                row.setTextDirection(View.TEXT_DIRECTION_RTL);
                row.setIncludeFontPadding(false);
                row.setTypeface(Typeface.SERIF);

                if ("surah-header".equals(type)) {
                    row.setTextSize(21);
                    row.setTypeface(Typeface.SERIF, Typeface.BOLD);
                    row.setTextColor(Color.rgb(180, 135, 45));
                    row.setPadding(pad, pad * 2, pad, pad);
                } else {
                    row.setTextSize(23);
                    row.setTextColor(Color.rgb(15, 105, 65));
                    row.setPadding(pad, pad, pad, pad * 2);
                }

                content.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }

            if (joinedVerses.length() > 0)
                addQuranTextRow(content, joinedVerses.toString(), page, pad);

        } catch (Exception e) {
            TextView error = new TextView(this);
            error.setText("تعذر تحميل تخطيط الصفحة " + page + "\n" + e.getMessage());
            error.setTextColor(Color.RED);
            error.setGravity(Gravity.CENTER);
            content.addView(error);
        }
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

    void setupTilt() {
        if (sensorManager == null)
            sensorManager = (android.hardware.SensorManager)
                getSystemService(SENSOR_SERVICE);

        if (tiltListener == null) {
            tiltListener = new android.hardware.SensorEventListener() {
                public void onSensorChanged(android.hardware.SensorEvent e) {
                    if (readingBackground == null) return;
                    float x = Math.max(-1f, Math.min(1f, e.values[0] / 9.8f));
                    float y = Math.max(-1f, Math.min(1f, e.values[1] / 9.8f));
                    readingBackground.setOffset(-x * 7f, y * 7f);
                }
                public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) {}
            };
        }

        android.hardware.Sensor sensor = sensorManager.getDefaultSensor(
            android.hardware.Sensor.TYPE_ACCELEROMETER
        );
        if (sensor != null) {
            sensorManager.unregisterListener(tiltListener);
            sensorManager.registerListener(
                tiltListener, sensor,
                android.hardware.SensorManager.SENSOR_DELAY_UI
            );
        }
    }

    @Override
    protected void onPause() {
        if (sensorManager != null && tiltListener != null)
            sensorManager.unregisterListener(tiltListener);
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (readingBackground != null) setupTilt();
    }

    class ParallaxDrawable extends Drawable {
        Bitmap bitmap;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float dx, dy;
        int opacity = 255;

        ParallaxDrawable(Bitmap b) { bitmap = b; }

        void setOffset(float x, float y) {
            dx = x;
            dy = y;
            invalidateSelf();
        }

        public void draw(Canvas canvas) {
            if (bitmap == null) return;
            Rect b = getBounds();
            float scale = Math.max(
                (float)b.width() / bitmap.getWidth(),
                (float)b.height() / bitmap.getHeight()
            ) * 1.06f;
            float w = bitmap.getWidth() * scale;
            float h = bitmap.getHeight() * scale;
            float left = (b.width() - w) / 2f + dx;
            float top = (b.height() - h) / 2f + dy;
            paint.setAlpha(opacity);
            canvas.drawBitmap(bitmap, null,
                new RectF(b.left + left, b.top + top,
                          b.left + left + w, b.top + top + h), paint);
        }

        public void setAlpha(int a) {
            opacity = a;
            invalidateSelf();
        }

        public void setColorFilter(android.graphics.ColorFilter f) {
            paint.setColorFilter(f);
            invalidateSelf();
        }

        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    public void onBackPressed() {
        showHome();
    }
}
