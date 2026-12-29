package kz.bitik.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.EditText;

/** Пернетақтаны қосу, байқап көру және баптау беті. */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        findViewById(R.id.enable).setOnClickListener(
                v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        findViewById(R.id.choose).setOnClickListener(
                v -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        findViewById(R.id.converter).setOnClickListener(
                v -> startActivity(new Intent(this, ConverterActivity.class)));
        ((EditText) findViewById(R.id.sample))
                .setTypeface(Typeface.createFromAsset(getAssets(), "NotoSansOldTurkic.ttf"));
        bind(R.id.separator, Prefs.SEPARATOR, true);
        bind(R.id.old, Prefs.OLD, false);
        bind(R.id.yenisei_e, Prefs.YENISEI_E, false);
        bind(R.id.zh_as_ch, Prefs.ZH_AS_CH, false);
    }

    private void bind(int id, String key, boolean initial) {
        SharedPreferences prefs = Prefs.get(this);
        CheckBox box = findViewById(id);
        box.setSaveEnabled(false);
        box.setChecked(prefs.getBoolean(key, initial));
        box.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean(key, on).apply();
            // Ашық тұрған пернетақта жаңа баптауды бірден алуы үшін
            View field = findViewById(R.id.sample);
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).restartInput(field);
        });
    }
}
