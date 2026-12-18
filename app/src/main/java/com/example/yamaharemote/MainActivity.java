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
        muteBtn.setOnClickListener(v -> sendApiCommand("setMute?enable=" + (!isMuted)));
