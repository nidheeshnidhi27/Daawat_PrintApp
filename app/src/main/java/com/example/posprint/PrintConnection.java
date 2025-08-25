package com.example.posprint;

import android.os.AsyncTask;
import android.util.Log;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;

public class PrintConnection extends AsyncTask<Void, Void, Boolean> {

    private String printerIp;
    private int printerPort;
    private String textToPrint;

    public PrintConnection(String printerIp, int printerPort, String textToPrint) {
        this.printerIp = printerIp;
        this.printerPort = printerPort;
        this.textToPrint = textToPrint;
    }

    @Override
    protected Boolean doInBackground(Void... voids) {
        Socket socket = null;
        OutputStream outputStream = null;

        try {
            InetAddress printerAddress = InetAddress.getByName(printerIp);
            socket = new Socket(printerAddress, printerPort);
            outputStream = socket.getOutputStream();

            // Append the paper cut command
            String paperCutCommand = "\u001DVA0"; // Full cut command
            String finalTextToPrint = textToPrint + paperCutCommand;

            outputStream.write(finalTextToPrint.getBytes());
            outputStream.flush();

            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } finally {
            try {
                if (outputStream != null) {
                    outputStream.close();
                }
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    protected void onPostExecute(Boolean result) {
        if (result) {
            Log.d("Printer", "Successfully printed!");
        } else {
            Log.e("Printer", "Error occurred while printing.");
        }
    }
}
