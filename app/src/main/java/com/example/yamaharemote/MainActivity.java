package com.example.yamaharemote;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String RECEIVER_IP = "192.168.1.69";
    private static final String API_BASE = "http://" + RECEIVER_IP + "/YamahaExtendedControl/v1/main/";
    private static final String SETUP_URL = "http://" + RECEIVER_IP + "/setup/";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView statusText;
    private TextView powerStateBadge;
    private TextView volumeText;
    private TextView soundProgramText;
    private Button muteBtn;
    private VolumeGaugeView volumeGauge;
    private WebView webView;
    private ScrollView remoteScrollView;
    private TextView tabRemoteBtn;
    private TextView tabSetupBtn;

    private final Map<String, Button> inputButtons = new HashMap<>();

    private boolean isPowerOn = false;
    private boolean isMuted = false;
    private int currentVolume = 91;
    private int maxVolume = 161;
    private String currentInput = "hdmi1";
    private int soundProgramIndex = 0;

    private final String[] soundProgramCodes = {
            "sci-fi", "surr_decoder", "straight", "movie",
            "drama", "action_game", "sports", "2ch_stereo", "all_ch_stereo"
    };

    private final String[] soundProgramLabels = {
            "Sci-Fi", "Surround Decoder", "Straight", "Standard Movie",
            "Drama", "Action Game", "Sports", "2ch Stereo", "All-Ch Stereo"
    };

    private final String[] inputCodes = {
            "hdmi1", "hdmi2", "hdmi3", "hdmi4", "tv", "bluetooth"
    };

    private final String[] inputLabels = {
            "HDMI 1", "HDMI 2", "HDMI 3", "HDMI 4", "TV", "BLUETOOTH"
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0D1015"));

        // 1. Top Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(16), dp(20), dp(14));
        header.setBackgroundColor(Color.parseColor("#131820"));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleView = new TextView(this);
        titleView.setText("YAMAHA  RX-V6A");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);

        statusText = new TextView(this);
        statusText.setText("MAIN ZONE • CONNECTING...");
        statusText.setTextColor(Color.parseColor("#26C6DA"));
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        statusText.setTypeface(Typeface.DEFAULT_BOLD);
        statusText.setPadding(0, dp(3), 0, 0);

        titleCol.addView(titleView);
        titleCol.addView(statusText);

        TextView topPowerIcon = new TextView(this);
        topPowerIcon.setText("⏻");
        topPowerIcon.setTextColor(Color.parseColor("#FF9800"));
        topPowerIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        topPowerIcon.setGravity(Gravity.CENTER);
        topPowerIcon.setBackground(makeCircleDrawable("#1E242E", "#FF9800", dp(1)));
        topPowerIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        topPowerIcon.setOnClickListener(v -> sendApiCommand("setPower?power=toggle"));

        header.addView(titleCol);
        header.addView(topPowerIcon);
        root.addView(header);

        // 2. Content Frame
        FrameLayout contentFrame = new FrameLayout(this);
        contentFrame.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // --- A. REMOTE UI ---
        remoteScrollView = new ScrollView(this);
        remoteScrollView.setFillViewport(true);

        LinearLayout remoteContainer = new LinearLayout(this);
        remoteContainer.setOrientation(LinearLayout.VERTICAL);
        remoteContainer.setPadding(dp(16), dp(14), dp(16), dp(20));

        // Card 1: POWER
        LinearLayout powerCard = makeCardLayout();
        powerCard.setOrientation(LinearLayout.HORIZONTAL);
        powerCard.setGravity(Gravity.CENTER_VERTICAL);

        TextView powerLabel = new TextView(this);
        powerLabel.setText("POWER");
        powerLabel.setTextColor(Color.parseColor("#D0D7DE"));
        powerLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        powerLabel.setTypeface(Typeface.DEFAULT_BOLD);
        powerLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        powerStateBadge = new TextView(this);
        powerStateBadge.setText("STANDBY");
        powerStateBadge.setTextColor(Color.WHITE);
        powerStateBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        powerStateBadge.setTypeface(Typeface.DEFAULT_BOLD);
        powerStateBadge.setGravity(Gravity.CENTER);
        powerStateBadge.setPadding(dp(18), dp(8), dp(18), dp(8));
        powerStateBadge.setBackground(makeRoundDrawable("#2A313C", "#485260", dp(20), dp(1)));
        powerStateBadge.setOnClickListener(v -> sendApiCommand("setPower?power=toggle"));

        powerCard.addView(powerLabel);
        powerCard.addView(powerStateBadge);
        remoteContainer.addView(powerCard);

        // Card 2: VOLUME DIAL
        LinearLayout volCard = makeCardLayout();
        volCard.setOrientation(LinearLayout.VERTICAL);
        volCard.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams volCardParams = (LinearLayout.LayoutParams) volCard.getLayoutParams();
        volCardParams.topMargin = dp(12);

        LinearLayout dialRow = new LinearLayout(this);
        dialRow.setOrientation(LinearLayout.HORIZONTAL);
        dialRow.setGravity(Gravity.CENTER);
        dialRow.setPadding(0, dp(6), 0, dp(6));

        Button volDownBtn = makeRoundCircleButton("−");
        volDownBtn.setOnClickListener(v -> sendApiCommand("setVolume?volume=down&step=2"));

        FrameLayout dialCenter = new FrameLayout(this);
        LinearLayout.LayoutParams dialCenterParams = new LinearLayout.LayoutParams(dp(170), dp(170));
        dialCenterParams.leftMargin = dp(14);
        dialCenterParams.rightMargin = dp(14);
        dialCenter.setLayoutParams(dialCenterParams);

        volumeGauge = new VolumeGaugeView(this);
        dialCenter.addView(volumeGauge);

        LinearLayout dialLabels = new LinearLayout(this);
        dialLabels.setOrientation(LinearLayout.VERTICAL);
        dialLabels.setGravity(Gravity.CENTER);

        TextView volTitle = new TextView(this);
        volTitle.setText("VOLUME");
        volTitle.setTextColor(Color.parseColor("#8B949E"));
        volTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        volTitle.setTypeface(Typeface.DEFAULT_BOLD);
        volTitle.setGravity(Gravity.CENTER);

        volumeText = new TextView(this);
        volumeText.setText("-35.0");
        volumeText.setTextColor(Color.parseColor("#FF9800"));
        volumeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        volumeText.setTypeface(Typeface.DEFAULT_BOLD);
        volumeText.setGravity(Gravity.CENTER);

        TextView dbUnit = new TextView(this);
        dbUnit.setText("dB");
        dbUnit.setTextColor(Color.parseColor("#8B949E"));
        dbUnit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        dbUnit.setGravity(Gravity.CENTER);

        dialLabels.addView(volTitle);
        dialLabels.addView(volumeText);
        dialLabels.addView(dbUnit);
        dialCenter.addView(dialLabels);

        Button volUpBtn = makeRoundCircleButton("+");
        volUpBtn.setOnClickListener(v -> sendApiCommand("setVolume?volume=up&step=2"));

        dialRow.addView(volDownBtn);
        dialRow.addView(dialCenter);
        dialRow.addView(volUpBtn);
        volCard.addView(dialRow);

        muteBtn = new Button(this);
        muteBtn.setText("🔇  MUTE");
        muteBtn.setTextColor(Color.parseColor("#D0D7DE"));
        muteBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        muteBtn.setTypeface(Typeface.DEFAULT_BOLD);
        muteBtn.setBackground(makeRoundDrawable("#21262D", "#38414E", dp(18), dp(1)));
        LinearLayout.LayoutParams muteParams = new LinearLayout.LayoutParams(dp(120), dp(38));
        muteParams.topMargin = dp(6);
        muteBtn.setLayoutParams(muteParams);
        volCard.addView(muteBtn);
        remoteContainer.addView(volCard);

        // Card 3: INPUT SELECTOR
        LinearLayout inputCard = makeCardLayout();
        inputCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams inputCardParams = (LinearLayout.LayoutParams) inputCard.getLayoutParams();
        inputCardParams.topMargin = dp(12);

        TextView inputHeader = new TextView(this);
        inputHeader.setText("INPUT SELECTOR");
        inputHeader.setTextColor(Color.parseColor("#8B949E"));
        inputHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        inputHeader.setTypeface(Typeface.DEFAULT_BOLD);
        inputHeader.setPadding(0, 0, 0, dp(10));
        inputCard.addView(inputHeader);

        for (int row = 0; row < 2; row++) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            if (row == 1) {
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rp.topMargin = dp(8);
                gridRow.setLayoutParams(rp);
            }
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                final String code = inputCodes[idx];
                final String label = inputLabels[idx];

                Button btn = new Button(this);
                btn.setText(label);
                btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                btn.setTypeface(Typeface.DEFAULT_BOLD);
                btn.setAllCaps(false);
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(44), 1f);
                if (col > 0) bp.leftMargin = dp(8);
                btn.setLayoutParams(bp);
                btn.setOnClickListener(v -> sendApiCommand("setInput?input=" + code));

                inputButtons.put(code, btn);
                gridRow.addView(btn);
            }
            inputCard.addView(gridRow);
        }
        updateInputButtonStyles();
        remoteContainer.addView(inputCard);

        // Card 4: SOUND PROGRAM
        LinearLayout soundCard = makeCardLayout();
        soundCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams soundCardParams = (LinearLayout.LayoutParams) soundCard.getLayoutParams();
        soundCardParams.topMargin = dp(12);

        TextView soundHeader = new TextView(this);
        soundHeader.setText("SOUND PROGRAM");
        soundHeader.setTextColor(Color.parseColor("#8B949E"));
        soundHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        soundHeader.setTypeface(Typeface.DEFAULT_BOLD);
        soundHeader.setPadding(0, 0, 0, dp(8));
        soundCard.addView(soundHeader);

        LinearLayout soundRow = new LinearLayout(this);
        soundRow.setOrientation(LinearLayout.HORIZONTAL);
        soundRow.setGravity(Gravity.CENTER_VERTICAL);

        Button prevSoundBtn = makeSquareNavButton("‹");
        prevSoundBtn.setOnClickListener(v -> cycleSoundProgram(-1));

        LinearLayout soundCenter = new LinearLayout(this);
        soundCenter.setOrientation(LinearLayout.VERTICAL);
        soundCenter.setGravity(Gravity.CENTER);
        soundCenter.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        soundProgramText = new TextView(this);
        soundProgramText.setText("Sci-Fi");
        soundProgramText.setTextColor(Color.WHITE);
        soundProgramText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        soundProgramText.setTypeface(Typeface.DEFAULT_BOLD);
        soundProgramText.setGravity(Gravity.CENTER);

        TextView soundSub = new TextView(this);
        soundSub.setText("DSP Sound Mode");
        soundSub.setTextColor(Color.parseColor("#8B949E"));
        soundSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        soundSub.setGravity(Gravity.CENTER);

        soundCenter.addView(soundProgramText);
        soundCenter.addView(soundSub);

        Button nextSoundBtn = makeSquareNavButton("›");
        nextSoundBtn.setOnClickListener(v -> cycleSoundProgram(1));

        soundRow.addView(prevSoundBtn);
        soundRow.addView(soundCenter);
        soundRow.addView(nextSoundBtn);
        soundCard.addView(soundRow);
        remoteContainer.addView(soundCard);

        remoteScrollView.addView(remoteContainer);
        contentFrame.addView(remoteScrollView);

        // --- B. WEB SETUP VIEW ---
        webView = new WebView(this);
        webView.setVisibility(View.GONE);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl(SETUP_URL);
        contentFrame.addView(webView);

        root.addView(contentFrame);

        // 3. Bottom Tab Bar
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(Color.parseColor("#131820"));
        bottomBar.setPadding(0, dp(10), 0, dp(10));

        tabRemoteBtn = new TextView(this);
        tabRemoteBtn.setText("🎛  REMOTE");
        tabRemoteBtn.setGravity(Gravity.CENTER);
        tabRemoteBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tabRemoteBtn.setTypeface(Typeface.DEFAULT_BOLD);
        tabRemoteBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        tabRemoteBtn.setOnClickListener(v -> switchTab(true));

        tabSetupBtn = new TextView(this);
        tabSetupBtn.setText("⚙  WEB SETUP");
        tabSetupBtn.setGravity(Gravity.CENTER);
        tabSetupBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tabSetupBtn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSetupBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        tabSetupBtn.setOnClickListener(v -> switchTab(false));

        bottomBar.addView(tabRemoteBtn);
        bottomBar.addView(tabSetupBtn);
        root.addView(bottomBar);

        setContentView(root);
        switchTab(true);
        fetchReceiverStatus();
    }

    private void switchTab(boolean showRemote) {
        if (showRemote) {
            remoteScrollView.setVisibility(View.VISIBLE);
            webView.setVisibility(View.GONE);
            tabRemoteBtn.setTextColor(Color.parseColor("#26C6DA"));
            tabSetupBtn.setTextColor(Color.parseColor("#8B949E"));
            fetchReceiverStatus();
        } else {
            remoteScrollView.setVisibility(View.GONE);
            webView.setVisibility(View.VISIBLE);
            tabRemoteBtn.setTextColor(Color.parseColor("#8B949E"));
            tabSetupBtn.setTextColor(Color.parseColor("#26C6DA"));
        }
    }

    private void cycleSoundProgram(int delta) {
        soundProgramIndex = (soundProgramIndex + delta + soundProgramCodes.length) % soundProgramCodes.length;
        String code = soundProgramCodes[soundProgramIndex];
        String label = soundProgramLabels[soundProgramIndex];
        soundProgramText.setText(label);
        sendApiCommand("setSoundProgram?program=" + code);
    }

    private void sendApiCommand(String endpoint) {
        executor.execute(() -> {
            try {
                URL url = new URL(API_BASE + endpoint);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(2500);
                conn.setReadTimeout(2500);
                conn.setRequestMethod("GET");
                int code = conn.getResponseCode();
                conn.disconnect();
                if (code == 200) {
                    Thread.sleep(150);
                    fetchReceiverStatus();
                } else {
                    showToast("명령 응답 오류 (" + code + ")");
                }
            } catch (Exception e) {
                showToast("RX-V6A 연결 실패 (Wi-Fi 및 IP 확인)");
            }
        });
    }

    private void fetchReceiverStatus() {
        executor.execute(() -> {
            try {
                URL url = new URL(API_BASE + "getStatus");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(2500);
                conn.setReadTimeout(2500);
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                final String power = json.optString("power", "standby");
                final int vol = json.optInt("volume", 91);
                final int maxVol = json.optInt("max_volume", 161);
                final boolean mute = json.optBoolean("mute", false);
                final String input = json.optString("input", "hdmi1");
                final String program = json.optString("sound_program", "sci-fi");

                mainHandler.post(() -> {
                    isPowerOn = "on".equalsIgnoreCase(power);
                    currentVolume = vol;
                    maxVolume = maxVol > 0 ? maxVol : 161;
                    isMuted = mute;
                    currentInput = input.toLowerCase(Locale.US);

                    statusText.setText("MAIN ZONE • CONNECTED");
                    statusText.setTextColor(Color.parseColor("#26C6DA"));
if (isPowerOn) {
powerStateBadge.setText("ON");
powerStateBadge.setBackground(makeRoundDrawable("#00838F", "#26C6DA", dp(20), dp(1)));
} else {
powerStateBadge.setText("STANDBY");
powerStateBadge.setBackground(makeRoundDrawable("#2A313C", "#485260", dp(20), dp(1)));
}
double dbValue = (currentVolume - 161) * 0.5;
volumeText.setText(String.format(Locale.US, "%.1f", dbValue));
volumeGauge.setProgress((float) currentVolume / (float) maxVolume);
if (isMuted) {
muteBtn.setTextColor(Color.parseColor("#FF9800"));
muteBtn.setBackground(makeRoundDrawable("#2D2218", "#FF9800", dp(18), dp(1)));
} else {
muteBtn.setTextColor(Color.parseColor("#D0D7DE"));
muteBtn.setBackground(makeRoundDrawable("#21262D", "#38414E", dp(18), dp(1)));
}
updateInputButtonStyles();
for (int i = 0; i < soundProgramCodes.length; i++) {
if (soundProgramCodes[i].equalsIgnoreCase(program)) {
soundProgramIndex = i;
soundProgramText.setText(soundProgramLabels[i]);
break;
}
}
});
} catch (Exception e) {
mainHandler.post(() -> {
statusText.setText("MAIN ZONE • OFFLINE (" + RECEIVER_IP + ")");
statusText.setTextColor(Color.parseColor("#FF7043"));
});
}
});
}
private void updateInputButtonStyles() {
for (Map.Entry<String, Button> entry : inputButtons.entrySet()) {
boolean selected = entry.getKey().equalsIgnoreCase(currentInput);
Button btn = entry.getValue();
if (selected) {
btn.setTextColor(Color.parseColor("#26C6DA"));
btn.setBackground(makeRoundDrawable("#132A33", "#26C6DA", dp(10), dp(1)));
} else {
btn.setTextColor(Color.parseColor("#D0D7DE"));
btn.setBackground(makeRoundDrawable("#21262D", "#333B47", dp(10), dp(1)));
}
}
}
private void showToast(String msg) {
mainHandler.post(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show());
}
private LinearLayout makeCardLayout() {
LinearLayout card = new LinearLayout(this);
card.setPadding(dp(16), dp(14), dp(16), dp(14));
card.setBackground(makeRoundDrawable("#161B22", "#262D38", dp(14), dp(1)));
card.setLayoutParams(new LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
return card;
}
private Button makeRoundCircleButton(String label) {
Button btn = new Button(this);
btn.setText(label);
btn.setTextColor(Color.parseColor("#26C6DA"));
btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
btn.setBackground(makeCircleDrawable("#21262D", "#38414E", dp(1)));
btn.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
return btn;
}
private Button makeSquareNavButton(String label) {
Button btn = new Button(this);
btn.setText(label);
btn.setTextColor(Color.parseColor("#D0D7DE"));
btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
btn.setBackground(makeRoundDrawable("#21262D", "#38414E", dp(10), dp(1)));
btn.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(40)));
return btn;
}
private GradientDrawable makeRoundDrawable(String fillHex, String strokeHex, int radiusPx, int strokePx) {
GradientDrawable d = new GradientDrawable();
d.setColor(Color.parseColor(fillHex));
d.setCornerRadius(radiusPx);
d.setStroke(strokePx, Color.parseColor(strokeHex));
return d;
}
private GradientDrawable makeCircleDrawable(String fillHex, String strokeHex, int strokePx) {
GradientDrawable d = new GradientDrawable();
d.setShape(GradientDrawable.OVAL);
d.setColor(Color.parseColor(fillHex));
d.setStroke(strokePx, Color.parseColor(strokeHex));
return d;
}
private int dp(int value) {
return (int) TypedValue.applyDimension(
TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
}
@Override
public void onBackPressed() {
if (webView.getVisibility() == View.VISIBLE && webView.canGoBack()) {
webView.goBack();
} else {
super.onBackPressed();
}
}
private static class VolumeGaugeView extends View {
private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
private final Paint innerCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
private final RectF arcBounds = new RectF();
private float progress = 0.56f;
public VolumeGaugeView(Context context) {
super(context);
trackPaint.setStyle(Paint.Style.STROKE);
trackPaint.setStrokeWidth(16f);
trackPaint.setStrokeCap(Paint.Cap.ROUND);
trackPaint.setColor(Color.parseColor("#262D38"));
progressPaint.setStyle(Paint.Style.STROKE);
progressPaint.setStrokeWidth(16f);
progressPaint.setStrokeCap(Paint.Cap.ROUND);
progressPaint.setColor(Color.parseColor("#26C6DA"));
innerCirclePaint.setStyle(Paint.Style.FILL);
innerCirclePaint.setColor(Color.parseColor("#1B212A"));
}
public void setProgress(float p) {
this.progress = Math.max(0f, Math.min(1f, p));
invalidate();
}
@Override
protected void onDraw(Canvas canvas) {
super.onDraw(canvas);
float w = getWidth();
float h = getHeight();
float pad = 16f;
arcBounds.set(pad, pad, w - pad, h - pad);
canvas.drawCircle(w / 2f, h / 2f, (w / 2f) - 24f, innerCirclePaint);
canvas.drawArc(arcBounds, 135f, 270f, false, trackPaint);
canvas.drawArc(arcBounds, 135f, 270f * progress, false, progressPaint);
}
}
}    

        
