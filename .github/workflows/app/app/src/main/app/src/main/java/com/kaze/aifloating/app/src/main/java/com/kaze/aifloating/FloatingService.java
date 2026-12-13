
package com.kaze.aifloating;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.Context;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.widget.LinearLayout;
import android.widget.TextView;

public class FloatingService extends Service {

    private WindowManager windowManager;

    private TextView bubble;
    private LinearLayout chatWindow;
    private WebView webView;

    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams chatParams;

    private boolean chatVisible = false;

    private int chatWidth;
    private int chatHeight;

    private static final String CHANNEL_ID = "raffai_channel";

    private int dp(float value) {
        return (int) (
            value * getResources()
            .getDisplayMetrics().density
        );
    }

    @Override
    public void onCreate() {
        super.onCreate();

        windowManager = (WindowManager)
            getSystemService(WINDOW_SERVICE);

        chatWidth = dp(320);
        chatHeight = dp(440);

        startForegroundNotification();

        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        createBubble();
    }

    private void startForegroundNotification() {

        NotificationManager manager =
            (NotificationManager)
            getSystemService(NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                new NotificationChannel(
                    CHANNEL_ID,
                    "RaffAI Service",
                    NotificationManager.IMPORTANCE_LOW
                );

            channel.setDescription(
                "Floating AI sedang berjalan"
            );

            manager.createNotificationChannel(channel);
        }

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(
                this,
                CHANNEL_ID
            );
        } else {
            builder = new Notification.Builder(this);
        }

        Notification notification = builder
            .setContentTitle("RaffAI Aktif")
            .setContentText("Floating AI siap digunakan")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setOngoing(true)
            .build();

        if (Build.VERSION.SDK_INT >= 29) {

            startForeground(
                1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            );

        } else {

            startForeground(1, notification);
        }
    }

    private GradientDrawable makeBackground(
        int color,
        int radius
    ) {

        GradientDrawable drawable =
            new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int getWindowType() {

        if (Build.VERSION.SDK_INT >= 26) {
            return WindowManager.LayoutParams
                .TYPE_APPLICATION_OVERLAY;
        }

        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void createBubble() {

        bubble = new TextView(this);

        bubble.setText("AI");
        bubble.setTextSize(17);
        bubble.setTextColor(Color.WHITE);
        bubble.setTypeface(null, Typeface.BOLD);
        bubble.setGravity(Gravity.CENTER);

        bubble.setBackground(
            makeBackground(
                Color.rgb(115, 80, 230),
                100
            )
        );

        bubbleParams =
            new WindowManager.LayoutParams(
                dp(58),
                dp(58),
                getWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            );

        bubbleParams.gravity =
            Gravity.TOP | Gravity.START;

        bubbleParams.x = dp(15);
        bubbleParams.y = dp(180);

        bubble.setOnTouchListener(
            new View.OnTouchListener() {

                float startX;
                float startY;

                int initialX;
                int initialY;

                boolean moved;

                @Override
                public boolean onTouch(
                    View view,
                    MotionEvent event
                ) {

                    switch (event.getAction()) {

                        case MotionEvent.ACTION_DOWN:

                            startX = event.getRawX();
                            startY = event.getRawY();

                            initialX = bubbleParams.x;
                            initialY = bubbleParams.y;

                            moved = false;

                            return true;

                        case MotionEvent.ACTION_MOVE:

                            float dx =
                                event.getRawX() - startX;

                            float dy =
                                event.getRawY() - startY;

                            if (
                                Math.abs(dx) > dp(5) ||
                                Math.abs(dy) > dp(5)
                            ) {
                                moved = true;
                            }

                            bubbleParams.x =
                                initialX + (int) dx;

                            bubbleParams.y =
                                initialY + (int) dy;

                            windowManager.updateViewLayout(
                                bubble,
                                bubbleParams
                            );

                            return true;

                        case MotionEvent.ACTION_UP:

                            if (!moved) {
                                showChatWindow();
                            }

                            return true;
                    }

                    return true;
                }
            }
        );

        windowManager.addView(
            bubble,
            bubbleParams
        );
    }

    private void showChatWindow() {

        if (chatVisible) return;

        chatVisible = true;

        bubble.setVisibility(View.GONE);

        chatWindow = new LinearLayout(this);

        chatWindow.setOrientation(
            LinearLayout.VERTICAL
        );

        chatWindow.setBackground(
            makeBackground(
                Color.rgb(19, 19, 29),
                18
            )
        );

        createHeader();
        createWebView();
        createResizeHandle();

        chatParams =
            new WindowManager.LayoutParams(
                chatWidth,
                chatHeight,
                getWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            );

        chatParams.gravity = Gravity.CENTER;

        chatParams.softInputMode =
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE |
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;

        windowManager.addView(
            chatWindow,
            chatParams
        );
    }

    private void createHeader() {

        LinearLayout header = new LinearLayout(this);

        header.setOrientation(
            LinearLayout.HORIZONTAL
        );

        header.setGravity(Gravity.CENTER_VERTICAL);

        header.setPadding(
            dp(12),
            dp(10),
            dp(12),
            dp(10)
        );

        header.setBackground(
            makeBackground(
                Color.rgb(43, 38, 65),
                15
            )
        );

        TextView title = new TextView(this);

        title.setText("✦ RAFFAI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);

        header.addView(
            title,
            new LinearLayout.LayoutParams(
                0,
                dp(42),
                1
            )
        );

        TextView minimize = new TextView(this);

        minimize.setText("MINIMIZE");
        minimize.setTextColor(
            Color.rgb(190, 170, 255)
        );

        minimize.setTextSize(11);
        minimize.setGravity(Gravity.CENTER);

        header.addView(minimize);

        minimize.setOnClickListener(v -> minimizeChat());

        header.setOnTouchListener(
            new View.OnTouchListener() {

                float startX;
                float startY;

                int initialX;
                int initialY;

                boolean dragging;

                @Override
                public boolean onTouch(
                    View view,
                    MotionEvent event
                ) {

                    switch (event.getAction()) {

                        case MotionEvent.ACTION_DOWN:

                            startX = event.getRawX();
                            startY = event.getRawY();

                            initialX = chatParams.x;
                            initialY = chatParams.y;

                            dragging = false;

                            return true;

                        case MotionEvent.ACTION_MOVE:

                            float dx =
                                event.getRawX() - startX;

                            float dy =
                                event.getRawY() - startY;

                            if (
                                Math.abs(dx) > dp(5) ||
                                Math.abs(dy) > dp(5)
                            ) {
                                dragging = true;
                            }

                            if (dragging) {

                                chatParams.x =
                                    initialX + (int) dx;

                                chatParams.y =
                                    initialY + (int) dy;

                                windowManager.updateViewLayout(
                                    chatWindow,
                                    chatParams
                                );
                            }

                            return true;

                        case MotionEvent.ACTION_UP:

                            if (!dragging) {
                                minimizeChat();
                            }

                            return true;
                    }

                    return true;
                }
            }
        );

        chatWindow.addView(
            header,
            new LinearLayout.LayoutParams(
                -1,
                dp(55)
            )
        );
    }

    private void createWebView() {

        webView = new WebView(this);

        webView.setBackgroundColor(
            Color.TRANSPARENT
        );

        WebSettings settings =
            webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.setWebViewClient(
            new WebViewClient()
        );

        webView.addJavascriptInterface(
            new AndroidBridge(),
            "AndroidBridge"
        );

        chatWindow.addView(
            webView,
            new LinearLayout.LayoutParams(
                -1,
                0,
                1
            )
        );

        webView.loadUrl(
            "file:///android_asset/index.html"
        );
    }

    private void createResizeHandle() {

        TextView handle = new TextView(this);

        handle.setText("◢");
        handle.setTextSize(21);
        handle.setTextColor(Color.LTGRAY);
        handle.setGravity(Gravity.RIGHT);

        handle.setPadding(
            dp(10),
            dp(4),
            dp(12),
            dp(8)
        );

        chatWindow.addView(
            handle,
            new LinearLayout.LayoutParams(
                -1,
                dp(38)
            )
        );

        handle.setOnTouchListener(
            new View.OnTouchListener() {

                float startX;
                float startY;

                int initialWidth;
                int initialHeight;

                @Override
                public boolean onTouch(
                    View view,
                    MotionEvent event
                ) {

                    switch (event.getAction()) {

                        case MotionEvent.ACTION_DOWN:

                            startX = event.getRawX();
                            startY = event.getRawY();

                            initialWidth = chatParams.width;
                            initialHeight = chatParams.height;

                            return true;

                        case MotionEvent.ACTION_MOVE:

                            int maxWidth =
                                getResources()
                                .getDisplayMetrics().widthPixels;

                            int maxHeight =
                                getResources()
                                .getDisplayMetrics().heightPixels;

                            chatParams.width = Math.max(
                                dp(260),
                                Math.min(
                                    maxWidth - dp(20),
                                    initialWidth +
                                    (int) (
                                        event.getRawX() - startX
                                    )
                                )
                            );

                            chatParams.height = Math.max(
                                dp(300),
                                Math.min(
                                    maxHeight - dp(40),
                                    initialHeight +
                                    (int) (
                                        event.getRawY() - startY
                                    )
                                )
                            );

                            windowManager.updateViewLayout(
                                chatWindow,
                                chatParams
                            );

                            return true;

                        case MotionEvent.ACTION_UP:
                            return true;
                    }

                    return true;
                }
            }
        );
    }

    private void minimizeChat() {

        if (!chatVisible) return;

        if (webView != null) {

            InputMethodManager imm =
                (InputMethodManager)
                getSystemService(INPUT_METHOD_SERVICE);

            imm.hideSoftInputFromWindow(
                webView.getWindowToken(),
                0
            );
        }

        if (chatWindow != null) {

            windowManager.removeView(chatWindow);

            chatWindow = null;
            webView = null;
        }

        chatVisible = false;

        if (bubble != null) {
            bubble.setVisibility(View.VISIBLE);
        }
    }

    public class AndroidBridge {

        @JavascriptInterface
        public void copyText(String text) {

            ClipboardManager clipboard =
                (ClipboardManager)
                getSystemService(
                    Context.CLIPBOARD_SERVICE
                );

            clipboard.setPrimaryClip(
                ClipData.newPlainText(
                    "RaffAI",
                    text
                )
            );
        }
    }

    @Override
    public int onStartCommand(
        Intent intent,
        int flags,
        int startId
    ) {
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {

        if (chatWindow != null) {
            windowManager.removeView(chatWindow);
            chatWindow = null;
        }

        if (bubble != null) {
            windowManager.removeView(bubble);
            bubble = null;
        }

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
