package com.jaadu.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;

/** Nishani wala screen lock. */
public class LockActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setShowWhenLocked(true);
        Ui.Screen s = Ui.screen(this, "🔒 Apni nishani banao");
        s.pad.setListener(pts -> {
            String saved = Store.p(this).getString("lockShape", "");
            if (Shapes.score(pts, Shapes.decode(saved)) < 0.11f) unlock();
            else s.msg.setText("❌ Galat nishani");
        });

        Button pin = new Button(this);
        pin.setText("PIN se kholo");
        pin.setOnClickListener(v -> askPin(s));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = Ui.dp(this, 48);
        s.root.addView(pin, lp);
        setContentView(s.root);
    }

    private void askPin(Ui.Screen s) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        new AlertDialog.Builder(this).setTitle("PIN daalo").setView(input)
                .setPositiveButton("OK", (d, w) -> {
                    if (input.getText().toString().equals(Store.p(this).getString("pin", ""))) unlock();
                    else s.msg.setText("❌ Galat PIN");
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void unlock() {
        LockService.locked = false;
        finish();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Bina nishani ke band nahi hoga.
    }
}
