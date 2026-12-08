package com.amarkeyboard.ime;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class AmarKeyboardService extends InputMethodService {
    public static String pendingVoiceText = null;
    public static AmarKeyboardService instance = null;
    private int mode = 0;
    private boolean isShifted = false;
    private boolean keepListening = false;
    private int voiceLang = 1;
    private String currentWord = "";
    private LinearLayout mainContainer, rowsContainer, suggestionContainer, voicePanel, topStrip;
    private TextView tvVoiceStatus, btnVEn, btnVBn, btnVBng;
    private SpeechRecognizer speechRecognizer;
    private final Handler voiceHandler = new Handler(Looper.getMainLooper());

    private final String[][] bnNormal = {
        {"অ","আ","ই","ঈ","উ","ঊ","এ","ঐ","ও","ঔ"},
        {"ক","খ","গ","ঘ","ঙ","চ","ছ","জ","ঝ","ঞ"},
        {"ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ","ন"},
        {"SHIFT","প","ফ","ব","ভ","ম","য","র","ল","শ","ষ","স","হ","BACK"},
        {"SYM","EMOJI","LANG","SPACE","।","ENTER"}
    };
    private final String[] bnNums = {"১","২","৩","৪","৫","৬","৭","৮","৯","০"};
    private final String[][] bnShift = {
        {"া","ি","ী","ু","ূ","ৃ","ে","ৈ","ো","ৌ"},
        {"ং","ঃ","ঁ","্য","্র","্","ৎ","ক্ষ","জ্ঞ","৳"},
        {"১","২","৩","৪","৫","৬","৭","৮","৯","০"},
        {"SHIFT","!","?","\"","'","-","(",")",":",";","/","BACK"},
        {"SYM","EMOJI","LANG","SPACE","।","ENTER"}
    };
    private final String[][] enLayout = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"SHIFT","z","x","c","v","b","n","m","BACK"},
        {"SYM","EMOJI","LANG","SPACE",".","ENTER"}
    };
    private final String[] enNums = {"1","2","3","4","5","6","7","8","9","0"};
    private final String[][] symLayout = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","৳","_","&","-","+","(",")","/"},
        {"*","\"","'",":",";","!","?","~","BACK"},
        {"ABC","EMOJI","LANG","SPACE",".","ENTER"}
    };
    private final String[][] emojiLayout = {
        {"😀","😂","🥰","😍","😎","😢","😭","😡","👍","🙏"},
        {"❤️","💔","🔥","✨","🎉","👏","🤝","💯","🌹","🇧🇩"},
        {"😊","🤔","😴","🤣","🥳","😇","🤩","😱","👌","✌️"},
        {"ABC","EMOJI","SPACE","BACK","ENTER"}
    };
    private final String[] bnDict = {"আমি","আমার","আমাদের","আপনি","আপনার","কেমন","আছেন","ভালো","আছি","ধন্যবাদ","তুমি","তোমার","কি","করছো","হ্যাঁ","না","ঠিক","আছে","বাংলাদেশ","ঢাকা"};
    private final String[] enDict = {"the","and","you","that","was","for","are","with","hello","how","good","morning","night","thank","please","yes","okay"};

    @Override
    public View onCreateInputView() {
        instance = this;
        mainContainer = new LinearLayout(this);
        mainContainer.setOrientation(LinearLayout.VERTICAL);
        mainContainer.setBackgroundColor(Color.parseColor("#EDF0F4"));
        mainContainer.setPadding(10, 10, 10, 22);

        topStrip = new LinearLayout(this);
        topStrip.setOrientation(LinearLayout.HORIZONTAL);
        topStrip.setGravity(Gravity.CENTER_VERTICAL);
        topStrip.setPadding(8, 4, 8, 10);
        topStrip.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 115));
        topStrip.addView(createTopIcon("⊞", v -> { mode = (mode == 2) ? 0 : 2; showKeyboardMode(); }));

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        suggestionContainer = new LinearLayout(this);
        suggestionContainer.setOrientation(LinearLayout.HORIZONTAL);
        suggestionContainer.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(suggestionContainer);
        topStrip.addView(scroll);

        topStrip.addView(createTopIcon("🎙", v -> openInlineVoicePanel()));
        mainContainer.addView(topStrip);

        rowsContainer = new LinearLayout(this);
        rowsContainer.setOrientation(LinearLayout.VERTICAL);
        mainContainer.addView(rowsContainer);

        buildVoicePanel();
        mainContainer.addView(voicePanel);
        updateSuggestions();
        showKeyboardMode();
        return mainContainer;
    }
    private void buildVoicePanel() {
        voicePanel = new LinearLayout(this);
        voicePanel.setOrientation(LinearLayout.VERTICAL);
        voicePanel.setGravity(Gravity.CENTER);
        voicePanel.setBackgroundColor(Color.parseColor("#F5F6F8"));
        voicePanel.setPadding(24, 55, 24, 45);
        voicePanel.setVisibility(View.GONE);

        tvVoiceStatus = new TextView(this);
        tvVoiceStatus.setText("এখন বলুন...");
        tvVoiceStatus.setTextSize(22f);
        tvVoiceStatus.setTypeface(null, Typeface.BOLD);
        tvVoiceStatus.setTextColor(Color.parseColor("#1F1F1F"));
        tvVoiceStatus.setGravity(Gravity.CENTER);
        tvVoiceStatus.setPadding(0, 10, 0, 50);
        voicePanel.addView(tvVoiceStatus);

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 135));

        Button btnBack = new Button(this);
        btnBack.setText("←"); btnBack.setTextSize(24f); btnBack.setTextColor(Color.parseColor("#1F1F1F"));
        GradientDrawable circleWhite = new GradientDrawable();
        circleWhite.setShape(GradientDrawable.OVAL); circleWhite.setColor(Color.WHITE);
        btnBack.setBackground(circleWhite);
        LinearLayout.LayoutParams backP = new LinearLayout.LayoutParams(120, 120);
        backP.setMargins(0, 0, 16, 0);
        btnBack.setLayoutParams(backP);
        btnBack.setOnClickListener(v -> { keepListening = false; stopListening(); showKeyboardMode(); });
        bottomBar.addView(btnBack);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(8, 8, 8, 8);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(60f); pillBg.setColor(Color.parseColor("#E0E0E0"));
        pill.setBackground(pillBg);
        pill.setLayoutParams(new LinearLayout.LayoutParams(0, 120, 1f));

        btnVEn = createLangPill("English", 0);
        btnVBn = createLangPill("বাংলা", 1);
        btnVBng = createLangPill("Banglish", 2);
        pill.addView(btnVEn); pill.addView(btnVBn); pill.addView(btnVBng);
        bottomBar.addView(pill);

        Button btnMicActive = new Button(this);
        btnMicActive.setText("🎙"); btnMicActive.setTextSize(22f); btnMicActive.setTextColor(Color.parseColor("#1F1F1F"));
        GradientDrawable micRing = new GradientDrawable();
        micRing.setShape(GradientDrawable.OVAL); micRing.setColor(Color.WHITE);
        micRing.setStroke(6, Color.parseColor("#0B57D0"));
        btnMicActive.setBackground(micRing);
        LinearLayout.LayoutParams micP = new LinearLayout.LayoutParams(120, 120);
        micP.setMargins(16, 0, 0, 0);
        btnMicActive.setLayoutParams(micP);
        btnMicActive.setOnClickListener(v -> { keepListening = true; startVoiceRecognition(); });
        bottomBar.addView(btnMicActive);

        voicePanel.addView(bottomBar);
        updateLangPillUI();
    }

    private TextView createLangPill(String title, int langIdx) {
        TextView tv = new TextView(this);
        tv.setText(title); tv.setGravity(Gravity.CENTER); tv.setTextSize(16f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        tv.setOnClickListener(v -> { voiceLang = langIdx; updateLangPillUI(); keepListening = true; startVoiceRecognition(); });
        return tv;
    }

    private void updateLangPillUI() {
        TextView[] tabs = {btnVEn, btnVBn, btnVBng};
        for (int i = 0; i < 3; i++) {
            if (i == voiceLang) {
                GradientDrawable active = new GradientDrawable();
                active.setCornerRadius(50f); active.setColor(Color.WHITE);
                tabs[i].setBackground(active); tabs[i].setTextColor(Color.BLACK);
            } else {
                tabs[i].setBackgroundColor(Color.TRANSPARENT); tabs[i].setTextColor(Color.parseColor("#444746"));
            }
        }
    }

    private void showKeyboardMode() {
        keepListening = false;
        if (voicePanel != null) voicePanel.setVisibility(View.GONE);
        if (topStrip != null) topStrip.setVisibility(View.VISIBLE);
        if (rowsContainer != null) rowsContainer.setVisibility(View.VISIBLE);
        mainContainer.setBackgroundColor(Color.parseColor("#EDF0F4"));
        renderKeys();
    }

    private void openInlineVoicePanel() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Settings > Apps > AmarKeyboard > Permissions থেকে Microphone দিন", Toast.LENGTH_LONG).show();
            return;
        }
        topStrip.setVisibility(View.GONE);
        rowsContainer.setVisibility(View.GONE);
        voicePanel.setVisibility(View.VISIBLE);
        mainContainer.setBackgroundColor(Color.parseColor("#F5F6F8"));
        keepListening = true;
        startVoiceRecognition();
    }
        
    private Button createTopIcon(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text); b.setTextSize(22f); b.setTextColor(Color.parseColor("#1F1F1F"));
        b.setBackgroundColor(Color.TRANSPARENT); b.setPadding(20, 0, 20, 0);
        b.setMinimumWidth(0); b.setMinWidth(0); b.setOnClickListener(listener);
        return b;
    }
        private void scheduleNextListen() {
        if (!keepListening) return;
        voiceHandler.removeCallbacksAndMessages(null);
        voiceHandler.postDelayed(() -> {
            if (keepListening) startVoiceRecognition();
        }, 250);
    }

    private void startVoiceRecognition() {
        stopListening();
        if (!keepListening) return;
        tvVoiceStatus.setText(voiceLang == 1 ? "এখন বলুন..." : (voiceLang == 2 ? "Banglish বলুন..." : "Speak now..."));
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onError(int error) { scheduleNextListen(); }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(matches.get(0) + " ", 1);
                }
                scheduleNextListen();
            }
            @Override public void onPartialResults(Bundle partial) {
                ArrayList<String> list = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (list != null && !list.isEmpty()) tvVoiceStatus.setText(list.get(0));
            }
            @Override public void onEvent(int eventType, Bundle params) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLang == 1 ? "bn-BD" : "en-US");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechRecognizer.startListening(intent);
    }

    private void stopListening() {
        voiceHandler.removeCallbacksAndMessages(null);
        if (speechRecognizer != null) {
            try { speechRecognizer.destroy(); } catch (Exception ignored) {}
            speechRecognizer = null;
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        instance = this;
        if (pendingVoiceText != null) {
            voiceHandler.postDelayed(() -> {
                if (pendingVoiceText != null && instance != null) {
                    InputConnection ic = instance.getCurrentInputConnection();
                    if (ic != null) { ic.commitText(pendingVoiceText, 1); pendingVoiceText = null; }
                }
            }, 300);
        }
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
            tv.setText(word); tv.setTextColor(Color.parseColor("#1F1F1F")); tv.setTextSize(18f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setPadding(28, 10, 28, 10);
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

    private StateListDrawable createGboardPillBg(int normalColor, int pressedColor) {
        GradientDrawable n = new GradientDrawable(); n.setCornerRadius(65f); n.setColor(normalColor);
        GradientDrawable p = new GradientDrawable(); p.setCornerRadius(65f); p.setColor(pressedColor);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, p);
        s.addState(new int[]{}, n);
        return s;
    }

    private void renderKeys() {
        if (rowsContainer == null) return;
        rowsContainer.removeAllViews();
        String[][] current = (mode == 0) ? (isShifted ? bnShift : bnNormal) : (mode == 1 ? enLayout : (mode == 2 ? symLayout : emojiLayout));
        for (int r = 0; r < current.length; r++) {
            String[] row = current[r];
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL); rowLayout.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.setMargins(0, 0, 0, 14); rowLayout.setLayoutParams(rowParams);
            for (int c = 0; c < row.length; c++) {
                String key = row[c];
                Button btn = new Button(this);
                btn.setAllCaps(false); btn.setPadding(0, 0, 0, 0); btn.setMinimumWidth(0); btn.setMinWidth(0); btn.setStateListAnimator(null);
                float weight = 1f; int bgN = Color.WHITE, bgP = Color.parseColor("#D3D8DF"), txtC = Color.parseColor("#1F1F1F");
                String label = key;
                if (key.equals("SHIFT")) { weight = 1.45f; bgN = isShifted ? Color.parseColor("#D3E3FD") : Color.parseColor("#DCE0E5"); label = (mode == 0) ? "কার" : "⇧"; }
                else if (key.equals("SYM")) { weight = 1.4f; bgN = Color.parseColor("#DCE0E5"); label = "?123"; }
                else if (key.equals("ABC")) { weight = 1.4f; bgN = Color.parseColor("#DCE0E5"); label = "ABC"; }
                else if (key.equals("EMOJI")) { weight = 1.15f; bgN = Color.parseColor("#DCE0E5"); label = "😊"; }
                else if (key.equals("LANG")) { weight = 1.15f; bgN = Color.parseColor("#DCE0E5"); label = "🌐"; }
                else if (key.equals("SPACE")) { weight = 4.1f; label = (mode == 0) ? "বাংলা" : "G"; txtC = Color.parseColor("#0B57D0"); }
                else if (key.equals("BACK")) { weight = 1.45f; bgN = Color.parseColor("#DCE0E5"); label = "⌫"; }
                else if (key.equals("ENTER")) { weight = 1.55f; bgN = Color.parseColor("#0B57D0"); bgP = Color.parseColor("#0842A0"); txtC = Color.WHITE; label = "↵"; }
                else if (mode == 1 && isShifted) { label = key.toUpperCase(); }
                if (r == 0 && (mode == 0 || mode == 1) && c < 10) {
                    String hint = (mode == 0) ? bnNums[c] : enNums[c];
                    SpannableString ss = new SpannableString(hint + "\n" + label);
                    ss.setSpan(new RelativeSizeSpan(0.55f), 0, hint.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    ss.setSpan(new ForegroundColorSpan(Color.parseColor("#5F6368")), 0, hint.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    btn.setText(ss); btn.setLineSpacing(0f, 0.85f);
                } else { btn.setText(label); }
                btn.setTextColor(txtC);
                btn.setTypeface(null, key.equals("SPACE") && mode == 1 ? Typeface.BOLD : Typeface.NORMAL);
                btn.setTextSize(key.equals("SPACE") ? (mode == 1 ? 22f : 16f) : (mode == 3 ? 24f : 22f));
                btn.setBackground(createGboardPillBg(bgN, bgP));
                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(0, 134, weight);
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
            case "ABC": mode = 0; isShifted = false; renderKeys(); break;
            case "EMOJI": mode = (mode == 3) ? 0 : 3; renderKeys(); break;
            case "LANG": mode = (mode == 0) ? 1 : 0; isShifted = false; currentWord = ""; updateSuggestions(); renderKeys(); break;
            case "SPACE": ic.commitText(" ", 1); currentWord = ""; updateSuggestions(); break;
            case "BACK": ic.deleteSurroundingText(1, 0); if (!currentWord.isEmpty()) currentWord = currentWord.substring(0, currentWord.length() - 1); updateSuggestions(); break;
            case "ENTER": ic.commitText("\n", 1); currentWord = ""; updateSuggestions(); break;
            default: ic.commitText(outputLabel, 1); if (mode == 0 || mode == 1) { currentWord += outputLabel; updateSuggestions(); } break;
        }
    }

    @Override
    public void onWindowHidden() {
        keepListening = false;
        stopListening();
        super.onWindowHidden();
    }

    @Override
    public void onDestroy() {
        keepListening = false;
        stopListening();
        super.onDestroy();
    }
                                }
