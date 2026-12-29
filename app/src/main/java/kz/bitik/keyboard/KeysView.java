package kz.bitik.keyboard;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Пернелердің үш беті: кирилл, бітік таңбалары, сандар мен белгілер. */
@SuppressLint("ViewConstructor")
final class KeysView extends LinearLayout {
    interface Listener {
        void onText(String text);
        void onSpace();
        void onDelete();
        void onEnter();
        void onNextKeyboard();
    }

    static final int CYRILLIC = 0, RUNES = 1, SYMBOLS = 2;

    private static final String[][] CYRILLIC_ROWS = {
        {"ә", "і", "ң", "ғ", "ү", "ұ", "қ", "ө", "һ", "ъ"},
        {"й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х"},
        {"ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э"},
        {"я", "ч", "с", "м", "и", "т", "ь", "б", "ю", "ё"},
    };
    /** Таңба және оның дыбысы: ба жуан б, бе жіңішке б. */
    private static final String[][] RUNE_ROWS = {
        {"𐰀 а/е", "𐰁 ә", "𐰅 е", "𐰃 ы/і", "𐰆 о/ұ", "𐰇 ө/ү", "𐰍 ғ", "𐰏 г"},
        {"𐰉 ба", "𐰋 бе", "𐰑 да", "𐰓 де", "𐰖 йа", "𐰘 йе", "𐰴 қ", "𐰚 к"},
        {"𐰞 ла", "𐰠 ле", "𐰣 на", "𐰤 не", "𐰺 ра", "𐰼 ре", "𐰽 са", "𐰾 се"},
        {"𐱃 та", "𐱅 те", "𐰢 м", "𐰭 ң", "𐰯 п", "𐰔 з", "𐰲 ч", "𐱁 ш"},
        {"𐰸 оқ", "𐰶 ық", "𐰜 өк", "𐰡 лт", "𐰦 нт", "𐰨 нч", ":"},
    };
    private static final String[][] SYMBOL_ROWS = {
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"@", "#", "№", "%", "&", "-", "+", "(", ")", "/"},
        {"*", "\"", "«", "»", "'", ":", ";", "!", "?", "="},
        {"_", "₸", "[", "]", "<", ">", "~", "^", "|"},
    };

    private final Listener listener;
    private final Typeface runes;
    private final Runnable repeat = new Runnable() {
        @Override
        public void run() {
            listener.onDelete();
            postDelayed(this, 60);
        }
    };

    KeysView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        runes = Typeface.createFromAsset(context.getAssets(), "NotoSansOldTurkic.ttf");
        setOrientation(VERTICAL);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setBackgroundColor(context.getColor(R.color.board));
        int p = dp(3);
        setPadding(p, dp(6), p, dp(6));
        show(CYRILLIC);
    }

    void show(int page) {
        removeCallbacks(repeat);
        removeAllViews();
        String[][] rows = page == RUNES ? RUNE_ROWS : page == SYMBOLS ? SYMBOL_ROWS : CYRILLIC_ROWS;
        for (int i = 0; i < rows.length; i++) {
            LinearLayout row = row();
            for (String k : rows[i]) addText(row, k);
            if (i == rows.length - 1) addDelete(row);
        }
        LinearLayout last = row();
        if (page == CYRILLIC) add(last, "𐰀𐰉", 1.5f, R.string.runes, () -> show(RUNES));
        else add(last, "АӘБ", 1.5f, R.string.cyrillic, () -> show(CYRILLIC));
        if (page == SYMBOLS) add(last, "𐰀𐰉", 1.5f, R.string.runes, () -> show(RUNES));
        else add(last, "123", 1.5f, R.string.symbols, () -> show(SYMBOLS));
        add(last, "⌨", 1.2f, R.string.next_keyboard, listener::onNextKeyboard);
        addText(last, ",");
        add(last, getContext().getString(R.string.space), 3.5f, R.string.space, listener::onSpace);
        addText(last, ".");
        if (page != SYMBOLS) addText(last, "?");
        add(last, "↵", 1.5f, R.string.enter, listener::onEnter);
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(getContext());
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, dp(48)));
        return row;
    }

    private void addText(LinearLayout row, String key) {
        int gap = key.indexOf(' ');
        String text = gap < 0 ? key : key.substring(0, gap);
        TextView v = add(row, text, 1, 0, () -> listener.onText(text));
        if (gap > 0) {
            SpannableString s = new SpannableString(key.replace(' ', '\n'));
            s.setSpan(new RelativeSizeSpan(0.55f), gap, key.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            v.setText(s);
            v.setContentDescription(key.substring(gap + 1));
        }
    }

    private TextView add(LinearLayout row, String label, float weight, int description, Runnable action) {
        TextView v = new TextView(getContext());
        v.setText(label);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        v.setTextColor(getContext().getColor(R.color.key_text));
        v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, label.length() > 2 && description != 0 ? 15 : 21);
        if (Bitik.isRune(label.codePointAt(0))) v.setTypeface(runes);
        v.setBackgroundResource(description == 0 ? R.drawable.key : R.drawable.key_action);
        if (description != 0) v.setContentDescription(getContext().getString(description));
        v.setOnClickListener(x -> action.run());
        v.setOnTouchListener((x, e) -> press(x, e, action, false));
        LayoutParams lp = new LayoutParams(0, LayoutParams.MATCH_PARENT, weight);
        int m = dp(2);
        lp.setMargins(m, m, m, m);
        row.addView(v, lp);
        return v;
    }

    private void addDelete(LinearLayout row) {
        TextView v = add(row, "⌫", 1.4f, R.string.delete, listener::onDelete);
        v.setOnTouchListener((x, e) -> press(x, e, listener::onDelete, true));
    }

    /** Жылдам теру үшін перне басылған сәтте іске қосылады. */
    private boolean press(View v, MotionEvent e, Runnable action, boolean repeats) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                v.setPressed(true);
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (repeats) postDelayed(repeat, 400);
                action.run();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                v.setPressed(false);
                removeCallbacks(repeat);
                return true;
            default:
                return true;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(repeat);
        super.onDetachedFromWindow();
    }
}
