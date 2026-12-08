package com.amarkeyboard.ime;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class AmarKeyboardService extends InputMethodService {
    public static String pendingVoiceText = null;
    public static AmarKeyboardService instance = null;
    private int mode = 0;
    private boolean isShifted = false;
    private String currentWord = "";
    private LinearLayout rowsContainer, suggestionContainer;

    private final String[][] bnNormal = {
        {"অ","আ","ই","ঈ","উ","ঊ","এ","ঐ","ও","ঔ"},
        {"ক","খ","গ","ঘ","ঙ","চ","ছ","জ","ঝ","ঞ"},
        {"ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ","ন"},
        {"SHIFT","প","ফ","ব","ভ","ম","য","র","ল","শ","ষ","স","হ","BACK"},
        {"SYM","LANG",",","SPACE","।","ENTER"}
    };
    private final String[][] bnShift = {
        {"া","ি","ী","ু","ূ","ৃ","ে","ৈ","ো","ৌ"},
        {"ং","ঃ","ঁ","্য","্র","্","ৎ","ক্ষ","জ্ঞ","৳"},
        {"১","২","৩","৪","৫","৬","৭","৮","৯","০"},
        {"SHIFT","!","?","\"","'","-","(",")",":",";","/","BACK"},
        {"SYM","LANG",",","SPACE","।","ENTER"}
    };
    private final String[][] enLayout = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"SHIFT","z","x","c","v","b","n","m","BACK"},
        {"SYM","LANG",",","SPACE",".","ENTER"}
    };
    private final String[][] symLayout = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","৳","_","&","-","+","(",")","/"},
        {"*","\"","'",":",";","!","?","~","BACK"},
        {"ABC","LANG",",","SPACE",".","ENTER"}
    };
    private final String[][] emojiLayout = {
        {"😀","😂","🥰","😍","😎","😢","😭","😡","👍","🙏"},
        {"❤️","💔","🔥","✨","🎉","👏","🤝","💯","🌹","🇧🇩"},
        {"😊","🤔","😴","🤣","🥳","😇","🤩","😱","👌","✌️"},
        {"ABC","EMOJI_OFF","SPACE","BACK","ENTER"}
    };
    private final String[] bnDict = {"আমি","আমার","আমাদের","আপনি","আপনার","কেমন","আছেন","ভালো","আছি","ধন্যবাদ","তুমি","তোমার","কি","করছো","হ্যাঁ","না","ঠিক","আছে","বাংলাদেশ","ঢাকা"};
    private final String[] enDict = {"the","and","you","that","was","for","are","with","hello","how","good","morning","night","thank","please","yes","okay"};

    @Override
    public View onCreateInputView() {
        instance = this;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#ECEFF1"));
        root.setPadding(8, 8, 8, 20);
        LinearLayout topStrip = new LinearLayout(this);
        topStrip.setOrientation(LinearLayout.HORIZONTAL);
        topStrip.setGravity(Gravity.CENTER_VERTICAL);
        topStrip.setBackgroundColor(Color.parseColor("#E3E7EA"));
        topStrip.setPadding(8, 6, 8, 6);
        LinearLayout.LayoutParams stripParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 105);
        stripParams.setMargins(0, 0, 0, 10);
        topStrip.setLayoutParams(stripParams);
        topStrip.addView(createIconBtn("😊", v -> { mode = (mode == 3) ? 0 : 3; renderKeys(); }));
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        suggestionContainer = new LinearLayout(this);
        suggestionContainer.setOrientation(LinearLayout.HORIZONTAL);
        suggestionContainer.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(suggestionContainer);
        topStrip.addView(scroll);
        topStrip.addView(createIconBtn("🎙️", v -> openVoicePopup()));
        root.addView(topStrip);
        rowsContainer = new LinearLayout(this);
        rowsContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(rowsContainer);
        updateSuggestions();
        renderKeys();
        return root;
            }
        private Button createIconBtn(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text); b.setTextSize(18f); b.setBackgroundColor(Color.TRANSPARENT);
        b.setPadding(16, 0, 16, 0); b.setMinimumWidth(0); b.setMinWidth(0);
        b.setOnClickListener(listener);
        return b;
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        instance = this;
        flushVoiceText();
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        instance = this;
        flushVoiceText();
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        instance = this;
        flushVoiceText();
    }

    public static void flushVoiceText() {
        if (pendingVoiceText == null || instance == null) return;
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (pendingVoiceText != null && instance != null) {
                InputConnection ic = instance.getCurrentInputConnection();
                if (ic != null) {
                    ic.commitText(pendingVoiceText, 1);
                    pendingVoiceText = null;
                }
            }
        }, 300);
    }

    private void openVoicePopup() {
        Intent intent = new Intent(this, VoiceActivity.class);
        intent.putExtra("isBangla", mode == 0);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private void updateSuggestions() {
        if (suggestionContainer == null) return;
        suggestionContainer.removeAllViews();
        List<String> matches = new ArrayList<>();
        String[] dict = (mode == 1) ? enDict : bnDict;
        if (!currentWord.isEmpty()) {
            for (String w : dict) if (w.toLowerCase().startsWith(currentWord.toLowerCase())) matches.add(w);
        }
        if (matches.isEmpty()) for (int i = 0; i < 4; i++) matches.add(dict[i]);
        for (int i = 0; i < Math.min(matches.size(), 5); i++) {
            final String word = matches.get(i);
            TextView tv = new TextView(this);
            tv.setText(word); tv.setTextColor(Color.parseColor("#202124")); tv.setTextSize(15f); tv.setPadding(28, 12, 28, 12);
            tv.setOnClickListener(v -> {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) {
                    if (!currentWord.isEmpty()) ic.deleteSurroundingText(currentWord.length(), 0);
                    ic.commitText(word + " ", 1); currentWord = ""; updateSuggestions();
                }
            });
            suggestionContainer.addView(tv);
        }
    }

    private StateListDrawable createKeyBg(int normalColor, int pressedColor) {
        GradientDrawable n = new GradientDrawable(); n.setCornerRadius(14f); n.setColor(normalColor);
        GradientDrawable p = new GradientDrawable(); p.setCornerRadius(14f); p.setColor(pressedColor);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, p);
        s.addState(new int[]{}, n);
        return s;
    }

    private void renderKeys() {
        if (rowsContainer == null) return;
        rowsContainer.removeAllViews();
        String[][] current = (mode == 0) ? (isShifted ? bnShift : bnNormal) : (mode == 1 ? enLayout : (mode == 2 ? symLayout : emojiLayout));
        for (String[] row : current) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL); rowLayout.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.setMargins(0, 0, 0, 14); rowLayout.setLayoutParams(rowParams);
            for (String key : row) {
                Button btn = new Button(this);
                btn.setAllCaps(false); btn.setPadding(0, 0, 0, 0); btn.setMinimumWidth(0); btn.setMinWidth(0); btn.setStateListAnimator(null);
                float weight = 1f; int bgN = Color.WHITE, bgP = Color.parseColor("#CFD8DC"), txtC = Color.parseColor("#202124"); String label = key;
                if (key.equals("SHIFT")) { weight = 1.4f; bgN = isShifted ? Color.parseColor("#D2E3FC") : Color.parseColor("#DCE1E5"); label = (mode == 0) ? "কার" : "⇧"; }
                else if (key.equals("SYM")) { weight = 1.3f; bgN = Color.parseColor("#DCE1E5"); label = "?123"; }
                else if (key.equals("ABC") || key.equals("EMOJI_OFF")) { weight = 1.3f; bgN = Color.parseColor("#DCE1E5"); label = "ABC"; }
                else if (key.equals("LANG")) { weight = 1.1f; bgN = Color.parseColor("#DCE1E5"); label = "🌐"; }
                else if (key.equals("SPACE")) { weight = 4.2f; label = (mode == 0) ? "বাংলা" : "English"; txtC = Color.parseColor("#5F6368"); }
                else if (key.equals("BACK")) { weight = 1.4f; bgN = Color.parseColor("#DCE1E5"); label = "⌫"; }
                else if (key.equals("ENTER")) { weight = 1.5f; bgN = Color.parseColor("#1A73E8"); bgP = Color.parseColor("#1557B0"); txtC = Color.WHITE; label = "↵"; }
                else if (mode == 1 && isShifted) { label = key.toUpperCase(); }
                btn.setText(label); btn.setTextColor(txtC); btn.setTextSize(key.equals("SPACE") ? 13f : (mode == 3 ? 20f : 17f));
                btn.setBackground(createKeyBg(bgN, bgP));
                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(0, 122, weight);
                btnParams.setMargins(5, 0, 5, 0); btn.setLayoutParams(btnParams);
                final String actionKey = label;
                btn.setOnClickListener(v -> handleKeyPress(key, actionKey));
                rowLayout.addView(btn);
            }
            rowsContainer.addView(rowLayout);
        }
    }

    private void handleKeyPress(String rawKey, String outputLabel) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        switch (rawKey) {
            case "SHIFT": isShifted = !isShifted; renderKeys(); break;
            case "SYM": mode = 2; isShifted = false; renderKeys(); break;
            case "ABC": case "EMOJI_OFF": mode = 0; isShifted = false; renderKeys(); break;
            case "LANG": mode = (mode == 0) ? 1 : 0; isShifted = false; currentWord = ""; updateSuggestions(); renderKeys(); break;
            case "SPACE": ic.commitText(" ", 1); currentWord = ""; updateSuggestions(); break;
            case "BACK": ic.deleteSurroundingText(1, 0); if (!currentWord.isEmpty()) currentWord = currentWord.substring(0, currentWord.length() - 1); updateSuggestions(); break;
            case "ENTER": ic.commitText("\n", 1); currentWord = ""; updateSuggestions(); break;
            default: ic.commitText(outputLabel, 1); if (mode == 0 || mode == 1) { currentWord += outputLabel; updateSuggestions(); } break;
        }
    }
                                                        }
