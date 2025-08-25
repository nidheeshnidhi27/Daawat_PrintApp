package com.example.posprint;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;
import com.dantsu.escposprinter.EscPosPrinter;
import com.dantsu.escposprinter.connection.tcp.TcpConnection;

import java.io.IOException;
import java.net.InetAddress;

import pl.droidsonroids.gif.GifDrawable;
import pl.droidsonroids.gif.GifImageView;

import android.content.SharedPreferences;

import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private RequestQueue requestQueue;

    private EditText etIp, etPort;
    private LinearLayout ipPortLayout;
    private String savedIp;
    private int savedPort;
    TextView tvPrinterInfo;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_mintoo);

        initViews();
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

    }

    private void initViews() {
        GifImageView gifImageView = findViewById(R.id.gifImageView);
        ipPortLayout = findViewById(R.id.ipPortLayout);
        etIp = findViewById(R.id.etIp);
        etPort = findViewById(R.id.etPort);
        tvPrinterInfo = findViewById(R.id.tvPrinterInfo);
        Button saveBtn = findViewById(R.id.saveBtn);

        try {
            gifImageView.setImageDrawable(new GifDrawable(getResources(), R.drawable.loadingdots));
        } catch (IOException e) {
            e.printStackTrace();
        }

        requestQueue = Volley.newRequestQueue(this);

        SharedPreferences prefs = getSharedPreferences("PrinterPrefs", MODE_PRIVATE);
        savedIp = prefs.getString("printer_ip", "");
        savedPort = prefs.getInt("printer_port", 0);

        String formattedText = getIntent().getStringExtra("formattedText");

        if (!savedIp.isEmpty() && savedPort != 0) {
            ipPortLayout.setVisibility(View.GONE);
            tvPrinterInfo.setText("Printer IP: " + savedIp + " | Port: " + savedPort);
            if (formattedText != null && !formattedText.isEmpty()) {
                printFormattedText(formattedText);
            }
        } else {
            ipPortLayout.setVisibility(View.VISIBLE);
            tvPrinterInfo.setText("Printer IP: Not Set");
            saveBtn.setOnClickListener(v -> {
                savePrinterSettings();
                // Now trigger print only after IP/Port saved
                if (formattedText != null && !formattedText.isEmpty()) {
                    printFormattedText(formattedText);
                }
            });
        }
    }

    private void savePrinterSettings() {
        String ip = etIp.getText().toString().trim();
        String portStr = etPort.getText().toString().trim();

        if (ip.isEmpty() || portStr.isEmpty()) {
            Toast.makeText(this, "Enter both IP and Port", Toast.LENGTH_SHORT).show();
            return;
        }

        int port = Integer.parseInt(portStr);

        SharedPreferences.Editor editor = getSharedPreferences("PrinterPrefs", MODE_PRIVATE).edit();
        editor.putString("printer_ip", ip);
        editor.putInt("printer_port", port);
        editor.apply();

        Toast.makeText(this, "Saved. Restarting...", Toast.LENGTH_SHORT).show();
        recreate();
    }

    private void printFormattedText(String formattedText) {
        new Thread(() -> {
            try {
                String ip = savedIp;
                int port = savedPort;

                if (!isPrinterReachable(ip, 3000)) {
                    runOnUiThread(() -> showReconnectDialog(formattedText));
                    return;
                }
                int retries = 3;
                boolean success = false;
                while (retries-- > 0 && !success) {
                    try {
                        TcpConnection connection = new TcpConnection(ip, port, 10000);
                        EscPosPrinter printer = new EscPosPrinter(connection, 203, 48f, 46);
                        printer.printFormattedTextAndCut(formattedText, 30f);
                        success = true;
                        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Print Successful!", Toast.LENGTH_SHORT).show());
                        finish();
                    } catch (Exception e) {
                        Log.e(TAG, "Retry " + (2 - retries) + ": Error printing: " + e.getMessage(), e);
                        Thread.sleep(1000);
                    }
                }
                if (!success) {
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity.this, "Printing failed after multiple attempts.", Toast.LENGTH_LONG).show()
                    );
                }
            } catch (Exception e) {
                Log.e(TAG, "Unexpected error: " + e.getMessage(), e);
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "Unexpected error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }
    private boolean isPrinterReachable(String ip, int timeoutMs) {
        try {
            InetAddress address = InetAddress.getByName(ip);
            return address.isReachable(timeoutMs);
        } catch (IOException e) {
            Log.e(TAG, "Printer not reachable: " + e.getMessage());
            return false;
        }
    }
    private void showReconnectDialog(String formattedText) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Printer Unreachable")
                .setMessage("The printer is not reachable. Do you want to try again?")
                .setCancelable(false)
                .setPositiveButton("Retry", (dialog, which) -> printFormattedText(formattedText))
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                    Toast.makeText(MainActivity.this, "Printing cancelled.", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        PrinterConnectionManager.closeConnection();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.change_ip_port) {
            SharedPreferences.Editor editor = getSharedPreferences("PrinterPrefs", MODE_PRIVATE).edit();
            editor.clear();
            editor.apply();
            recreate();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}