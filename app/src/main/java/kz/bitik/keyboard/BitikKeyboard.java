package kz.bitik.keyboard;

import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;

/** Қазақша терілген сөзді сол сәтте бітікке айналдыратын пернетақта. */
public class BitikKeyboard extends InputMethodService implements KeysView.Listener {
    /** Әлі аяқталмаған сөздің кирилл әріптері. */
    private final StringBuilder raw = new StringBuilder();
    private Bitik.Options options = new Bitik.Options();
    private KeysView keys;
    /** Құпиясөз, пошта, сілтеме өрістерінде мәтін түрлендірілмейді. */
    private boolean plain;

    @Override
    public View onCreateInputView() {
        keys = new KeysView(this, this);
        return keys;
    }

    @Override
    public void onStartInput(EditorInfo info, boolean restarting) {
        super.onStartInput(info, restarting);
        raw.setLength(0);
        options = Prefs.options(this);
        plain = isPlain(info.inputType);
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        int type = info.inputType & InputType.TYPE_MASK_CLASS;
        boolean digits = type == InputType.TYPE_CLASS_NUMBER || type == InputType.TYPE_CLASS_PHONE
                || type == InputType.TYPE_CLASS_DATETIME;
        if (!restarting) keys.show(digits ? KeysView.SYMBOLS : KeysView.CYRILLIC);
    }

    @Override
    public void onFinishInput() {
        raw.setLength(0);
        super.onFinishInput();
    }

    private static boolean isPlain(int inputType) {
        if ((inputType & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return true;
        switch (inputType & InputType.TYPE_MASK_VARIATION) {
            case InputType.TYPE_TEXT_VARIATION_PASSWORD:
            case InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD:
            case InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD:
            case InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS:
            case InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS:
            case InputType.TYPE_TEXT_VARIATION_URI:
                return true;
            default:
                return false;
        }
    }

    @Override
    public void onUpdateSelection(int oldStart, int oldEnd, int newStart, int newEnd, int composeStart, int composeEnd) {
        super.onUpdateSelection(oldStart, oldEnd, newStart, newEnd, composeStart, composeEnd);
        // Курсор басқа жерге қойылса, терілген сөз аяқталды деп саналады
        if (raw.length() > 0 && composeEnd >= 0 && (newStart != composeEnd || newEnd != composeEnd)) finishWord();
    }

    private void finishWord() {
        raw.setLength(0);
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.finishComposingText();
    }

    @Override
    public void onText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (!plain && text.length() == 1 && Bitik.isLetter(text.charAt(0))) {
            raw.append(text);
            ic.setComposingText(Bitik.word(raw.toString(), options), 1);
            return;
        }
        finishWord();
        ic.commitText(text, 1);
    }

    @Override
    public void onSpace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        finishWord();
        CharSequence before = ic.getTextBeforeCursor(2, 0);
        boolean afterRune = before != null && before.length() > 0
                && Bitik.isRune(Character.codePointBefore(before, before.length()));
        ic.commitText(!plain && options.separator && afterRune ? ":" : " ", 1);
    }

    @Override
    public void onDelete() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (raw.length() > 0) {
            raw.setLength(raw.length() - 1);
            ic.setComposingText(raw.length() == 0 ? "" : Bitik.word(raw.toString(), options), 1);
            if (raw.length() == 0) ic.finishComposingText();
            return;
        }
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) ic.commitText("", 1);
        else ic.deleteSurroundingTextInCodePoints(1, 0);
    }

    @Override
    public void onEnter() {
        finishWord();
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null) return;
        if (info == null || !sendDefaultEditorAction(true)) ic.commitText("\n", 1);
    }

    @Override
    public void onNextKeyboard() {
        finishWord();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && switchToPreviousInputMethod()) return;
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();
    }
}
