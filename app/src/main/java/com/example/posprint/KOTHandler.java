package com.example.posprint;

import static androidx.fragment.app.FragmentManager.TAG;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;

public class KOTHandler {

    Context context;
    JSONObject response, details;
    private static final String ESC_FONT_SIZE_LARGE = "\u001B" + "!" + (char) 26; // Large text
    private static final String ESC_FONT_SIZE_RESET = "\u001B" + "!" + (char) 0;
    public KOTHandler(MainActivity context, JSONObject response, JSONObject details) {

        this.context = context;
        this.response = response;
        this.details = details;
    }

    public void handleKOT() {
        try {
            // Loop through each detail object (e.g., "1", "6")
            for (Iterator<String> keyIterator = details.keys(); keyIterator.hasNext(); ) {
                String key = keyIterator.next();
                JSONObject objectDetails = details.getJSONObject(key);

                // Get the printer ID and fetch printer details
                int printerId = objectDetails.getInt("printer");
                JSONObject printerDetails = getPrinterDetails(printerId, response.getJSONArray("printers"));
                if (printerDetails == null) {
                    Log.e(TAG, "Printer details not found for printer ID: " + printerId);
                    continue; // Skip this object if printer details are missing
                }

                // Extract printer IP and port
                String printerIP = printerDetails.optString("ip");
                int printerPort = Integer.parseInt(printerDetails.optString("port", "9100")); // Default to 9100 if port is not found

                // Format the text for the current detail object
                String formattedText = formatKOTText(response, objectDetails);

                // Create a new PrintConnection instance and execute
                PrintConnection printConnection = new PrintConnection(printerIP, printerPort, formattedText);
                printConnection.execute();

            }
        } catch (Exception e) {
            Log.e(TAG, "Error handling KOT", e);
        }
    }

    private String formatKOTText(JSONObject response, JSONObject objectDetails) {
        StringBuilder formattedText = new StringBuilder();

        try {
            // Extract printer settings
            JSONArray printersSettings = response.optJSONArray("printers_settings");
            String printType = response.optString("print_type", "KOT");
            String invoice = printersSettings != null && printersSettings.length() > 0
                    ? printersSettings.getJSONObject(0).optString("invoice", "N/A")
                    : "N/A";
            String updatedAt = printersSettings != null && printersSettings.length() > 0
                    ? printersSettings.getJSONObject(0).optString("updated_at", "N/A")
                    : "N/A";

            JSONObject orderDetails = objectDetails.getJSONObject("order_details");


            // Add header information
            formattedText.append(ESC_FONT_SIZE_LARGE).append(centerText(printType + " :Kitchen")).append(ESC_FONT_SIZE_RESET).append("\n");
            formattedText.append(centerText("Invoice No:" + ESC_FONT_SIZE_LARGE+"#"+orderDetails.optString("order_no"))).append("\n")
                    .append(centerText(orderDetails.optString("order_type"))).append("\n").append(ESC_FONT_SIZE_RESET);

            formattedText.append("-".repeat(40) + "\n");

            // Add order details

            formattedText
                    .append("\ndate: ").append(orderDetails.optString("order_time"))
                    .append("\nServed by: Waiter").append("\n")
                    .append(ESC_FONT_SIZE_LARGE).append("\nTABLE: ").append(orderDetails.optString("tableno")).append(ESC_FONT_SIZE_RESET)
                    .append("\nSeats: ").append(orderDetails.optString("table_seats"))
                    .append("\n");
            formattedText.append("-".repeat(40) + "\n");

            // Add categories and items
            JSONObject categories = objectDetails.getJSONObject("categories");
            for (Iterator<String> catIterator = categories.keys(); catIterator.hasNext(); ) {
                String category = catIterator.next();
                JSONObject items = categories.getJSONObject(category);

                formattedText.append(ESC_FONT_SIZE_LARGE).append(centerText(category)).append(ESC_FONT_SIZE_RESET).append("\n");
                formattedText.append("-".repeat(40)+ "\n");
                for (Iterator<String> itemIterator = items.keys(); itemIterator.hasNext(); ) {
                    String itemId = itemIterator.next();
                    JSONObject item = items.getJSONObject(itemId);

                    formattedText.append(ESC_FONT_SIZE_LARGE).append(item.optString("quantity")).append(" x ").append(item.optString("item")).append(ESC_FONT_SIZE_RESET).append("\n");
                }
                formattedText.append("\n"+"-".repeat(40)+"\n");
            }

            formattedText.append("Special Instruction: "+ orderDetails.optString("instruction")).append("\n").append("-".repeat(40)+"\n");

        } catch (Exception e) {
            Log.e(TAG, "Error formatting KOT text", e);
        }

        return formattedText.toString();
    }

    private JSONObject getPrinterDetails(int printerId, JSONArray printersArray) {
        for (int i = 0; i < printersArray.length(); i++) {
            try {
                JSONObject printer = printersArray.getJSONObject(i);
                if (printer.getInt("id") == printerId) {
                    return printer;
                }
            } catch (JSONException e) {
                Log.e("API", "Error fetching printer details", e);
            }
        }
        return null; // If no matching printer is found
    }

    private String centerText(String text) {
        int lineLength = 40;
        int spaces = (lineLength - text.length()) / 2;
        return " ".repeat(spaces) + text + " ".repeat(spaces);
    }
}
