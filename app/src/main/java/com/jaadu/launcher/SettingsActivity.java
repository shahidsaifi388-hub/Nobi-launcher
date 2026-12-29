package com.jaadu.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class SettingsActivity extends Activity {
    private static final int PICK_WALLPAPER = 1;
    private LinearLayout box;

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        box.setPadding(p, p * 3, p, p * 3);
        scroll.addView(box);

        title("Home");
        button("Jaadu ko default launcher banao", () -> startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));

        title("Wallpaper aur look");
        button("Apna wallpaper chuno", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            startActivityForResult(i, PICK_WALLPAPER);
        });
        button("Wallpaper hatao", () -> {
            Ui.wallpaper(this).delete();
            toast("Hata diya");
        });
        text("Wallpaper ko kitna gehra karna hai");
        SeekBar dim = new SeekBar(this);
        dim.setMax(200);
        dim.setProgress(Store.p(this).getInt("dim", 60));
        dim.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                Store.p(SettingsActivity.this).edit().putInt("dim", v).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        box.addView(dim);
        toggle("Ghadi dikhao", "clock", true);
        toggle("24 ghante wali ghadi", "h24", false);
        button("Ghadi ka rang", this::pickColor);

        title("Nishaniyan");
        for (Store.Item it : Store.items(this)) {
            String how = it.lat ? "lat wali: " + Shapes.LAT_NAMES[Shapes.level(Store.opens(this, it.pkg))] : "apni nishani";
            button("✖ " + it.name + " (" + how + ")", () -> confirmDelete(it));
        }
        button("➕ Nayi nishani jodo", () -> pickApp((pkg, name) -> draw("\"" + name + "\" ke liye nishani banao", null, pts -> add(pkg, name, Shapes.encode(pts), false))));
        button("🍿 Lat wali app jodo (har baar mushkil)", () -> pickApp((pkg, name) -> add(pkg, name, "", true)));

        title("Screen lock");
        Switch lock = new Switch(this);
        lock.setText("Nishani wala lock");
        lock.setChecked(Store.lockOn(this));
        lock.setOnCheckedChangeListener((v, on) -> setLock(on));
        box.addView(lock);
        button("Lock ki nishani aur PIN badlo", this::setupLock);
        text("Ye extra lock hai, phone ke asli lock jitna mazboot nahi. Phone ka PIN chalu rehne do.");

        title("Zaroorat pade to");
        button("Saari apps dekho", () -> pickApp((pkg, name) -> {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) startActivity(i);
        }));
        button("Phone ki settings", () -> startActivity(new Intent(Settings.ACTION_SETTINGS)));
        setContentView(scroll);
    }

    private void title(String s) {
        TextView t = text(s);
        t.setTextSize(22);
        t.setTextColor(Color.rgb(255, 215, 106));
        t.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 6));
    }

    private TextView text(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        box.addView(t);
        return t;
    }

    private void button(String s, Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(v -> r.run());
        box.addView(b);
    }

    private void toggle(String label, String key, boolean def) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setChecked(Store.p(this).getBoolean(key, def));
        s.setOnCheckedChangeListener((v, on) -> Store.p(this).edit().putBoolean(key, on).apply());
        box.addView(s);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private void pickColor() {
        String[] names = {"Safed", "Peela", "Neela", "Gulabi", "Hara"};
        int[] colors = {Color.WHITE, Color.rgb(255, 215, 106), Color.rgb(143, 211, 255),
                Color.rgb(255, 150, 200), Color.rgb(140, 240, 160)};
        new AlertDialog.Builder(this).setTitle("Rang chuno")
                .setItems(names, (d, i) -> Store.p(this).edit().putInt("color", colors[i]).apply())
                .show();
    }

    private interface AppPick {
        void done(String pkg, String name);
    }

    private void pickApp(AppPick pick) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
        apps.sort((a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
        List<String> names = new ArrayList<>();
        for (ResolveInfo r : apps) names.add(r.loadLabel(pm).toString());
        new AlertDialog.Builder(this).setTitle("App chuno")
                .setItems(names.toArray(new String[0]),
                        (d, i) -> pick.done(apps.get(i).activityInfo.packageName, names.get(i)))
                .show();
    }

    /** Full screen pe nishani banwata hai. skip = jis app ki purani nishani se takraav check nahi karna. */
    private void draw(String message, String skip, Consumer<List<float[]>> done) {
        Dialog dialog = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        Ui.Screen s = Ui.screen(this, message);
        s.pad.setListener(pts -> {
            dialog.dismiss();
            done.accept(pts);
        });
        dialog.setContentView(s.root);
        dialog.show();
    }

    private void add(String pkg, String name, String shape, boolean lat) {
        List<Store.Item> list = Store.items(this);
        list.removeIf(it -> it.pkg.equals(pkg));
        if (!lat) {
            for (Store.Item it : list) {
                if (!it.lat && Shapes.score(Shapes.decode(shape), Shapes.decode(it.shape)) < 0.13f) {
                    toast("Ye " + it.name + " jaisi hai, kuch alag banao");
                    return;
                }
            }
        }
        Store.Item item = new Store.Item();
        item.pkg = pkg;
        item.name = name;
        item.shape = shape;
        item.lat = lat;
        list.add(item);
        Store.saveItems(this, list);
        toast(lat ? name + ": pehli baar seedhi line, phir mushkil" : name + " ki nishani save ho gayi");
        build();
    }

    private void confirmDelete(Store.Item item) {
        new AlertDialog.Builder(this).setTitle(item.name + " ki nishani hatayein?")
                .setPositiveButton("Hatao", (d, w) -> {
                    List<Store.Item> list = Store.items(this);
                    list.removeIf(it -> it.pkg.equals(item.pkg));
                    Store.saveItems(this, list);
                    build();
                })
                .setNegativeButton("Nahi", null).show();
    }

    private void setLock(boolean on) {
        Store.p(this).edit().putBoolean("lockOn", on).apply();
        if (!on) {
            LockService.locked = false;
            stopService(new Intent(this, LockService.class));
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            toast("Lock ke liye 'Display over other apps' ki permission do");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        }
        if (Store.lockOn(this)) startForegroundService(new Intent(this, LockService.class));
        else setupLock();
    }

    private void setupLock() {
        draw("Lock ki nishani banao", null, first -> draw("Wahi nishani dobara banao", null, second -> {
            if (Shapes.score(first, second) >= 0.11f) {
                toast("Dono alag thi, phir se try karo");
                build();
                return;
            }
            EditText pin = new EditText(this);
            pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            new AlertDialog.Builder(this).setTitle("Backup PIN (kam se kam 4 ank)").setView(pin)
                    .setPositiveButton("Save", (d, w) -> {
                        String value = pin.getText().toString();
                        if (value.length() < 4) {
                            toast("PIN chhota hai, phir se karo");
                        } else {
                            Store.p(this).edit().putString("lockShape", Shapes.encode(first))
                                    .putString("pin", value).putBoolean("lockOn", true).apply();
                            startForegroundService(new Intent(this, LockService.class));
                            toast("Lock chalu ✅");
                        }
                        build();
                    })
                    .setNegativeButton("Cancel", null).show();
        }));
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_WALLPAPER || result != RESULT_OK || data == null || data.getData() == null) return;
        File temp = new File(getFilesDir(), "wallpaper.tmp");
        try (InputStream in = getContentResolver().openInputStream(data.getData());
             OutputStream out = new FileOutputStream(temp)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } catch (IOException | SecurityException e) {
            toast("Photo nahi khuli");
            return;
        }
        temp.renameTo(Ui.wallpaper(this));
        toast("Wallpaper lag gaya ✅");
    }
}
