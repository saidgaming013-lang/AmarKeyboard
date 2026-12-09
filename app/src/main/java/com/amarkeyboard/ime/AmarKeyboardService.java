package com.amarkeyboard.ime;

import android.Manifest;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class AmarKeyboardService extends InputMethodService {
    public static AmarKeyboardService instance = null;
    private int mode = 0;
    private String activeConsonant = "";
    private boolean isShifted = false;
    private boolean keepListening = false;
    private int emojiCat = 0;
    private int voiceLang = 1;
    private String currentWord = "";
    private LinearLayout mainContainer, rowsContainer, suggestionContainer, voicePanel, emojiPanel, clipPanel, clipListContainer, topStrip;
    private GridLayout emojiGrid;
    private TextView tvVoiceStatus, btnVEn, btnVBn, btnVBng;
    private SpeechRecognizer speechRecognizer;
    private final Handler voiceHandler = new Handler(Looper.getMainLooper());
    private final Handler deleteHandler = new Handler(Looper.getMainLooper());
    private boolean isDeletingContinuously = false;
    private float touchStartX = 0f;
    private final List<String> clipHistory = new ArrayList<>();
    private final List<Button> bnTopRowButtons = new ArrayList<>();
    private final List<TextView> emojiTabViews = new ArrayList<>();
    private Button btnBnJaPhala, btnBnRiKar;

    private final String[] bnVowels = {"অ","আ","ই","ঈ","উ","ঊ","এ","ঐ","ও","ঔ"};
    private final String[] bnKars = {"","া","ি","ী","ু","ূ","ে","ৈ","ো","ৌ"};
    private final String[][] bnBody = {
        {"ক","খ","গ","ঘ","ঙ","চ","ছ","জ","ঝ","ঞ"},
        {"ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ","ন"},
        {"প","ফ","ব","ভ","ম","য","র","ল","শ","ষ"},
        {"স","হ","ড়","ঢ়","য়","ৎ","JAPHALA","RIKAR","ং","BACK"},
        {"SYM","EMOJI","LANG","SPACE","CURSOR","।","ENTER"}
    };
    private final String[][] enLayout = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"SHIFT","z","x","c","v","b","n","m","BACK"},
        {"SYM","EMOJI","LANG","SPACE",".","ENTER"}
    };
    private final String[][] symLayout = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","৳","_","&","-","+","(",")","/"},
        {"*","\"","'",":",";","!","?","~","BACK"},
        {"ABC","EMOJI","LANG","SPACE",".","ENTER"}
    };
    private final String[] emojiCatIcons = {"😀","👋","🐶","🍔","⚽","✈️","💡","🇧🇩"};
    private final String[] bnDict = {
        "আমি","আমার","আমাদের","আপনি","আপনার","আপনাদের","তুমি","তোমার","তোমাদের","সে","তার","তাদের",
        "কেমন","আছেন","আছো","আছি","ভালো","খারাপ","ধন্যবাদ","স্বাগতম","ইনশাআল্লাহ","মাশাআল্লাহ","আলহামদুলিল্লাহ",
        "কি","কী","কেন","কোথায়","কখন","কিভাবে","কত","কোন","কে","কার",
        "হ্যাঁ","না","ঠিক","আছে","হবে","করব","করেছি","করছি","যাচ্ছি","আসছি","খাব","ঘুমাব",
        "বাংলাদেশ","ঢাকা","চট্টগ্রাম","সিলেট","রাজশাহী","খুলনা","বরিশাল","রংপুর","ময়মনসিংহ",
        "আজ","কাল","এখন","পরে","সকাল","দুপুর","বিকাল","সন্ধ্যা","রাত","সময়","দিন","মাস","বছর",
        "ভাই","বোন","মা","বাবা","বন্ধু","মানুষ","কাজ","কথা","বলা","লেখা","পড়া","দেখা","শোনা",
        "সুন্দর","অনেক","খুব","সব","কিছু","নতুন","পুরাতন","বড়","ছোট","সহজ","কঠিন","দরকার","প্রয়োজন"
    };
    private final String[] enDict = {
        "the","and","you","that","was","for","are","with","his","they","this","have","from","one","had",
        "hello","hi","how","good","morning","afternoon","evening","night","thank","thanks","please","welcome",
        "yes","no","okay","fine","great","nice","love","like","want","need","know","think","make","time",
        "today","tomorrow","now","later","here","there","where","when","what","why","who","which"
    };
    private List<String> getEmojisForCategory(int cat) {
        List<String> list = new ArrayList<>();
        if (cat == 0) {
            addRange(list, 0x1F600, 0x1F64F); addRange(list, 0x1F910, 0x1F92F);
            addRange(list, 0x1F970, 0x1F97A); addRange(list, 0x1FAE0, 0x1FAE8);
            addRange(list, 0x2764, 0x2764); addRange(list, 0x1F493, 0x1F49F);
        } else if (cat == 1) {
            addRange(list, 0x1F440, 0x1F487); addRange(list, 0x1F90C, 0x1F91F);
            addRange(list, 0x1F930, 0x1F93E); addRange(list, 0x1F9D1, 0x1F9DD);
            addRange(list, 0x1FAF0, 0x1FAF8);
        } else if (cat == 2) {
            addRange(list, 0x1F400, 0x1F43F); addRange(list, 0x1F980, 0x1F9AE);
            addRange(list, 0x1FAB0, 0x1FABD); addRange(list, 0x1F330, 0x1F343);
        } else if (cat == 3) {
            addRange(list, 0x1F344, 0x1F37F); addRange(list, 0x1F950, 0x1F96F);
            addRange(list, 0x1F9C0, 0x1F9CB); addRange(list, 0x1FAD0, 0x1FADB);
        } else if (cat == 4) {
            addRange(list, 0x1F380, 0x1F3CA); addRange(list, 0x1F3E0, 0x1F3F0);
            addRange(list, 0x1F940, 0x1F94F); addRange(list, 0x26BD, 0x26BE);
        } else if (cat == 5) {
            addRange(list, 0x1F680, 0x1F6C5); addRange(list, 0x1F6E0, 0x1F6EC);
            addRange(list, 0x1F6F3, 0x1F6FC); addRange(list, 0x1F300, 0x1F321);
        } else if (cat == 6) {
            addRange(list, 0x1F4A0, 0x1F53D); addRange(list, 0x1F9E0, 0x1F9FF);
            addRange(list, 0x1FA70, 0x1FAAC); addRange(list, 0x2600, 0x27BF);
        } else {
            String[] codes = {"BD","IN","PK","SA","AE","US","GB","CA","AU","JP","KR","CN","TR","MY","SG","QA","KW","OM","BH","IT","ES","FR","DE","BR","AR","RU","ID","TH","VN","PH","NP","LK","MV","AF","IR","IQ","EG","ZA","PS"};
            for (String cc : codes) {
                int f1 = Character.codePointAt(cc, 0) - 0x41 + 0x1F1E6;
                int f2 = Character.codePointAt(cc, 1) - 0x41 + 0x1F1E6;
                list.add(new String(Character.toChars(f1)) + new String(Character.toChars(f2)));
            }
        }
        return list;
    }

    private void addRange(List<String> list, int start, int end) {
        for (int cp = start; cp <= end; cp++) {
            if (Character.isDefined(cp)) list.add(new String(Character.toChars(cp)));
        }
    }

    @Override
    public View onCreateInputView() {
        instance = this;
        setupClipboardWatcher();
        mainContainer = new LinearLayout(this);
        mainContainer.setOrientation(LinearLayout.VERTICAL);
        mainContainer.setBackgroundColor(Color.parseColor("#F3ECE4"));
        mainContainer.setPadding(8, 8, 8, 18);

        topStrip = new LinearLayout(this);
        topStrip.setOrientation(LinearLayout.HORIZONTAL);
        topStrip.setGravity(Gravity.CENTER_VERTICAL);
        topStrip.setPadding(6, 2, 6, 8);
        topStrip.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 110));

        topStrip.addView(createTopIcon("⊞", v -> { mode = (mode == 2) ? 0 : 2; activeConsonant = ""; showPanel(0); }));
        topStrip.addView(createTopIcon("📋", v -> { refreshClipList(); showPanel(2); }));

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

        buildEmojiPanel();
        mainContainer.addView(emojiPanel);
        buildClipboardPanel();
        mainContainer.addView(clipPanel);
        buildVoicePanel();
        mainContainer.addView(voicePanel);

        updateSuggestions();
        showPanel(0);
        return mainContainer;
    }

    private void setupClipboardWatcher() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                if (cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                    CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                    if (t != null && t.length() > 0 && !clipHistory.contains(t.toString())) clipHistory.add(0, t.toString());
                }
                cm.addPrimaryClipChangedListener(() -> {
                    if (cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                        CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                        if (t != null && t.length() > 0) {
                            String s = t.toString();
                            clipHistory.remove(s); clipHistory.add(0, s);
                            if (clipHistory.size() > 20) clipHistory.remove(clipHistory.size() - 1);
                        }
                    }
                });
            }
        } catch (Exception ignored) {}
    }

    private void showPanel(int which) {
        keepListening = (which == 3);
        if (which != 3) stopListening();
        topStrip.setVisibility(which == 3 ? View.GONE : View.VISIBLE);
        rowsContainer.setVisibility(which == 0 ? View.VISIBLE : View.GONE);
        emojiPanel.setVisibility(which == 1 ? View.VISIBLE : View.GONE);
        clipPanel.setVisibility(which == 2 ? View.VISIBLE : View.GONE);
        voicePanel.setVisibility(which == 3 ? View.VISIBLE : View.GONE);
        mainContainer.setBackgroundColor(Color.parseColor(which == 3 ? "#F5F6F8" : "#F3ECE4"));
        if (which == 0) buildKeyboardLayout();
        if (which == 1) loadEmojiCategory(emojiCat);
    }

    private void buildEmojiPanel() {
        emojiPanel = new LinearLayout(this);
        emojiPanel.setOrientation(LinearLayout.VERTICAL); emojiPanel.setVisibility(View.GONE);
        LinearLayout catBar = new LinearLayout(this);
        catBar.setOrientation(LinearLayout.HORIZONTAL); catBar.setGravity(Gravity.CENTER); catBar.setPadding(4, 2, 4, 8);
        emojiTabViews.clear();
        for (int i = 0; i < emojiCatIcons.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(emojiCatIcons[i]); tab.setTextSize(20f); tab.setGravity(Gravity.CENTER); tab.setPadding(0, 10, 0, 10);
            tab.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tab.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); loadEmojiCategory(idx); });
            emojiTabViews.add(tab); catBar.addView(tab);
        }
        emojiPanel.addView(catBar);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 420));
        emojiGrid = new GridLayout(this); emojiGrid.setColumnCount(8);
        sv.addView(emojiGrid); emojiPanel.addView(sv);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL); bottom.setPadding(0, 10, 0, 0);
        Button btnAbc = new Button(this);
        btnAbc.setText("ABC"); btnAbc.setTextSize(17f); btnAbc.setTextColor(Color.parseColor("#3B332B"));
        btnAbc.setBackground(createPillBg(Color.parseColor("#E3D7C8")));
        btnAbc.setLayoutParams(new LinearLayout.LayoutParams(0, 115, 1.5f));
        btnAbc.setOnClickListener(v -> showPanel(0));

        Button btnSp = new Button(this);
        btnSp.setText("Space"); btnSp.setTextSize(16f); btnSp.setTextColor(Color.parseColor("#5C5146"));
        btnSp.setBackground(createPillBg(Color.WHITE));
        LinearLayout.LayoutParams spP = new LinearLayout.LayoutParams(0, 115, 3f);
        spP.setMargins(10, 0, 10, 0); btnSp.setLayoutParams(spP);
        btnSp.setOnClickListener(v -> { InputConnection ic = getCurrentInputConnection(); if (ic != null) ic.commitText(" ", 1); });

        Button btnBk = new Button(this);
        btnBk.setText("⌫"); btnBk.setTextSize(22f); btnBk.setTextColor(Color.parseColor("#3B332B"));
        btnBk.setBackground(createPillBg(Color.parseColor("#E3D7C8")));
        btnBk.setLayoutParams(new LinearLayout.LayoutParams(0, 115, 1.5f));
        setupSmartBackspace(btnBk);

        bottom.addView(btnAbc); bottom.addView(btnSp); bottom.addView(btnBk);
        emojiPanel.addView(bottom);
    }

    private void loadEmojiCategory(int catIndex) {
        emojiCat = catIndex;
        for (int i = 0; i < emojiTabViews.size(); i++) {
            emojiTabViews.get(i).setBackground(i == catIndex ? createPillBg(Color.WHITE) : null);
        }
        if (emojiGrid == null) return;
        emojiGrid.removeAllViews();
        for (String em : getEmojisForCategory(catIndex)) {
            TextView tv = new TextView(this);
            tv.setText(em); tv.setTextSize(27f); tv.setGravity(Gravity.CENTER); tv.setPadding(6, 12, 6, 12);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            tv.setLayoutParams(gp);
            tv.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(em, 1);
            });
            emojiGrid.addView(tv);
        }
    }
        private void buildClipboardPanel() {
        clipPanel = new LinearLayout(this);
        clipPanel.setOrientation(LinearLayout.VERTICAL); clipPanel.setVisibility(View.GONE);
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL); actionRow.setPadding(0, 4, 0, 12);

        actionRow.addView(createClipBtn("Select All", v -> { InputConnection ic = getCurrentInputConnection(); if (ic != null) ic.performContextMenuAction(android.R.id.selectAll); }));
        actionRow.addView(createClipBtn("Copy", v -> { InputConnection ic = getCurrentInputConnection(); if (ic != null) { ic.performContextMenuAction(android.R.id.copy); Toast.makeText(this, "কপি হয়েছে!", Toast.LENGTH_SHORT).show(); new Handler(Looper.getMainLooper()).postDelayed(this::refreshClipList, 200); } }));
        actionRow.addView(createClipBtn("Paste", v -> { InputConnection ic = getCurrentInputConnection(); if (ic != null) ic.performContextMenuAction(android.R.id.paste); }));
        actionRow.addView(createClipBtn("✕ বন্ধ", v -> showPanel(0)));
        clipPanel.addView(actionRow);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 420));
        clipListContainer = new LinearLayout(this);
        clipListContainer.setOrientation(LinearLayout.VERTICAL);
        sv.addView(clipListContainer); clipPanel.addView(sv);
    }

    private Button createClipBtn(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text); b.setAllCaps(false); b.setTextSize(14f); b.setTypeface(null, Typeface.BOLD); b.setTextColor(Color.WHITE);
        b.setBackground(createPillBg(Color.parseColor("#8C6D46")));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 100, 1f);
        p.setMargins(5, 0, 5, 0); b.setLayoutParams(p); b.setOnClickListener(l);
        return b;
    }

    private void refreshClipList() {
        if (clipListContainer == null) return;
        clipListContainer.removeAllViews();
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (t != null && t.length() > 0 && !clipHistory.contains(t.toString())) clipHistory.add(0, t.toString());
            }
        } catch (Exception ignored) {}

        if (clipHistory.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("ক্লিপবোর্ড খালি। যেকোনো লেখা কপি করলে এখানে জমা হবে।");
            empty.setTextSize(16f); empty.setTextColor(Color.parseColor("#5C5146")); empty.setGravity(Gravity.CENTER); empty.setPadding(20, 80, 20, 80);
            clipListContainer.addView(empty);
            return;
        }
        for (String item : clipHistory) {
            TextView card = new TextView(this);
            card.setText(item); card.setTextSize(16f); card.setTextColor(Color.parseColor("#3B332B")); card.setMaxLines(3); card.setPadding(28, 22, 28, 22);
            GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(24f); bg.setColor(Color.WHITE); card.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(6, 0, 6, 12); card.setLayoutParams(lp);
            card.setOnClickListener(v -> { InputConnection ic = getCurrentInputConnection(); if (ic != null) ic.commitText(item, 1); });
            clipListContainer.addView(card);
        }
    }

    private Button createTopIcon(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text); b.setTextSize(21f); b.setTextColor(Color.parseColor("#3B332B")); b.setBackgroundColor(Color.TRANSPARENT); b.setPadding(16, 0, 16, 0);
        b.setMinimumWidth(0); b.setMinWidth(0);
        b.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); listener.onClick(v); });
        return b;
    }

    private void buildVoicePanel() {
        voicePanel = new LinearLayout(this);
        voicePanel.setOrientation(LinearLayout.VERTICAL); voicePanel.setGravity(Gravity.CENTER); voicePanel.setBackgroundColor(Color.parseColor("#F5F6F8")); voicePanel.setPadding(24, 55, 24, 45); voicePanel.setVisibility(View.GONE);
        tvVoiceStatus = new TextView(this);
        tvVoiceStatus.setText("এখন বলুন..."); tvVoiceStatus.setTextSize(22f); tvVoiceStatus.setTypeface(null, Typeface.BOLD); tvVoiceStatus.setTextColor(Color.parseColor("#1F1F1F")); tvVoiceStatus.setGravity(Gravity.CENTER); tvVoiceStatus.setPadding(0, 10, 0, 50);
        voicePanel.addView(tvVoiceStatus);

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL); bottomBar.setGravity(Gravity.CENTER_VERTICAL); bottomBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 135));
        Button btnBack = new Button(this);
        btnBack.setText("←"); btnBack.setTextSize(24f); btnBack.setTextColor(Color.parseColor("#1F1F1F"));
        GradientDrawable circleWhite = new GradientDrawable(); circleWhite.setShape(GradientDrawable.OVAL); circleWhite.setColor(Color.WHITE); btnBack.setBackground(circleWhite);
        LinearLayout.LayoutParams backP = new LinearLayout.LayoutParams(120, 120); backP.setMargins(0, 0, 16, 0); btnBack.setLayoutParams(backP);
        btnBack.setOnClickListener(v -> showPanel(0));
        bottomBar.addView(btnBack);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL); pill.setGravity(Gravity.CENTER); pill.setPadding(8, 8, 8, 8);
        GradientDrawable pillBg = new GradientDrawable(); pillBg.setCornerRadius(60f); pillBg.setColor(Color.parseColor("#E0E0E0")); pill.setBackground(pillBg);
        pill.setLayoutParams(new LinearLayout.LayoutParams(0, 120, 1f));
        btnVEn = createLangPill("English", 0); btnVBn = createLangPill("বাংলা", 1); btnVBng = createLangPill("Banglish", 2);
        pill.addView(btnVEn); pill.addView(btnVBn); pill.addView(btnVBng);
        bottomBar.addView(pill);

        Button btnMicActive = new Button(this);
        btnMicActive.setText("🎙"); btnMicActive.setTextSize(22f); btnMicActive.setTextColor(Color.parseColor("#1F1F1F"));
        GradientDrawable micRing = new GradientDrawable(); micRing.setShape(GradientDrawable.OVAL); micRing.setColor(Color.WHITE); micRing.setStroke(6, Color.parseColor("#0B57D0")); btnMicActive.setBackground(micRing);
        LinearLayout.LayoutParams micP = new LinearLayout.LayoutParams(120, 120); micP.setMargins(16, 0, 0, 0); btnMicActive.setLayoutParams(micP);
        btnMicActive.setOnClickListener(v -> { keepListening = true; startVoiceRecognition(); });
        bottomBar.addView(btnMicActive);

        voicePanel.addView(bottomBar);
        updateLangPillUI();
    }

    private TextView createLangPill(String title, int langIdx) {
        TextView tv = new TextView(this);
        tv.setText(title); tv.setGravity(Gravity.CENTER); tv.setTextSize(16f); tv.setTypeface(null, Typeface.BOLD);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        tv.setOnClickListener(v -> { voiceLang = langIdx; updateLangPillUI(); keepListening = true; startVoiceRecognition(); });
        return tv;
    }

    private void updateLangPillUI() {
        TextView[] tabs = new TextView[]{btnVEn, btnVBn, btnVBng};
        for (int i = 0; i < 3; i++) {
            if (i == voiceLang) { GradientDrawable active = new GradientDrawable(); active.setCornerRadius(50f); active.setColor(Color.WHITE); tabs[i].setBackground(active); tabs[i].setTextColor(Color.BLACK); }
            else { tabs[i].setBackgroundColor(Color.TRANSPARENT); tabs[i].setTextColor(Color.parseColor("#444746")); }
        }
    }

    private void openInlineVoicePanel() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Settings > Apps > AmarKeyboard > Permissions থেকে Microphone দিন", Toast.LENGTH_LONG).show();
            return;
        }
        showPanel(3); startVoiceRecognition();
    }

    private void scheduleNextListen() {
        if (!keepListening) return;
        voiceHandler.removeCallbacksAndMessages(null);
        voiceHandler.postDelayed(() -> { if (keepListening) startVoiceRecognition(); }, 200);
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
                if (matches != null && !matches.isEmpty()) { InputConnection ic = getCurrentInputConnection(); if (ic != null) ic.commitText(matches.get(0) + " ", 1); }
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
    } private final Runnable repeatDeleteRunnable = new Runnable() {
        @Override public void run() { if (isDeletingContinuously) { deleteOneStep(false); deleteHandler.postDelayed(this, 50); } }
    };

    private void deleteOneStep(boolean deleteWholeWord) {
        InputConnection ic = getCurrentInputConnection(); if (ic == null) return;
        activeConsonant = ""; updateBanglaTopRow();
        if (deleteWholeWord) {
            CharSequence before = ic.getTextBeforeCursor(40, 0);
            if (before != null && before.length() > 0) {
                String str = before.toString(); int idx = str.trim().lastIndexOf(' ');
                ic.deleteSurroundingText(Math.max(1, (idx == -1) ? str.length() : (str.length() - idx - 1)), 0);
            }
            currentWord = "";
        } else {
            ic.deleteSurroundingText(1, 0);
            if (!currentWord.isEmpty()) currentWord = currentWord.substring(0, currentWord.length() - 1);
        }
        updateSuggestions();
    }

    private void setupSmartBackspace(Button btn) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true); v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    touchStartX = event.getX(); deleteOneStep(false); isDeletingContinuously = true; deleteHandler.postDelayed(repeatDeleteRunnable, 320); return true;
                case MotionEvent.ACTION_MOVE:
                    if (touchStartX - event.getX() > 45) { isDeletingContinuously = false; deleteHandler.removeCallbacks(repeatDeleteRunnable); deleteOneStep(true); touchStartX = event.getX(); }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false); isDeletingContinuously = false; deleteHandler.removeCallbacks(repeatDeleteRunnable); return true;
            }
            return false;
        });
    }

    private void updateSuggestions() {
        if (suggestionContainer == null) return;
        suggestionContainer.removeAllViews();
        List<String> matches = new ArrayList<>(); String[] dict = (mode == 1) ? enDict : bnDict;
        if (!currentWord.isEmpty()) for (String w : dict) if (w.toLowerCase().startsWith(currentWord.toLowerCase())) matches.add(w);
        if (matches.isEmpty()) for (int i = 0; i < 4; i++) matches.add(dict[i]);
        for (int i = 0; i < Math.min(matches.size(), 5); i++) {
            final String word = matches.get(i); TextView tv = new TextView(this);
            tv.setText(word); tv.setTextColor(Color.parseColor("#3B332B")); tv.setTextSize(18f); tv.setTypeface(null, Typeface.BOLD); tv.setPadding(28, 8, 28, 8);
            tv.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) { if (!currentWord.isEmpty()) ic.deleteSurroundingText(currentWord.length(), 0); ic.commitText(word + " ", 1); currentWord = ""; activeConsonant = ""; updateBanglaTopRow(); updateSuggestions(); }
            });
            suggestionContainer.addView(tv);
        }
    }

    private GradientDrawable createPillBg(int color) {
        GradientDrawable d = new GradientDrawable(); d.setCornerRadius(65f); d.setColor(color); return d;
    }

    private void updateBanglaTopRow() {
        if (mode != 0 || bnTopRowButtons.size() < 10) return;
        boolean hasCons = !activeConsonant.isEmpty();
        for (int i = 0; i < 10; i++) bnTopRowButtons.get(i).setText(hasCons ? (activeConsonant + bnKars[i]) : bnVowels[i]);
        if (btnBnJaPhala != null) btnBnJaPhala.setText(hasCons ? (activeConsonant + "্য") : "্য");
        if (btnBnRiKar != null) btnBnRiKar.setText(hasCons ? (activeConsonant + "ৃ") : "ৃ");
            }
        private void buildKeyboardLayout() {
        if (rowsContainer == null) return;
        rowsContainer.removeAllViews(); bnTopRowButtons.clear(); btnBnJaPhala = null; btnBnRiKar = null;
        if (mode == 0) {
            LinearLayout topRow = new LinearLayout(this); topRow.setOrientation(LinearLayout.HORIZONTAL); topRow.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams trP = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); trP.setMargins(0, 0, 0, 10); topRow.setLayoutParams(trP);
            for (int i = 0; i < 10; i++) {
                final int idx = i; Button b = createFlatKey(bnVowels[i], 1f, false);
                b.setOnTouchListener((v, ev) -> {
                    if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            if (!activeConsonant.isEmpty()) { String kar = bnKars[idx]; if (!kar.isEmpty()) { ic.commitText(kar, 1); currentWord += kar; } activeConsonant = ""; updateBanglaTopRow(); }
                            else { ic.commitText(bnVowels[idx], 1); currentWord += bnVowels[idx]; }
                            updateSuggestions();
                        }
                        return true;
                    }
                    return false;
                });
                bnTopRowButtons.add(b); topRow.addView(b);
            }
            rowsContainer.addView(topRow);
        }

        String[][] current = (mode == 0) ? bnBody : (mode == 1 ? enLayout : symLayout);
        for (String[] row : current) {
            LinearLayout rowLayout = new LinearLayout(this); rowLayout.setOrientation(LinearLayout.HORIZONTAL); rowLayout.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); rowParams.setMargins(0, 0, 0, 10); rowLayout.setLayoutParams(rowParams);
            for (String key : row) {
                float w = 1f; boolean pill = false; String label = key;
                if (key.equals("SHIFT")) { w = 1.4f; pill = true; label = "⇧"; }
                else if (key.equals("SYM")) { w = 1.4f; pill = true; label = "?১২৩"; }
                else if (key.equals("ABC")) { w = 1.4f; pill = true; label = "ABC"; }
                else if (key.equals("EMOJI")) { w = 1.1f; pill = true; label = "😊"; }
                else if (key.equals("LANG")) { w = 1.1f; pill = true; label = "🌐"; }
                else if (key.equals("SPACE")) { w = 3.6f; pill = true; label = (mode == 0) ? "বাংলা" : "English"; }
                else if (key.equals("CURSOR")) { w = 1.1f; pill = true; label = "◂▸"; }
                else if (key.equals("BACK")) { w = 1.3f; pill = true; label = "⌫"; }
                else if (key.equals("ENTER")) { w = 1.4f; pill = true; label = "↵"; }
                else if (key.equals("JAPHALA")) { label = "্য"; }
                else if (key.equals("RIKAR")) { label = "ৃ"; }
                else if (mode == 1 && isShifted) { label = key.toUpperCase(); }

                Button btn = createFlatKey(label, w, pill);
                if (key.equals("ENTER")) { btn.setBackground(createPillBg(Color.parseColor("#8C6D46"))); btn.setTextColor(Color.WHITE); }
                else if (key.equals("SPACE")) { btn.setBackground(createPillBg(Color.WHITE)); btn.setTextSize(16f); }
                if (key.equals("JAPHALA")) btnBnJaPhala = btn;
                if (key.equals("RIKAR")) btnBnRiKar = btn;

                if (key.equals("BACK")) { setupSmartBackspace(btn); }
                else {
                    final String raw = key; final String out = label;
                    btn.setOnTouchListener((v, ev) -> { if (ev.getAction() == MotionEvent.ACTION_DOWN) { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); handleKeyPress(raw, out); return true; } return false; });
                }
                rowLayout.addView(btn);
            }
            rowsContainer.addView(rowLayout);
        }
        updateBanglaTopRow();
    }

    private Button createFlatKey(String label, float weight, boolean isPill) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setPadding(0, 0, 0, 0); b.setMinimumWidth(0); b.setMinWidth(0); b.setStateListAnimator(null);
        b.setTextColor(Color.parseColor("#3B332B")); b.setTextSize(22f); b.setBackground(isPill ? createPillBg(Color.parseColor("#E3D7C8")) : null);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 118, weight); p.setMargins(3, 0, 3, 0); b.setLayoutParams(p);
        return b;
    }

    private void handleKeyPress(String raw, String out) {
        InputConnection ic = getCurrentInputConnection(); if (ic == null) return;
        switch (raw) {
            case "SHIFT": isShifted = !isShifted; buildKeyboardLayout(); break;
            case "SYM": mode = 2; activeConsonant = ""; buildKeyboardLayout(); break;
            case "ABC": mode = 0; activeConsonant = ""; buildKeyboardLayout(); break;
            case "EMOJI": showPanel(1); break;
            case "LANG": mode = (mode == 0) ? 1 : 0; activeConsonant = ""; currentWord = ""; updateSuggestions(); buildKeyboardLayout(); break;
            case "SPACE": ic.commitText(" ", 1); activeConsonant = ""; currentWord = ""; updateBanglaTopRow(); updateSuggestions(); break;
            case "ENTER": ic.commitText("\n", 1); activeConsonant = ""; currentWord = ""; updateBanglaTopRow(); updateSuggestions(); break;
            case "CURSOR": ic.commitText(" ", 1); break;
            case "JAPHALA": ic.commitText("্য", 1); currentWord += "্য"; activeConsonant = ""; updateBanglaTopRow(); updateSuggestions(); break;
            case "RIKAR": ic.commitText("ৃ", 1); currentWord += "ৃ"; activeConsonant = ""; updateBanglaTopRow(); updateSuggestions(); break;
            default:
                ic.commitText(out, 1);
                if (mode == 0) {
                    if (out.equals("ং") || out.equals("।")) { activeConsonant = ""; currentWord = ""; }
                    else { activeConsonant = out; currentWord += out; }
                    updateBanglaTopRow();
                } else if (mode == 1) { currentWord += out; }
                updateSuggestions();
                break;
        }
    }

    @Override public void onWindowHidden() { keepListening = false; isDeletingContinuously = false; stopVoice(); super.onWindowHidden(); }
    @Override public void onDestroy() { keepListening = false; isDeletingContinuously = false; stopVoice(); super.onDestroy(); }
}

    
