package com.example.posprint;

import com.dantsu.escposprinter.connection.tcp.TcpConnection;

import java.io.IOException;

public class PrinterConnectionManager {
    private static TcpConnection connection;
    private static final String PRINTER_IP = "192.168.1.100";
    private static final int PRINTER_PORT = 9100;
    private static final int TIMEOUT = 10000;

    public static TcpConnection getConnection() throws IOException {
        if (connection == null || !connection.isConnected()) {
            connection = new TcpConnection(PRINTER_IP, PRINTER_PORT, TIMEOUT);
        }
        return connection;
    }

    public static void closeConnection() {
        if (connection != null) {
            connection.disconnect();
            connection = null;
        }
    }
}
