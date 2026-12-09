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
    private int mode = 0; // 0=Bn, 1=En, 2=Sym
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
            addRange(list, 0x1F600, 0x1F64F);
            addRange(list, 0x1F910, 0x1F92F);
            addRange(list, 0x1F970, 0x1F97A);
            addRange(list, 0x1FAE0, 0x1FAE8);
            addRange(list, 0x2764, 0x2764);
            addRange(list, 0x1F493, 0x1F49F);
            addRange(list, 0x1F9E1, 0x1F9E1);
            addRange(list, 0x1FA75, 0x1FA77);
        } else if (cat == 1) {
            addRange(list, 0x1F440, 0x1F487);
            addRange(list, 0x1F90C, 0x1F90F);
            addRange(list, 0x1F918, 0x1F91F);
            addRange(list, 0x1F930, 0x1F93E);
            addRange(list, 0x1F9B5, 0x1F9B9);
            addRange(list, 0x1F9D1, 0x1F9DD);
            addRange(list, 0x1FAF0, 0x1FAF8);
        } else if (cat == 2) {
            addRange(list, 0x1F400, 0x1F43F);
            addRange(list, 0x1F980, 0x1F9AE);
            addRange(list, 0x1FAB0, 0x1FABD);
            addRange(list, 0x1F330, 0x1F343);
        } else if (cat == 3) {
            addRange(list, 0x1F344, 0x1F37F);
            addRange(list, 0x1F950, 0x1F96F);
            addRange(list, 0x1F9C0, 0x1F9CB);
            addRange(list, 0x1FAD0, 0x1FADB);
        } else if (cat == 4) {
            addRange(list, 0x1F380, 0x1F3C4);
            addRange(list, 0x1F3C6, 0x1F3CA);
            addRange(list, 0x1F3E0, 0x1F3F0);
            addRange(list, 0x1F940, 0x1F94F);
            addRange(list, 0x26BD, 0x26BE);
        } else if (cat == 5) {
            addRange(list, 0x1F680, 0x1F6C5);
            addRange(list, 0x1F6E0, 0x1F6EC);
            addRange(list, 0x1F6F3, 0x1F6FC);
            addRange(list, 0x1F300, 0x1F321);
        } else if (cat == 6) {
            addRange(list, 0x1F4A0, 0x1F53D);
            addRange(list, 0x1F550, 0x1F567);
            addRange(list, 0x1F9E0, 0x1F9FF);
            addRange(list, 0x1FA70, 0x1FA88);
            addRange(list, 0x1FA90, 0x1FAAC);
            addRange(list, 0x2600, 0x26FF);
            addRange(list, 0x2700, 0x27BF);
        } else {
            String[] codes = {
                "BD","IN","PK","SA","AE","US","GB","CA","AU","JP","KR","CN","TR","MY","SG","QA","KW","OM","BH","IT",
                "ES","FR","DE","BR","AR","RU","ID","TH","VN","PH","NP","LK","MV","AF","IR","IQ","EG","ZA","NG","KE",
                "SE","NO","DK","FI","NL","BE","CH","AT","PL","PT","GR","IE","NZ","MX","CO","CL","PE","MA","PS","TR"
            };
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
                            clipHistory.remove(s);
                            clipHistory.add(0, s);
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
        emojiPanel.setOrientation(LinearLayout.VERTICAL);
        emojiPanel.setVisibility(View.GONE);

        LinearLayout catBar = new LinearLayout(this);
        catBar.setOrientation(LinearLayout.HORIZONTAL);
        catBar.setGravity(Gravity.CENTER);
        catBar.setPadding(4, 2, 4, 8);
        emojiTabViews.clear();
        for (int i = 0; i < emojiCatIcons.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(emojiCatIcons[i]); tab.setTextSize(20f); tab.setGravity(Gravity.CENTER); tab.setPadding(0, 10, 0, 10);
            tab.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tab.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                loadEmojiCategory(idx);
            });
            emojiTabViews.add(tab);
            catBar.addView(tab);
        }
        emojiPanel.addView(catBar);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 420));
        emojiGrid = new GridLayout(this);
        emojiGrid.setColumnCount(8);
        sv.addView(emojiGrid);
        emojiPanel.addView(sv);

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
            tv.setText(em);
            tv.setTextSize(27f);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(6, 12, 6, 12);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0;
            gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            tv.setLayoutParams(gp);
            tv.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(em, 1);
            });
            emojiGrid.addView(tv);
        }
    }
    
