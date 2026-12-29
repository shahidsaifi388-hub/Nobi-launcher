package com.jaadu.launcher;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import java.io.File;

/** Wallpaper, ghadi aur sandesh: home aur lock dono ke liye. */
final class Ui {
    static final class Screen {
        FrameLayout root;
        GestureView pad;
        TextView msg;
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static File wallpaper(Context c) {
        return new File(c.getFilesDir(), "wallpaper");
    }

    private static Bitmap load(File f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 2400) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(f.getPath(), o);
    }

    static Screen screen(Activity a, String message) {
        Screen s = new Screen();
        s.root = new FrameLayout(a);
        s.root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(28, 31, 74), Color.rgb(8, 9, 24)}));

        Bitmap b = wallpaper(a).exists() ? load(wallpaper(a)) : null;
        if (b != null) {
            ImageView img = new ImageView(a);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setImageBitmap(b);
            s.root.addView(img);
        }
        View dim = new View(a);
        dim.setBackgroundColor(Color.argb(Store.p(a).getInt("dim", 60), 0, 0, 0));
        s.root.addView(dim);

        s.pad = new GestureView(a);
        s.root.addView(s.pad);

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setGravity(Gravity.CENTER_HORIZONTAL);
        top.setPadding(dp(a, 20), dp(a, 64), dp(a, 20), 0);
        if (Store.p(a).getBoolean("clock", true)) {
            TextClock clock = new TextClock(a);
            String f = Store.p(a).getBoolean("h24", false) ? "HH:mm" : "h:mm";
            clock.setFormat12Hour(f);
            clock.setFormat24Hour(f);
            clock.setTextSize(64);
            clock.setTextColor(Store.p(a).getInt("color", Color.WHITE));
            clock.setGravity(Gravity.CENTER);
            top.addView(clock);
        }
        s.msg = new TextView(a);
        s.msg.setTextSize(16);
        s.msg.setTextColor(Color.rgb(255, 215, 106));
        s.msg.setShadowLayer(6, 0, 0, Color.BLACK);
        s.msg.setGravity(Gravity.CENTER);
        s.msg.setText(message);
        top.addView(s.msg);
        s.root.addView(top, new FrameLayout.LayoutParams(-1, -2));
        return s;
    }
}
