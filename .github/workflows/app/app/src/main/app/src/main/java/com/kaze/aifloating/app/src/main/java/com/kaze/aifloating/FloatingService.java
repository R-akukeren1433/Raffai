
package com.kaze.aifloating;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.drawable.GradientDrawable;

public class FloatingService extends Service {

    private WindowManager wm;
    private TextView bubble;
    private LinearLayout chatWindow;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams chatParams;
    private boolean chatVisible = false;

    private int chatWidth = 900;
    private int chatHeight = 1100;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onCreate() {
        super.onCreate();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        createNotification();
        createBubble();
    }

    private void createNotification() {
        String channel = "raffai_service";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel nc = new NotificationChannel(
                channel,
                "RaffAI Floating Service",
                NotificationManager.IMPORTANCE_LOW
            );

            NotificationManager nm =
                getSystemService(NotificationManager.class);

            nm.createNotificationChannel(nc);
        }

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, channel);
        } else {
            builder = new Notification.Builder(this);
        }

        builder.setContentTitle("RaffAI aktif")
            .setContentText("Floating AI siap digunakan")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true);

        startForeground(1001, builder.build());
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }

    private WindowManager.LayoutParams createParams(
        int width,
        int height,
        int gravity
    ) {
        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        return new WindowManager.LayoutParams(
            width,
            height,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );
    }

    private void createBubble() {
        bubble = new TextView(this);

        bubble.setText("AI");
        bubble.setTextColor(Color.WHITE);
        bubble.setTextSize(17);
        bubble.setTypeface(null, Typeface.BOLD);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(background(Color.rgb(90, 65, 220), 50));

        bubbleParams = createParams(
            dp(58),
            dp(58),
            Gravity.TOP | Gravity.START
        );

        bubbleParams.x = dp(20);
        bubbleParams.y = dp(180);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        startX = bubbleParams.x;
                        startY = bubbleParams.y;
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;

                        if (Math.abs(dx) > dp(5) ||
                            Math.abs(dy) > dp(5)) {
                            moved = true;
                        }

                        bubbleParams.x = startX + (int) dx;
                        bubbleParams.y = startY + (int) dy;

                        wm.updateViewLayout(bubble, bubbleParams);
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!moved) showChat();
                        return true;
                }

                return false;
            }
        });

        wm.addView(bubble, bubbleParams);
    }

    private void showChat() {
        if (chatVisible) return;

        chatVisible = true;

        bubble.setVisibility(View.GONE);

        chatWindow = new LinearLayout(this);
        chatWindow.setOrientation(LinearLayout.VERTICAL);
        chatWindow.setBackground(background(
            Color.rgb(22, 22, 32), 18
        ));

        TextView header = new TextView(this);
        header.setText("  RAFFAI                     —     ×");
        header.setTextColor(Color.WHITE);
        header.setTextSize(16);
        header.setTypeface(null, Typeface.BOLD);
        header.setPadding(dp(12), dp(16), dp(12), dp(16));
        header.setBackground(background(
            Color.rgb(40, 40, 58), 14
        ));

        chatWindow.addView(header);

        WebView web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(
            new AndroidBridge(),
            "AndroidBridge"
        );

        web.loadUrl("file:///android_asset/index.html");

        chatWindow.addView(web, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        TextView resize = new TextView(this);
        resize.setText("        ◢");
        resize.setTextColor(Color.LTGRAY);
        resize.setGravity(Gravity.RIGHT);
        resize.setTextSize(20);
        resize.setPadding(dp(8), dp(5), dp(12), dp(5));

        chatWindow.addView(resize);

        chatParams = createParams(
            chatWidth,
            chatHeight,
            Gravity.CENTER
        );

        chatParams.flags =
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;

        if (Build.VERSION.SDK_INT >= 26) {
            chatParams.type =
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }

        wm.addView(chatWindow, chatParams);

        header.setOnTouchListener(new View.OnTouchListener() {
            float x, y;
            int sx, sy;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    x = e.getRawX();
                    y = e.getRawY();
                    sx = chatParams.x;
                    sy = chatParams.y;
                    return true;
                }

                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    chatParams.x = sx + (int)(e.getRawX() - x);
                    chatParams.y = sy + (int)(e.getRawY() - y);
                    wm.updateViewLayout(chatWindow, chatParams);
                    return true;
                }

                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (Math.abs(e.getRawX() - x) < dp(5) &&
                        Math.abs(e.getRawY() - y) < dp(5)) {
                        minimizeChat();
                    }
                    return true;
                }

                return true;
            }
        });

        resize.setOnTouchListener(new View.OnTouchListener() {
            float x, y;
            int sw, sh;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    x = e.getRawX();
                    y = e.getRawY();
                    sw = chatParams.width;
                    sh = chatParams.height;
                    return true;
                }

                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    chatParams.width = Math.max(
                        dp(260),
                        sw + (int)(e.getRawX() - x)
                    );

                    chatParams.height = Math.max(
                        dp(300),
                        sh + (int)(e.getRawY() - y)
                    );

                    wm.updateViewLayout(chatWindow, chatParams);
                    return true;
                }

                return true;
            }
        });
    }

    private void minimizeChat() {
        if (chatWindow != null) {
            wm.removeView(chatWindow);
            chatWindow = null;
        }

        chatVisible = false;
        bubble.setVisibility(View.VISIBLE);
    }

    public class AndroidBridge {
        @JavascriptInterface
        public void copyText(String text) {
            ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                    Context.CLIPBOARD_SERVICE
                );

            clipboard.setPrimaryClip(
                ClipData.newPlainText("RaffAI", text)
            );
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (chatWindow != null) wm.removeView(chatWindow);
        if (bubble != null) wm.removeView(bubble);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
