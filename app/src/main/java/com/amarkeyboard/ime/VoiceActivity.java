package com.amarkeyboard.ime;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;

public class VoiceActivity extends Activity {
    private SpeechRecognizer speechRecognizer;
    private TextView tvStatus;
    private TextView tvLiveText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setGravity(Gravity.CENTER);
        getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        boolean isBangla = getIntent().getBooleanExtra("isBangla", true);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(48, 44, 48, 44);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(36f);
        bg.setColor(Color.WHITE);
        bg.setStroke(3, Color.parseColor("#1A73E8"));
        box.setBackground(bg);

        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        boxParams.setMargins(60, 0, 60, 0);

        TextView micIcon = new TextView(this);
        micIcon.setText("🎙️");
        micIcon.setTextSize(38f);
        micIcon.setGravity(Gravity.CENTER);
        box.addView(micIcon);

        tvStatus = new TextView(this);
        tvStatus.setText(isBangla ? "শুনছি... কথা বলুন" : "Listening... Speak now");
        tvStatus.setTextColor(Color.parseColor("#1A73E8"));
        tvStatus.setTextSize(16f);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setPadding(0, 12, 0, 8);
        box.addView(tvStatus);

        tvLiveText = new TextView(this);
        tvLiveText.setText("...");
        tvLiveText.setTextColor(Color.parseColor("#202124"));
        tvLiveText.setTextSize(15f);
        tvLiveText.setGravity(Gravity.CENTER);
        tvLiveText.setPadding(0, 8, 0, 24);
        box.addView(tvLiveText);

        Button btnClose = new Button(this);
        btnClose.setText("✕ বাতিল");
        btnClose.setAllCaps(false);
        btnClose.setTextColor(Color.parseColor("#5F6368"));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setCornerRadius(24f);
        btnBg.setColor(Color.parseColor("#F1F3F4"));
        btnClose.setBackground(btnBg);
        btnClose.setPadding(36, 10, 36, 10);
        btnClose.setOnClickListener(v -> finish());
        box.addView(btnClose);

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setGravity(Gravity.CENTER);
        wrapper.addView(box, boxParams);
        setContentView(wrapper);

        startListening(isBangla);
    }

    private void startListening(boolean isBangla) {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {
                tvStatus.setText(isBangla ? "লেখা হচ্ছে..." : "Typing...");
            }
            @Override public void onError(int error) { finish(); }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    AmarKeyboardService.pendingVoiceText = matches.get(0) + " ";
                }
                finish();
            }
            @Override public void onPartialResults(Bundle partial) {
                ArrayList<String> list = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (list != null && !list.isEmpty()) tvLiveText.setText(list.get(0));
            }
            @Override public void onEvent(int eventType, Bundle params) {}
        });

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, isBangla ? "bn-BD" : "en-US");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechRecognizer.startListening(intent);
    }

    @Override
    protected void onDestroy() {
        if (speechRecognizer != null) speechRecognizer.destroy();
        super.onDestroy();
    }
          }
