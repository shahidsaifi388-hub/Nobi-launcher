package com.jaadu.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import java.util.List;

/** Home screen: koi icon nahi. */
public class MainActivity extends Activity {
    @Override
    protected void onResume() {
        super.onResume();
        if (Store.lockOn(this)) {
            startForegroundService(new Intent(this, LockService.class));
            if (LockService.locked) {
                startActivity(new Intent(this, LockActivity.class));
                return;
            }
        }
        build();
    }

    private void build() {
        String hint = Store.items(this).isEmpty()
                ? "Screen ko dabaye rakho → Settings\nPhir apni nishaniyan banao"
                : "";
        Ui.Screen s = Ui.screen(this, hint);
        s.pad.setLongPress(() -> startActivity(new Intent(this, SettingsActivity.class)));
        s.pad.setListener(pts -> open(s, pts));
        setContentView(s.root);
    }

    private void open(Ui.Screen s, List<float[]> pts) {
        Store.Item best = null;
        float bestScore = 0.13f;
        for (Store.Item it : Store.items(this)) {
            List<float[]> shape = it.lat
                    ? Shapes.lat(Shapes.level(Store.opens(this, it.pkg)))
                    : Shapes.decode(it.shape);
            float score = Shapes.score(pts, shape);
            if (score < bestScore) {
                bestScore = score;
                best = it;
            }
        }
        if (best == null) {
            s.msg.setText("🤔 Jaadu samajh nahi aaya, dobara banao");
            return;
        }
        Intent i = getPackageManager().getLaunchIntentForPackage(best.pkg);
        if (i == null) {
            s.msg.setText(best.name + " phone mein nahi mili");
            return;
        }
        if (best.lat) Store.addOpen(this, best.pkg);
        startActivity(i);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Home screen pe back kuch nahi karta.
    }
}
