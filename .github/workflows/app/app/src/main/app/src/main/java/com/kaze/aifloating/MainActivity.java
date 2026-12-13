package com.kaze.aifloating;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(50, 50, 50, 50);

        TextView title = new TextView(this);
        title.setText("raffai - Floating AI Overlay\n");
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);

        Button btnStart = new Button(this);
        btnStart.setText("Aktifkan raffai");
        btnStart.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin 'Tampilkan di atas aplikasi lain' untuk raffai!", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                Intent serviceIntent = new Intent(this, FloatingService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent);
                } else {
                    startService(serviceIntent);
                }
                Toast.makeText(this, "raffai aktif! Buka Roblox sekarang.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        Button btnStop = new Button(this);
        btnStop.setText("Matikan raffai");
        btnStop.setOnClickListener(v -> {
            stopService(new Intent(this, FloatingService.class));
            Toast.makeText(this, "raffai dimatikan.", Toast.LENGTH_SHORT).show();
        });

        layout.addView(title);
        layout.addView(btnStart);
        layout.addView(btnStop);
        setContentView(layout);
    }
}
