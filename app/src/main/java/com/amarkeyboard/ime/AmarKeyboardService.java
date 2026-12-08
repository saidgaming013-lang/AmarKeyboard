package com.amarkeyboard.ime;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

public class AmarKeyboardService extends InputMethodService {

    private boolean isBangla = true;
    private boolean isShifted = false;
    private boolean isListening = false;
    private LinearLayout rowsContainer;
    private TextView tvMode;
    private Button btnVoice;
    private SpeechRecognizer speechRecognizer;

    private final String[][] bnNormal = {
        {"অ","আ","ই","ঈ","উ","ঊ","এ","ঐ","ও","ঔ"},
        {"ক","খ","গ","ঘ","ঙ","চ","ছ","জ","ঝ","ঞ"},
        {"ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ","ন"},
        {"প","ফ","ব","ভ","ম","য","র","ল","শ","ষ","স","হ"},
        {"SHIFT","LANG","SPACE","BACK","ENTER"}
    };

    private final String[][] bnShift = {
        {"া","ি","ী","ু","ূ","ৃ","ে","ৈ","ো","ৌ"},
        {"ং","ঃ","ঁ","্য","্র","্","।","?","!","৳"},
        {"০","১","২","৩","৪","৫","৬","৭","৮","৯"},
        {"প","ফ","ব","ভ","ম","য","র","ল","শ","ষ","স","হ"},
        {"SHIFT","LANG","SPACE","BACK","ENTER"}
    };

    private final String[][] enLayout = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"z","x","c","v","b","n","m"},
        {"SHIFT","LANG","SPACE","BACK","ENTER"}
    };

    @Override
    public View onCreateInputView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#E8EAED"));
        root.setPadding(12, 12, 12, 24);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(12, 0, 8, 10);

        tvMode = new TextView(this);
        tvMode.setTextColor(Color.parseColor("#5F6368"));
        tvMode.setTextSize(13f);
        LinearLayout.LayoutParams tvParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvMode.setLayoutParams(tvParams);
        topBar.addView(tvMode);

        btnVoice = new Button(this);
        btnVoice.setText("🎙️ বলুন");
        btnVoice.setAllCaps(false);
        btnVoice.setTextSize(13f);
        btnVoice.setTextColor(Color.WHITE);
        GradientDrawable micBg = new GradientDrawable();
        micBg.setCornerRadius(20f);
        micBg.setColor(Color.parseColor("#1A73E8"));
        btnVoice.setBackground(micBg);
        btnVoice.setPadding(24, 6, 24, 6);
        btnVoice.setOnClickListener(v -> toggleVoiceTyping());
        topBar.addView(btnVoice);

        root.addView(topBar);

        rowsContainer = new LinearLayout(this);
        rowsContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(rowsContainer);

        setupSpeechRecognizer();
        renderKeys();
        return root;
    }

    private void setupSpeechRecognizer() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {
                isListening = true;
                btnVoice.setText("🔴 শুনছি...");
            }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {
                isListening = false;
                btnVoice.setText("🎙️ বলুন");
            }
            @Override public void onError(int error) {
                isListening = false;
                btnVoice.setText("🎙️ বলুন");
            }
            @Override public void onResults(Bundle results) {
                isListening = false;
                btnVoice.setText("🎙️ বলুন");
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        ic.commitText(matches.get(0) + " ", 1);
                    }
                }
            }
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void toggleVoiceTyping() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Settings > Apps > AmarKeyboard > Permissions থেকে Microphone অনুমতি দিন", Toast.LENGTH_LONG).show();
            return;
        }
        if (isListening) {
            speechRecognizer.stopListening();
            isListening = false;
            btnVoice.setText("🎙️ বলুন");
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, isBangla ? "bn-BD" : "en-US");
        speechRecognizer.startListening(intent);
    }

    private void renderKeys() {
        if (rowsContainer == null) return;
        rowsContainer.removeAllViews();
        tvMode.setText(isBangla
                ? (isShifted ? "AmarKeyboard • বাংলা (কার/চিহ্ন)" : "AmarKeyboard • বাংলা")
                : (isShifted ? "AmarKeyboard • English (CAPS)" : "AmarKeyboard • English"));

        String[][] current = isBangla ? (isShifted ? bnShift : bnNormal) : enLayout;

        for (String[] row : current) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.setMargins(0, 0, 0, 12);
            rowLayout.setLayoutParams(rowParams);

            for (String key : row) {
                Button btn = new Button(this);
                btn.setAllCaps(false);
                btn.setPadding(0, 0, 0, 0);
                btn.setMinimumWidth(0);
                btn.setMinWidth(0);

                float weight = 1f;
                int bgColor = Color.WHITE;
                int textColor = Color.parseColor("#202124");
                String label = key;

                if (key.equals("SHIFT")) {
                    weight = 1.5f;
                    bgColor = Color.parseColor("#DADCE0");
                    label = isBangla ? "কার" : "⇧";
                } else if (key.equals("LANG")) {
                    weight = 1.2f;
                    bgColor = Color.parseColor("#DADCE0");
                    label = "🌐";
                } else if (key.equals("SPACE")) {
                    weight = 3.2f;
                    label = isBangla ? "বাংলা" : "English";
                    textColor = Color.parseColor("#5F6368");
                } else if (key.equals("BACK")) {
                    weight = 1.5f;
                    bgColor = Color.parseColor("#DADCE0");
                    label = "⌫";
                } else if (key.equals("ENTER")) {
                    weight = 1.5f;
                    bgColor = Color.parseColor("#1A73E8");
                    textColor = Color.WHITE;
                    label = "↵";
                } else if (!isBangla && isShifted) {
                    label = key.toUpperCase();
                }

                btn.setText(label);
                btn.setTextColor(textColor);
                btn.setTextSize(key.equals("SPACE") ? 13f : 16f);

                GradientDrawable shape = new GradientDrawable();
                shape.setCornerRadius(16f);
                shape.setColor(bgColor);
                btn.setBackground(shape);

                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                        0, 115, weight);
                btnParams.setMargins(4, 0, 4, 0);
                btn.setLayoutParams(btnParams);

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
            case "SHIFT":
                isShifted = !isShifted;
                renderKeys();
                break;
            case "LANG":
                isBangla = !isBangla;
                isShifted = false;
                renderKeys();
                break;
            case "SPACE":
                ic.commitText(" ", 1);
                break;
            case "BACK":
                ic.deleteSurroundingText(1, 0);
                break;
            case "ENTER":
                ic.commitText("\n", 1);
                break;
            default:
                ic.commitText(outputLabel, 1);
                break;
        }
    }

                        
