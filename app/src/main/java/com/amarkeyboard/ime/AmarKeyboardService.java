    private final Runnable repeatDeleteRunnable = new Runnable() {
        @Override public void run() {
            if (isDeletingContinuously) { deleteOneStep(false); deleteHandler.postDelayed(this, 50); }
        }
    };

    private void deleteOneStep(boolean deleteWholeWord) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        activeConsonant = "";
        updateBanglaTopRow();
        if (deleteWholeWord) {
            CharSequence before = ic.getTextBeforeCursor(40, 0);
            if (before != null && before.length() > 0) {
                String str = before.toString();
                int idx = str.trim().lastIndexOf(' ');
                int count = (idx == -1) ? str.length() : (str.length() - idx - 1);
                ic.deleteSurroundingText(Math.max(1, count), 0);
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
                    v.setPressed(true);
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    touchStartX = event.getX(); deleteOneStep(false);
                    isDeletingContinuously = true; deleteHandler.postDelayed(repeatDeleteRunnable, 320);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (touchStartX - event.getX() > 45) {
                        isDeletingContinuously = false; deleteHandler.removeCallbacks(repeatDeleteRunnable);
                        deleteOneStep(true); touchStartX = event.getX();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false); isDeletingContinuously = false;
                    deleteHandler.removeCallbacks(repeatDeleteRunnable);
                    return true;
            }
            return false;
        });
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
            tv.setText(word); tv.setTextColor(Color.parseColor("#3B332B")); tv.setTextSize(18f);
            tv.setTypeface(null, Typeface.BOLD); tv.setPadding(28, 8, 28, 8);
            tv.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) {
                    if (!currentWord.isEmpty()) ic.deleteSurroundingText(currentWord.length(), 0);
                    ic.commitText(word + " ", 1);
                    currentWord = ""; activeConsonant = "";
                    updateBanglaTopRow(); updateSuggestions();
                }
            });
            suggestionContainer.addView(tv);
        }
    }

    private GradientDrawable createPillBg(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(65f);
        d.setColor(color);
        return d;
    }

    private void updateBanglaTopRow() {
        if (mode != 0 || bnTopRowButtons.size() < 10) return;
        boolean hasCons = !activeConsonant.isEmpty();
        for (int i = 0; i < 10; i++) {
            bnTopRowButtons.get(i).setText(hasCons ? (activeConsonant + bnKars[i]) : bnVowels[i]);
        }
        if (btnBnJaPhala != null) btnBnJaPhala.setText(hasCons ? (activeConsonant + "্য") : "্য");
        if (btnBnRiKar != null) btnBnRiKar.setText(hasCons ? (activeConsonant + "ৃ") : "ৃ");
    }
    private void buildKeyboardLayout() {
        if (rowsContainer == null) return;
        rowsContainer.removeAllViews();
        bnTopRowButtons.clear();
        btnBnJaPhala = null; btnBnRiKar = null;

        if (mode == 0) {
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL); topRow.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams trP = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            trP.setMargins(0, 0, 0, 10); topRow.setLayoutParams(trP);
            for (int i = 0; i < 10; i++) {
                final int idx = i;
                Button b = createFlatKey(bnVowels[i], 1f, false);
                b.setOnTouchListener((v, ev) -> {
                    if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            if (!activeConsonant.isEmpty()) {
                                String kar = bnKars[idx];
                                if (!kar.isEmpty()) { ic.commitText(kar, 1); currentWord += kar; }
                                activeConsonant = ""; updateBanglaTopRow();
                            } else {
                                ic.commitText(bnVowels[idx], 1); currentWord += bnVowels[idx];
                            }
                            updateSuggestions();
                        }
                        return true;
                    }
                    return false;
                });
                bnTopRowButtons.add(b);
                topRow.addView(b);
            }
            rowsContainer.addView(topRow);
        }

        String[][] current = (mode == 0) ? bnBody : (mode == 1 ? enLayout : symLayout);
        for (String[] row : current) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL); rowLayout.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.setMargins(0, 0, 0, 10); rowLayout.setLayoutParams(rowParams);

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
                if (key.equals("ENTER")) {
                    btn.setBackground(createPillBg(Color.parseColor("#8C6D46")));
                    btn.setTextColor(Color.WHITE);
                } else if (key.equals("SPACE")) {
                    btn.setBackground(createPillBg(Color.WHITE));
                    btn.setTextSize(16f);
                }
                if (key.equals("JAPHALA")) btnBnJaPhala = btn;
                if (key.equals("RIKAR")) btnBnRiKar = btn;

                if (key.equals("BACK")) {
                    setupSmartBackspace(btn);
                } else {
                    final String raw = key; final String out = label;
                    btn.setOnTouchListener((v, ev) -> {
                        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                            handleKeyPress(raw, out);
                            return true;
                        }
                        return false;
                    });
                }
                rowLayout.addView(btn);
            }
            rowsContainer.addView(rowLayout);
        }
        updateBanglaTopRow();
             }
                                    private Button createFlatKey(String label, float weight, boolean isPill) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setPadding(0, 0, 0, 0);
        b.setMinimumWidth(0); b.setMinWidth(0); b.setStateListAnimator(null);
        b.setTextColor(Color.parseColor("#3B332B"));
        b.setTextSize(22f);
        b.setBackground(isPill ? createPillBg(Color.parseColor("#E3D7C8")) : null);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 118, weight);
        p.setMargins(3, 0, 3, 0); b.setLayoutParams(p);
        return b;
    }

    private void handleKeyPress(String raw, String out) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        switch (raw) {
            case "SHIFT": isShifted = !isShifted; buildKeyboardLayout(); break;
            case "SYM": mode = 2; activeConsonant = ""; buildKeyboardLayout(); break;
            case "ABC": mode = 0; activeConsonant = ""; buildKeyboardLayout(); break;
            case "EMOJI": showPanel(1); break;
            case "LANG": mode = (mode == 0) ? 1 : 0; activeConsonant = ""; currentWord = ""; updateSuggestions(); buildKeyboardLayout(); break;
            case "SPACE": ic.commitText(" ", 1); activeConsonant = ""; currentWord = ""; updateBanglaTopRow(); updateSuggestions(); break;
            case "ENTER": ic.commitText("\n", 1); activeConsonant = ""; currentWord = ""; updateBanglaTopRow(); updateSuggestions(); break;
            case "CURSOR": ic.commitText(" ", 1); break;
            case "JAPHALA":
                ic.commitText("্য", 1); currentWord += "্য"; activeConsonant = ""; updateBanglaTopRow(); updateSuggestions(); break;
            case "RIKAR":
                ic.commitText("ৃ", 1); currentWord += "ৃ"; activeConsonant = ""; updateBanglaTopRow(); updateSuggestions(); break;
            default:
                ic.commitText(out, 1);
                if (mode == 0) {
                    if (out.equals("ং") || out.equals("।")) { activeConsonant = ""; currentWord = ""; }
                    else { activeConsonant = out; currentWord += out; }
                    updateBanglaTopRow();
                } else if (mode == 1) {
                    currentWord += out;
                }
                updateSuggestions();
                break;
        }
    }

    @Override
    public void onWindowHidden() {
        keepListening = false; isDeletingContinuously = false; stopListening();
        super.onWindowHidden();
    }

    @Override
    public void onDestroy() {
        keepListening = false; isDeletingContinuously = false; stopListening();
        super.onDestroy();
    }
}
