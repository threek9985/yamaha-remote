package com.example.yamaharemote;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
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

    private static final String PREFS_NAME = "YamahaRemotePrefs";
    private static final String KEY_IP = "receiver_ip";
    private String receiverIp = "192.168.1.69";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Header & Tabs
    private TextView statusText;
    private TextView ipBadgeText;
    private ScrollView remoteScrollView;
    private ScrollView setupScrollView;
    private WebView webView;
    private TextView tabRemoteBtn;
    private TextView tabSetupBtn;
    private TextView tabWebBtn;

    // Remote Controls
    private TextView powerStateBadge;
    private TextView volumeText;
    private TextView soundProgramText;
    private Button muteBtn;
    private VolumeGaugeView volumeGauge;
    private final Map<String, Button> inputButtons = new HashMap<>();

    // Setup Controls
    private TextView bassValText;
    private TextView trebleValText;
    private TextView subTrimValText;
    private SeekBar bassSeek;
    private SeekBar trebleSeek;
    private SeekBar subTrimSeek;

    private Button btnPureDirect;
    private Button btnEnhancer;
    private Button btnAdaptiveDrc;
    private Button btnExtraBass;
    private Button btnHdmiOut1;
    private Button btnHdmiOut2;
    private TextView sleepStatusText;
    private TextView dimmerStatusText;

    // State Variables
    private boolean isPowerOn = false;
    private boolean isMuted = false;
    private int currentVolume = 91;
    private int maxVolume = 161;
    private String currentInput = "hdmi1";
    private int soundProgramIndex = 0;

    private boolean isPureDirect = false;
    private boolean isEnhancer = false;
    private boolean isAdaptiveDrc = false;
    private boolean isExtraBass = false;
    private boolean isHdmiOut1 = true;
    private boolean isHdmiOut2 = false;
    private int sleepMinutes = 0;
    private int dimmerLevel = 0;

    private final String[] soundProgramCodes = {
            "sci-fi", "surr_decoder", "straight", "movie",
            "drama", "action_game", "sports", "2ch_stereo", "all_ch_stereo", "music_video"
    };

    private final String[] soundProgramLabels = {
            "Sci-Fi", "Surround Decoder", "Straight", "Standard Movie",
            "Drama", "Action Game", "Sports", "2ch Stereo", "All-Ch Stereo", "Music Video"
    };

    private final String[] inputCodes = {
            "hdmi1", "hdmi2", "hdmi3", "hdmi4", "tv", "bluetooth", "net_radio", "usb", "audio1"
    };

    private final String[] inputLabels = {
            "HDMI 1", "HDMI 2", "HDMI 3", "HDMI 4", "TV", "BT", "NET RADIO", "USB", "AUDIO 1"
    };

    private String getApiBase() {
        return "http://" + receiverIp + "/YamahaExtendedControl/v1/main/";
    }

    private String getSystemApiBase() {
        return "http://" + receiverIp + "/YamahaExtendedControl/v1/system/";
    }

    private String getSetupUrl() {
        return "http://" + receiverIp + "/setup/";
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        receiverIp = prefs.getString(KEY_IP, "192.168.1.69");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0D1015"));

        // 1. Top Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), dp(14), dp(18), dp(12));
        header.setBackgroundColor(Color.parseColor("#131820"));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleView = new TextView(this);
        titleView.setText("YAMAHA  RX-V6A");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);

        statusText = new TextView(this);
        statusText.setText("MAIN ZONE • CONNECTING...");
        statusText.setTextColor(Color.parseColor("#26C6DA"));
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        statusText.setTypeface(Typeface.DEFAULT_BOLD);
        statusText.setPadding(0, dp(2), 0, 0);

        titleCol.addView(titleView);
        titleCol.addView(statusText);

        // IP Edit Badge
        ipBadgeText = new TextView(this);
        ipBadgeText.setText("✎ " + receiverIp);
        ipBadgeText.setTextColor(Color.parseColor("#8B949E"));
        ipBadgeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        ipBadgeText.setTypeface(Typeface.DEFAULT_BOLD);
        ipBadgeText.setPadding(dp(10), dp(6), dp(10), dp(6));
        ipBadgeText.setBackground(makeRoundDrawable("#1B212A", "#303846", dp(14), dp(1)));
        LinearLayout.LayoutParams ipParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ipParams.rightMargin = dp(10);
        ipBadgeText.setLayoutParams(ipParams);
        ipBadgeText.setOnClickListener(v -> showIpDialog());

        // Top Power Button
        TextView topPowerIcon = new TextView(this);
        topPowerIcon.setText("⏻");
        topPowerIcon.setTextColor(Color.parseColor("#FF9800"));
        topPowerIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        topPowerIcon.setGravity(Gravity.CENTER);
        topPowerIcon.setBackground(makeCircleDrawable("#1E242E", "#FF9800", dp(1)));
        topPowerIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        topPowerIcon.setOnClickListener(v -> sendMainCommand("setPower?power=toggle"));

        header.addView(titleCol);
        header.addView(ipBadgeText);
        header.addView(topPowerIcon);
        root.addView(header);

        // 2. Content Frame
        FrameLayout contentFrame = new FrameLayout(this);
        contentFrame.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // --- TAB A: REMOTE UI ---
        remoteScrollView = buildRemoteView();
        contentFrame.addView(remoteScrollView);

        // --- TAB B: NATIVE SETUP UI ---
        setupScrollView = buildSetupView();
        setupScrollView.setVisibility(View.GONE);
        contentFrame.addView(setupScrollView);

        // --- TAB C: FULL WEB SETUP ---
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
        webView.loadUrl(getSetupUrl());
        contentFrame.addView(webView);

        root.addView(contentFrame);

        // 3. Bottom Tab Bar (3 Tabs)
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(Color.parseColor("#131820"));
        bottomBar.setPadding(0, dp(8), 0, dp(8));

        tabRemoteBtn = makeTabButton("🎛 REMOTE");
        tabRemoteBtn.setOnClickListener(v -> switchTab(0));

        tabSetupBtn = makeTabButton("🎚 AUDIO & SETUP");
        tabSetupBtn.setOnClickListener(v -> switchTab(1));

        tabWebBtn = makeTabButton("🌐 WEB PAGE");
        tabWebBtn.setOnClickListener(v -> switchTab(2));

        bottomBar.addView(tabRemoteBtn);
        bottomBar.addView(tabSetupBtn);
        bottomBar.addView(tabWebBtn);
        root.addView(bottomBar);

        setContentView(root);
        switchTab(0);
        fetchReceiverStatus();
    }

    private ScrollView buildRemoteView() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(20));

        // Card 1: POWER & SCENE
        LinearLayout powerCard = makeCardLayout(0);
        powerCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout powerRow = new LinearLayout(this);
powerRow.setOrientation(LinearLayout.HORIZONTAL);
powerRow.setGravity(Gravity.CENTER_VERTICAL);
TextView powerLabel = new TextView(this);
powerLabel.setText("MAIN POWER");
powerLabel.setTextColor(Color.parseColor("#D0D7DE"));
powerLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
powerLabel.setTypeface(Typeface.DEFAULT_BOLD);
powerLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
powerStateBadge = new TextView(this);
powerStateBadge.setText("STANDBY");
powerStateBadge.setTextColor(Color.WHITE);
powerStateBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
powerStateBadge.setTypeface(Typeface.DEFAULT_BOLD);
powerStateBadge.setGravity(Gravity.CENTER);
powerStateBadge.setPadding(dp(16), dp(6), dp(16), dp(6));
powerStateBadge.setBackground(makeRoundDrawable("#2A313C", "#485260", dp(18), dp(1)));
powerStateBadge.setOnClickListener(v -> sendMainCommand("setPower?power=toggle"));
powerRow.addView(powerLabel);
powerRow.addView(powerStateBadge);
powerCard.addView(powerRow);
// SCENE 1~4 Row
LinearLayout sceneRow = new LinearLayout(this);
sceneRow.setOrientation(LinearLayout.HORIZONTAL);
LinearLayout.LayoutParams sceneRowParams = new LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
sceneRowParams.topMargin = dp(12);
sceneRow.setLayoutParams(sceneRowParams);
for (int i = 1; i <= 4; i++) {
final int sceneNum = i;
Button sceneBtn = new Button(this);
sceneBtn.setText("SCENE " + i);
sceneBtn.setTextColor(Color.parseColor("#26C6DA"));
sceneBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
sceneBtn.setTypeface(Typeface.DEFAULT_BOLD);
sceneBtn.setBackground(makeRoundDrawable("#1B232E", "#2C3A4A", dp(8), dp(1)));
LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(36), 1f);
if (i > 1) sp.leftMargin = dp(6);
sceneBtn.setLayoutParams(sp);
sceneBtn.setOnClickListener(v -> sendMainCommand("recallScene?num=" + sceneNum));
sceneRow.addView(sceneBtn);
}
powerCard.addView(sceneRow);
container.addView(powerCard);
// Card 2: VOLUME DIAL
LinearLayout volCard = makeCardLayout(dp(12));
volCard.setOrientation(LinearLayout.VERTICAL);
volCard.setGravity(Gravity.CENTER_HORIZONTAL);
LinearLayout dialRow = new LinearLayout(this);
dialRow.setOrientation(LinearLayout.HORIZONTAL);
dialRow.setGravity(Gravity.CENTER);
Button volDownBtn = makeRoundCircleButton("−");
volDownBtn.setOnClickListener(v -> sendMainCommand("setVolume?volume=down&step=2"));
FrameLayout dialCenter = new FrameLayout(this);
LinearLayout.LayoutParams dialCenterParams = new LinearLayout.LayoutParams(dp(160), dp(160));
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
volTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
volTitle.setTypeface(Typeface.DEFAULT_BOLD);
volTitle.setGravity(Gravity.CENTER);
volumeText = new TextView(this);
volumeText.setText("-35.0");
volumeText.setTextColor(Color.parseColor("#FF9800"));
volumeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
volumeText.setTypeface(Typeface.DEFAULT_BOLD);
volumeText.setGravity(Gravity.CENTER);
TextView dbUnit = new TextView(this);
dbUnit.setText("dB");
dbUnit.setTextColor(Color.parseColor("#8B949E"));
dbUnit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
dbUnit.setGravity(Gravity.CENTER);
dialLabels.addView(volTitle);
dialLabels.addView(volumeText);
dialLabels.addView(dbUnit);
dialCenter.addView(dialLabels);
Button volUpBtn = makeRoundCircleButton("+");
volUpBtn.setOnClickListener(v -> sendMainCommand("setVolume?volume=up&step=2"));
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
LinearLayout.LayoutParams muteParams = new LinearLayout.LayoutParams(dp(120), dp(36));
muteParams.topMargin = dp(4);
muteBtn.setLayoutParams(muteParams);
muteBtn.setOnClickListener(v -> sendMainCommand("setMute?enable=" + (!isMuted)));
volCard.addView(muteBtn);
container.addView(volCard);
// Card 3: INPUT SELECTOR (3x3 Grid)
LinearLayout inputCard = makeCardLayout(dp(12));
inputCard.setOrientation(LinearLayout.VERTICAL);
inputCard.addView(makeSectionTitle("INPUT SELECTOR"));
for (int row = 0; row < 3; row++) {
LinearLayout gridRow = new LinearLayout(this);
gridRow.setOrientation(LinearLayout.HORIZONTAL);
if (row > 0) {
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
btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
btn.setTypeface(Typeface.DEFAULT_BOLD);
btn.setAllCaps(false);
LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(40), 1f);
if (col > 0) bp.leftMargin = dp(8);
btn.setLayoutParams(bp);
btn.setOnClickListener(v -> sendMainCommand("setInput?input=" + code));
inputButtons.put(code, btn);
gridRow.addView(btn);
}
inputCard.addView(gridRow);
}
updateInputButtonStyles();
container.addView(inputCard);
// Card 4: SOUND PROGRAM
LinearLayout soundCard = makeCardLayout(dp(12));
soundCard.setOrientation(LinearLayout.VERTICAL);
soundCard.addView(makeSectionTitle("DSP SOUND PROGRAM"));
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
soundProgramText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
soundProgramText.setTypeface(Typeface.DEFAULT_BOLD);
soundProgramText.setGravity(Gravity.CENTER);
soundCenter.addView(soundProgramText);
Button nextSoundBtn = makeSquareNavButton("›");
nextSoundBtn.setOnClickListener(v -> cycleSoundProgram(1));
soundRow.addView(prevSoundBtn);
soundRow.addView(soundCenter);
soundRow.addView(nextSoundBtn);
soundCard.addView(soundRow);
container.addView(soundCard);
sv.addView(container);
return sv;
}
private ScrollView buildSetupView() {
ScrollView sv = new ScrollView(this);
sv.setFillViewport(true);
LinearLayout container = new LinearLayout(this);
container.setOrientation(LinearLayout.VERTICAL);
container.setPadding(dp(16), dp(12), dp(16), dp(24));
// 1. TONE & SUBWOOFER CONTROL
LinearLayout toneCard = makeCardLayout(0);
toneCard.setOrientation(LinearLayout.VERTICAL);
toneCard.addView(makeSectionTitle("TONE & SUBWOOFER TRIM (-6.0 ~ +6.0 dB)"));
// Bass (-12 to +12 steps of 0.5dB -> 0 to 24 in SeekBar)
bassValText = new TextView(this);
bassSeek = new SeekBar(this);
toneCard.addView(makeSliderRow("BASS", bassValText, bassSeek, 24, 12, progress -> {
int val = progress - 12;
bassValText.setText(String.format(Locale.US, "%+.1f dB", val * 0.5));
sendMainCommand("setToneControl?mode=manual&bass=" + val);
}));
// Treble
trebleValText = new TextView(this);
trebleSeek = new SeekBar(this);
toneCard.addView(makeSliderRow("TREBLE", trebleValText, trebleSeek, 24, 12, progress -> {
int val = progress - 12;
trebleValText.setText(String.format(Locale.US, "%+.1f dB", val * 0.5));
sendMainCommand("setToneControl?mode=manual&treble=" + val);
}));
// Subwoofer Trim
subTrimValText = new TextView(this);
subTrimSeek = new SeekBar(this);
toneCard.addView(makeSliderRow("SUBWOOFER", subTrimValText, subTrimSeek, 24, 12, progress -> {
int val = progress - 12;
subTrimValText.setText(String.format(Locale.US, "%+.1f dB", val * 0.5));
sendMainCommand("setSubwooferTrim?trim=" + val);
}));
container.addView(toneCard);
// 2. SOUND PROCESSING MODES
LinearLayout procCard = makeCardLayout(dp(12));
procCard.setOrientation(LinearLayout.VERTICAL);
procCard.addView(makeSectionTitle("SOUND PROCESSING & ENHANCEMENT"));
LinearLayout procRow1 = new LinearLayout(this);
procRow1.setOrientation(LinearLayout.HORIZONTAL);
btnPureDirect = makeToggleChip("PURE DIRECT");
btnPureDirect.setOnClickListener(v -> sendMainCommand("setPureDirect?enable=" + (!isPureDirect)));
btnEnhancer = makeToggleChip("ENHANCER");
btnEnhancer.setOnClickListener(v -> sendMainCommand("setEnhancer?enable=" + (!isEnhancer)));
addTwoChips(procRow1, btnPureDirect, btnEnhancer);
procCard.addView(procRow1);
LinearLayout procRow2 = new LinearLayout(this);
procRow2.setOrientation(LinearLayout.HORIZONTAL);
LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
p2.topMargin = dp(8);
procRow2.setLayoutParams(p2);
btnAdaptiveDrc = makeToggleChip("ADAPTIVE DRC");
btnAdaptiveDrc.setOnClickListener(v -> sendMainCommand("setAdaptiveDrc?enable=" + (!isAdaptiveDrc)));
btnExtraBass = makeToggleChip("EXTRA BASS");
btnExtraBass.setOnClickListener(v -> sendMainCommand("setExtraBass?enable=" + (!isExtraBass)));
addTwoChips(procRow2, btnAdaptiveDrc, btnExtraBass);
procCard.addView(procRow2);
container.addView(procCard);
// 3. HDMI OUTPUT & SYSTEM SETTINGS
LinearLayout sysCard = makeCardLayout(dp(12));
sysCard.setOrientation(LinearLayout.VERTICAL);
sysCard.addView(makeSectionTitle("HDMI OUTPUT & SYSTEM"));
LinearLayout hdmiRow = new LinearLayout(this);
hdmiRow.setOrientation(LinearLayout.HORIZONTAL);
btnHdmiOut1 = makeToggleChip("HDMI OUT 1");
btnHdmiOut1.setOnClickListener(v -> sendSystemCommand("setHdmiOut1?enable=" + (!isHdmiOut1)));
btnHdmiOut2 = makeToggleChip("HDMI OUT 2");
btnHdmiOut2.setOnClickListener(v -> sendSystemCommand("setHdmiOut2?enable=" + (!isHdmiOut2)));
addTwoChips(hdmiRow, btnHdmiOut1, btnHdmiOut2);
sysCard.addView(hdmiRow);
// Sleep Timer & Dimmer Controls
LinearLayout utilRow = new LinearLayout(this);
utilRow.setOrientation(LinearLayout.HORIZONTAL);
LinearLayout.LayoutParams uParams = new LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
uParams.topMargin = dp(10);
utilRow.setLayoutParams(uParams);
sleepStatusText = makeActionBox("SLEEP: OFF", v -> {
int[] steps = {0, 30, 60, 90, 120};
int next = 0;
for (int i = 0; i < steps.length; i++) {
if (steps[i] == sleepMinutes) {
next = steps[(i + 1) % steps.length];
break;
}
}
sendMainCommand("setSleep?sleep=" + next);
});
dimmerStatusText = makeActionBox("DIMMER: AUTO", v -> {
// -4 (darkest) to 0 (brightest/auto)
int next = (dimmerLevel <= -4) ? 0 : (dimmerLevel - 1);
sendSystemCommand("setDimmer?value=" + next);
});
LinearLayout.LayoutParams box1 = new LinearLayout.LayoutParams(0, dp(42), 1f);
box1.rightMargin = dp(4);
sleepStatusText.setLayoutParams(box1);
LinearLayout.LayoutParams box2 = new LinearLayout.LayoutParams(0, dp(42), 1f);
box2.leftMargin = dp(4);
dimmerStatusText.setLayoutParams(box2);
utilRow.addView(sleepStatusText);
utilRow.addView(dimmerStatusText);
sysCard.addView(utilRow);
// Button to jump to full Web Setup for YPAO / Speaker Distance
Button openWebBtn = new Button(this);
openWebBtn.setText("⚙  스피커 거리/레벨 및 전체 웹 설정 열기");
openWebBtn.setTextColor(Color.parseColor("#26C6DA"));
openWebBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
openWebBtn.setTypeface(Typeface.DEFAULT_BOLD);
openWebBtn.setBackground(makeRoundDrawable("#132A33", "#26C6DA", dp(10), dp(1)));
LinearLayout.LayoutParams webBtnParams = new LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
webBtnParams.topMargin = dp(12);
openWebBtn.setLayoutParams(webBtnParams);
openWebBtn.setOnClickListener(v -> switchTab(2));
sysCard.addView(openWebBtn);
container.addView(sysCard);
sv.addView(container);
return sv;
}
private interface OnSeekDone {
void onChanged(int progress);
}
private LinearLayout makeSliderRow(String label, TextView valView, SeekBar seekBar, int max, int def, OnSeekDone listener) {
LinearLayout wrapper = new LinearLayout(this);
wrapper.setOrientation(LinearLayout.VERTICAL);
wrapper.setPadding(0, dp(4), 0, dp(8));
LinearLayout top = new LinearLayout(this);
top.setOrientation(LinearLayout.HORIZONTAL);
TextView lbl = new TextView(this);
lbl.setText(label);
lbl.setTextColor(Color.parseColor("#D0D7DE"));
lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
lbl.setTypeface(Typeface.DEFAULT_BOLD);
lbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
valView.setText("0.0 dB");
valView.setTextColor(Color.parseColor("#26C6DA"));
valView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
valView.setTypeface(Typeface.DEFAULT_BOLD);
top.addView(lbl);
top.addView(valView);
seekBar.setMax(max);
seekBar.setProgress(def);
seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
@Override
public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
if (fromUser) {
valView.setText(String.format(Locale.US, "%+.1f dB", (progress - 12) * 0.5));
}
}
@Override
public void onStartTrackingTouch(SeekBar sb) {}
@Override
public void onStopTrackingTouch(SeekBar sb) {
listener.onChanged(sb.getProgress());
}
});
wrapper.addView(top);
wrapper.addView(seekBar);
return wrapper;
}
private void showIpDialog() {
EditText input = new EditText(this);
input.setInputType(InputType.TYPE_CLASS_PHONE);
input.setText(receiverIp);
input.setSelection(receiverIp.length());
new AlertDialog.Builder(this)
.setTitle("RX-V6A IP 주소 설정")
.setMessage("리시버의 로컬 IP 주소를 입력하세요 (예: 192.168.1.69)")
.setView(input)
.setPositiveButton("저장 및 연결", (dialog, which) -> {
String newIp = input.getText().toString().trim();
if (!newIp.isEmpty()) {
receiverIp = newIp;
getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
.edit().putString(KEY_IP, receiverIp).apply();
ipBadgeText.setText("✎ " + receiverIp);
webView.loadUrl(getSetupUrl());
fetchReceiverStatus();
}
})
.setNegativeButton("취소", null)
.show();
}
private void switchTab(int index) {
remoteScrollView.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
setupScrollView.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
webView.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
tabRemoteBtn.setTextColor(Color.parseColor(index == 0 ? "#26C6DA" : "#8B949E"));
tabSetupBtn.setTextColor(Color.parseColor(index == 1 ? "#26C6DA" : "#8B949E"));
tabWebBtn.setTextColor(Color.parseColor(index == 2 ? "#26C6DA" : "#8B949E"));
if (index == 0 || index == 1) {
fetchReceiverStatus();
}
}
private void cycleSoundProgram(int delta) {
soundProgramIndex = (soundProgramIndex + delta + soundProgramCodes.length) % soundProgramCodes.length;
String code = soundProgramCodes[soundProgramIndex];
soundProgramText.setText(soundProgramLabels[soundProgramIndex]);
sendMainCommand("setSoundProgram?program=" + code);
}
private void sendMainCommand(String endpoint) {
sendRawCommand(getApiBase() + endpoint);
}
private void sendSystemCommand(String endpoint) {
sendRawCommand(getSystemApiBase() + endpoint);
}
private void sendRawCommand(String fullUrl) {
executor.execute(() -> {
try {
URL url = new URL(fullUrl);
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
showToast("명령 오류 (" + code + ")");
}
} catch (Exception e) {
showToast("RX-V6A 연결 실패 (" + receiverIp + ")");
}
});
}
private void fetchReceiverStatus() {
executor.execute(() -> {
try {
JSONObject mainJson = fetchJson(getApiBase() + "getStatus");
JSONObject sysJson = null;
try {
sysJson = fetchJson(getSystemApiBase() + "getFuncStatus");
} catch (Exception ignored) {}
final String power = mainJson.optString("power", "standby");
final int vol = mainJson.optInt("volume", 91);
final int maxVol = mainJson.optInt("max_volume", 161);
final boolean mute = mainJson.optBoolean("mute", false);
final String input = mainJson.optString("input", "hdmi1");
final String program = mainJson.optString("sound_program", "sci-fi");
final boolean pureDirect = mainJson.optBoolean("pure_direct", false);
final boolean enhancer = mainJson.optBoolean("enhancer", false);
final boolean adaptiveDrc = mainJson.optBoolean("adaptive_drc", false);
final boolean extraBass = mainJson.optBoolean("extra_bass", false);
final int sleep = mainJson.optInt("sleep", 0);
final int subTrim = mainJson.optInt("subwoofer_trim", 0);
JSONObject tone = mainJson.optJSONObject("tone_control");
final int bass = tone != null ? tone.optInt("bass", 0) : 0;
final int treble = tone != null ? tone.optInt("treble", 0) : 0;
final boolean hdmi1 = sysJson != null && sysJson.optBoolean("hdmi_out_1", true);
final boolean hdmi2 = sysJson != null && sysJson.optBoolean("hdmi_out_2", false);
final int dimmer = sysJson != null ? sysJson.optInt("dimmer", 0) : 0;
mainHandler.post(() -> {
isPowerOn = "on".equalsIgnoreCase(power);
currentVolume = vol;
maxVolume = maxVol > 0 ? maxVol : 161;
isMuted = mute;
currentInput = input.toLowerCase(Locale.US);
isPureDirect = pureDirect;
isEnhancer = enhancer;
isAdaptiveDrc = adaptiveDrc;
isExtraBass = extraBass;
isHdmiOut1 = hdmi1;
isHdmiOut2 = hdmi2;
sleepMinutes = sleep;
dimmerLevel = dimmer;
statusText.setText("MAIN ZONE • CONNECTED");
statusText.setTextColor(Color.parseColor("#26C6DA"));
if (isPowerOn) {
powerStateBadge.setText("ON");
powerStateBadge.setBackground(makeRoundDrawable("#00838F", "#26C6DA", dp(18), dp(1)));
} else {
powerStateBadge.setText("STANDBY");
powerStateBadge.setBackground(makeRoundDrawable("#2A313C", "#485260", dp(18), dp(1)));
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
// Update Setup UI
bassSeek.setProgress(Math.max(0, Math.min(24, bass + 12)));
bassValText.setText(String.format(Locale.US, "%+.1f dB", bass * 0.5));
trebleSeek.setProgress(Math.max(0, Math.min(24, treble + 12)));
trebleValText.setText(String.format(Locale.US, "%+.1f dB", treble * 0.5));
subTrimSeek.setProgress(Math.max(0, Math.min(24, subTrim + 12)));
subTrimValText.setText(String.format(Locale.US, "%+.1f dB", subTrim * 0.5));
styleChip(btnPureDirect, isPureDirect);
styleChip(btnEnhancer, isEnhancer);
styleChip(btnAdaptiveDrc, isAdaptiveDrc);
styleChip(btnExtraBass, isExtraBass);
styleChip(btnHdmiOut1, isHdmiOut1);
styleChip(btnHdmiOut2, isHdmiOut2);
sleepStatusText.setText(sleepMinutes == 0 ? "SLEEP: OFF" : "SLEEP: " + sleepMinutes + "M");
dimmerStatusText.setText(dimmerLevel == 0 ? "DIMMER: AUTO" : "DIMMER: " + dimmerLevel);
});
} catch (Exception e) {
mainHandler.post(() -> {
statusText.setText("OFFLINE • TAP IP TO EDIT");
statusText.setTextColor(Color.parseColor("#FF7043"));
});
}
});
}
private JSONObject fetchJson(String urlStr) throws Exception {
URL url = new URL(urlStr);
HttpURLConnection conn = (HttpURLConnection) url.openConnection();
conn.setConnectTimeout(2500);
conn.setReadTimeout(2500);
conn.setRequestMethod("GET");
BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
StringBuilder sb = new StringBuilder();
String line;
while ((line = reader.readLine()) != null) sb.append(line);
reader.close();
conn.disconnect();
return new JSONObject(sb.toString());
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
private void styleChip(Button btn, boolean active) {
if (active) {
btn.setTextColor(Color.parseColor("#26C6DA"));
btn.setBackground(makeRoundDrawable("#132A33", "#26C6DA", dp(10), dp(1)));
} else {
btn.setTextColor(Color.parseColor("#8B949E"));
btn.setBackground(makeRoundDrawable("#21262D", "#333B47", dp(10), dp(1)));
}
}
private TextView makeSectionTitle(String text) {
TextView tv = new TextView(this);
tv.setText(text);
tv.setTextColor(Color.parseColor("#8B949E"));
tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
tv.setTypeface(Typeface.DEFAULT_BOLD);
tv.setPadding(0, 0, 0, dp(10));
return tv;
}
private TextView makeTabButton(String text) {
TextView tv = new TextView(this);
tv.setText(text);
tv.setGravity(Gravity.CENTER);
tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
tv.setTypeface(Typeface.DEFAULT_BOLD);
tv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
return tv;
}
private Button makeToggleChip(String text) {
Button btn = new Button(this);
btn.setText(text);
btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
btn.setTypeface(Typeface.DEFAULT_BOLD);
btn.setBackground(makeRoundDrawable("#21262D", "#333B47", dp(10), dp(1)));
btn.setTextColor(Color.parseColor("#8B949E"));
return btn;
}
private void addTwoChips(LinearLayout row, Button b1, Button b2) {
LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, dp(42), 1f);
p1.rightMargin = dp(4);
b1.setLayoutParams(p1);
LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, dp(42), 1f);
p2.leftMargin = dp(4);
b2.setLayoutParams(p2);
row.addView(b1);
row.addView(b2);
}
private TextView makeActionBox(String text, View.OnClickListener listener) {
TextView tv = new TextView(this);
tv.setText(text);
tv.setGravity(Gravity.CENTER);
tv.setTextColor(Color.parseColor("#D0D7DE"));
tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
tv.setTypeface(Typeface.DEFAULT_BOLD);
tv.setBackground(makeRoundDrawable("#21262D", "#38414E", dp(10), dp(1)));
tv.setOnClickListener(listener);
return tv;
}
private void showToast(String msg) {
mainHandler.post(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show());
}
private LinearLayout makeCardLayout(int topMarginPx) {
LinearLayout card = new LinearLayout(this);
card.setPadding(dp(16), dp(14), dp(16), dp(14));
card.setBackground(makeRoundDrawable("#161B22", "#262D38", dp(14), dp(1)));
LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
lp.topMargin = topMarginPx;
card.setLayoutParams(lp);
return card;
}
private Button makeRoundCircleButton(String label) {
Button btn = new Button(this);
btn.setText(label);
btn.setTextColor(Color.parseColor("#26C6DA"));
btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
btn.setBackground(makeCircleDrawable("#21262D", "#38414E", dp(1)));
btn.setLayoutParams(new LinearLayout.LayoutParams(dp(50), dp(50)));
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

