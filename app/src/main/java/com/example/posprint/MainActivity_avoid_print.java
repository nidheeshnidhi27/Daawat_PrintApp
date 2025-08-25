package com.example.posprint;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;
import com.dantsu.escposprinter.EscPosPrinter;
import com.dantsu.escposprinter.connection.tcp.TcpConnection;

import java.io.IOException;
import java.net.InetAddress;

import pl.droidsonroids.gif.GifDrawable;
import pl.droidsonroids.gif.GifImageView;

public class MainActivity_avoid_print extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private RequestQueue requestQueue;
    private String formattedText = "";
    private boolean alreadyPrinted = false; // Add this


    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_mintoo);

        initViews();
        handlePrintIntent(getIntent());

        /*String formattedText = getIntent().getStringExtra("formattedText");
        if (formattedText != null && !formattedText.isEmpty()) {
            printFormattedText(formattedText);
        }*/
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent); // Important: update current intent
        handlePrintIntent(intent); // New intent received
    }

    private void handlePrintIntent(Intent intent) {
        if (intent == null || alreadyPrinted) return;

        String text = intent.getStringExtra("formattedText");
        if (text != null && !text.isEmpty()) {
            formattedText = text;
            alreadyPrinted = true; // Mark as printed
            printFormattedText(formattedText);
        }
    }

    private void initViews() {
        GifImageView gifImageView = findViewById(R.id.gifImageView);
        try {
            gifImageView.setImageDrawable(new GifDrawable(getResources(), R.drawable.loadingdots));
        } catch (IOException e) {
            e.printStackTrace();
        }
        requestQueue = Volley.newRequestQueue(this);
    }

    private void printFormattedText(String formattedText) {
        new Thread(() -> {
            try {
                if (!isPrinterReachable("192.168.1.100", 3000)) {
                    runOnUiThread(() -> showReconnectDialog(formattedText));
                    return;
                }

                int retries = 3;
                boolean success = false;

                while (retries-- > 0 && !success) {
                    try {
                        TcpConnection connection = PrinterConnectionManager.getConnection();

                        EscPosPrinter printer = new EscPosPrinter(
                                connection,
                                203,
                                48f,
                                46
                        );

                        printer.printFormattedTextAndCut(formattedText, 30f);
                        success = true;

                        runOnUiThread(() -> Toast.makeText(MainActivity_avoid_print.this, "Print Successful!", Toast.LENGTH_SHORT).show());
                        finish();

                    } catch (Exception e) {
                        Log.e(TAG, "Retry " + (2 - retries) + ": Error printing: " + e.getMessage(), e);
                        Thread.sleep(1000);
                    }
                }

                if (!success) {
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity_avoid_print.this, "Printing failed after multiple attempts.", Toast.LENGTH_LONG).show()
                    );
                }

            } catch (Exception e) {
                Log.e(TAG, "Unexpected error: " + e.getMessage(), e);
                runOnUiThread(() ->
                        Toast.makeText(MainActivity_avoid_print.this, "Unexpected error: " + e.getMessage(), Toast.LENGTH_LONG).show()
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
                    Toast.makeText(MainActivity_avoid_print.this, "Printing cancelled.", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        PrinterConnectionManager.closeConnection();
    }
}
