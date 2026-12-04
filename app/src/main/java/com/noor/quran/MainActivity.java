package com.noor.quran;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.xmlpull.v1.XmlPullParser;
import android.util.Xml;
import java.util.ArrayList;

public class MainActivity extends Activity {

    int green = Color.rgb(7,59,50);
    int gold = Color.rgb(214,181,104);
    int cream = Color.rgb(248,244,233);

    ArrayList<Surah> surahs = new ArrayList<>();

    static class Surah {
        String name;
        int number;
        ArrayList<Verse> verses = new ArrayList<>();
    }

    static class Verse {
        int number;
        String text;
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    TextView makeText(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.SERIF, Typeface.NORMAL);
        return t;
    }

    LinearLayout page() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18,20,18,18);
        root.setBackgroundColor(cream);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return root;
    }

    Button makeButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(17);
        b.setTextColor(green);
        b.setAllCaps(false);
        b.setBackground(shape(Color.WHITE,20));
        return b;
    }

    void loadQuran() throws Exception {
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(
            getAssets().open("quran/quran-uthmani.xml"),
            "UTF-8"
        );

        Surah current = null;
        int event;

        while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                String tag = parser.getName();

                if ("sura".equals(tag)) {
                    current = new Surah();
                    current.number = Integer.parseInt(
                        parser.getAttributeValue(null,"index")
                    );
                    current.name =
                        parser.getAttributeValue(null,"name");
                    surahs.add(current);
                }

                else if ("aya".equals(tag) && current != null) {
                    Verse v = new Verse();
                    v.number = Integer.parseInt(
                        parser.getAttributeValue(null,"index")
                    );
                    v.text =
                        parser.getAttributeValue(null,"text");
                    current.verses.add(v);
                }
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            loadQuran();
            showHome();
        } catch (Exception e) {
            TextView error = makeText(
                "حدث خطأ في تحميل المصحف: " + e.getMessage(),
                16, Color.RED
            );
            setContentView(error);
        }
    }

    void showHome() {
        LinearLayout root = page();

        TextView header = makeText(
            "۞ نُورُ القُرآن ۞",30,gold
        );
        header.setBackground(shape(green,28));
        header.setPadding(10,35,10,35);
        root.addView(header);

        TextView welcome = makeText(
            "السلام عليكم ورحمة الله",23,green
        );
        LinearLayout.LayoutParams wp =
            new LinearLayout.LayoutParams(-1,-2);
        wp.topMargin = 35;
        root.addView(welcome,wp);

        TextView subtitle = makeText(
            "رفيقك في تلاوة القرآن الكريم",17,green
        );
        root.addView(subtitle);

        Button start = makeButton("📖  ابدأ القراءة");
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1,65);
        p.topMargin = 40;
        root.addView(start,p);
        start.setOnClickListener(v -> showSurahs());

        TextView count = makeText(
            "114 سورة  •  6236 آية",16,green
        );
        LinearLayout.LayoutParams cp =
            new LinearLayout.LayoutParams(-1,-2);
        cp.topMargin = 25;
        root.addView(count,cp);

        setContentView(root);
    }

    void showSurahs() {
        LinearLayout root = page();

        Button back = makeButton("‹  الرئيسية");
        root.addView(back);
        back.setOnClickListener(v -> showHome());

        TextView title = makeText(
            "فهرس السور",25,green
        );
        LinearLayout.LayoutParams tp =
            new LinearLayout.LayoutParams(-1,-2);
        tp.topMargin = 20;
        root.addView(title,tp);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (Surah s : surahs) {
            Button b = makeButton(
                s.number + "  •  " + s.name +
                "     |     " + s.verses.size() + " آيات"
            );

            LinearLayout.LayoutParams bp =
                new LinearLayout.LayoutParams(-1,62);
            bp.topMargin = 8;
            list.addView(b,bp);

            b.setOnClickListener(v -> showReader(s));
        }

        scroll.addView(list);
        root.addView(scroll,new LinearLayout.LayoutParams(
            -1,0,1
        ));

        setContentView(root);
    }

    void showReader(Surah s) {
        LinearLayout root = page();

        Button back = makeButton("‹  فهرس السور");
        root.addView(back);
        back.setOnClickListener(v -> showSurahs());

        TextView title = makeText(
            "سورة " + s.name,27,green
        );
        LinearLayout.LayoutParams tp =
            new LinearLayout.LayoutParams(-1,-2);
        tp.topMargin = 20;
        root.addView(title,tp);

        if (s.number != 1 && s.number != 9) {
            TextView basmala = makeText(
                "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                23,green
            );
            LinearLayout.LayoutParams bp =
                new LinearLayout.LayoutParams(-1,-2);
            bp.topMargin = 25;
            root.addView(basmala,bp);
        }

        ScrollView scroll = new ScrollView(this);
        LinearLayout verses = new LinearLayout(this);
        verses.setOrientation(LinearLayout.VERTICAL);
        verses.setPadding(5,15,5,20);

        for (Verse v : s.verses) {
            TextView ayah = makeText(v.text,25,green);
            ayah.setGravity(Gravity.CENTER);
            ayah.setPadding(8,18,8,8);
            verses.addView(ayah);

            TextView number = makeText(
                "۞ " + v.number + " ۞",15,gold
            );
            verses.addView(number);
        }

        scroll.addView(verses);
        root.addView(scroll,new LinearLayout.LayoutParams(
            -1,0,1
        ));

        setContentView(root);
    }
}
