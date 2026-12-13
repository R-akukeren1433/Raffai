
package com.kaze.aifloating;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQUEST_NOTIFICATION = 100;
    private static final int REQUEST_OVERLAY = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        createInterface();

        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                    new String[]{
                        Manifest.permission.POST_NOTIFICATIONS
                    },
                    REQUEST_NOTIFICATION
                );
            }
        }
    }

    private void createInterface() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(35, 35, 35, 35);
        layout.setBackgroundColor(0xFF151520);

        TextView title = new TextView(this);
        title.setText("✦ RAFFAI");
        title.setTextSize(30);
        title.setTextColor(0xFFB49AFF);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 35);

        Button activate = new Button(this);
        activate.setText("Aktifkan raffai");

        Button deactivate = new Button(this);
        deactivate.setText("Matikan raffai");

        layout.addView(title);

        layout.addView(activate,
            new LinearLayout.LayoutParams(
                -1, 65
            )
        );

        layout.addView(deactivate,
            new LinearLayout.LayoutParams(
                -1, 65
            )
        );

        setContentView(layout);

        activate.setOnClickListener(v -> activateService());

        deactivate.setOnClickListener(v -> {
            stopService(
                new Intent(
                    MainActivity.this,
                    FloatingService.class
                )
            );

            Toast.makeText(
                this,
                "RaffAI berhasil dimatikan",
                Toast.LENGTH_SHORT
            ).show();
        });
    }

    private void activateService() {

        if (!Settings.canDrawOverlays(this)) {

            Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
            );

            startActivityForResult(
                intent,
                REQUEST_OVERLAY
            );

            return;
        }

        try {
            Intent serviceIntent = new Intent(
                this,
                FloatingService.class
            );

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }

            Toast.makeText(
                this,
                "RaffAI sedang diaktifkan",
                Toast.LENGTH_SHORT
            ).show();

            finish();

        } catch (SecurityException | IllegalStateException e) {

            Toast.makeText(
                this,
                "Gagal mengaktifkan: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_OVERLAY) {

            if (Settings.canDrawOverlays(this)) {
                activateService();
            } else {
                Toast.makeText(
                    this,
                    "Izin overlay belum diberikan",
                    Toast.LENGTH_SHORT
                ).show();
            }
        }
    }
}
