package com.example.posprint;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

public class InvoiceHandler {
    private static final String TAG = "InvoiceHandler";
    private Context context;
    private JSONObject data;
    private JSONArray outlets, details;
    private String printerIP;
    private int printerPort;
    int totalItems = 0;

    private static final String ESC_FONT_SIZE_LARGE = "\u001B" + "!" + (char) 26;
    private static final String ESC_FONT_SIZE_RESET = "\u001B" + "!" + (char) 0;
    private static final String ESC_FONT_SIZE_MEDIUM = "\u001B" + "!" + (char) 12;

    int lineLength = 30;
    String giveAmtLabel = "Given Amount: ";
    String subtotalLabel = "Subtotal: ";
    String bagFeeLabel = "Bag Charge: ";
    String discountLabel = "Discount: ";
    String deliveryLabel = "Delivery Fee: ";
    String totalPayLabel = "TOTAL: ";
    String changeAmtLabel = "Change Amount: ";
    String totalItemLabel = "Total Item(s): ";
    String payModeLabel = "Payment Mode: ";

    private static final String SET_CODE_PAGE_CP858 = "\u001B\u0074\u0013"; // ESC t 19 for CP858

    public InvoiceHandler(MainActivity context, JSONObject data, JSONArray outlets, JSONArray details, String printerIP, int printerPort, int lineLength) {
        this.context = context;
        this.data = data;
        this.outlets = outlets;
        this.details = details;
        this.printerIP = printerIP;
        this.printerPort = printerPort;
        this.lineLength = lineLength;
    }

    String formatInvoiceText() {
        StringBuilder formattedText = new StringBuilder();

        try {
            formattedText.append(SET_CODE_PAGE_CP858);
            if (outlets.length() > 0) {
                JSONObject outlet = outlets.getJSONObject(0);
                String outletName = outlet.getString("name");
                String outletPhone = outlet.getString("phone");
                String outletAddress = outlet.getString("address");

                formattedText.append(ESC_FONT_SIZE_LARGE);
                formattedText.append(centerText(outletName)).append("\n");
                formattedText.append(ESC_FONT_SIZE_RESET);
                formattedText.append(ESC_FONT_SIZE_MEDIUM);
                formattedText.append(centerText(outletAddress)).append("\n");
                formattedText.append(centerText("Phone: " + outletPhone)).append("\n");

                String invoice = data.getString("id");
                formattedText.append(centerText("Invoice No:" + ESC_FONT_SIZE_LARGE + "#" + invoice)).append("\n");
                formattedText.append(ESC_FONT_SIZE_RESET);
                String type = data.getString("order_type");
                formattedText.append(ESC_FONT_SIZE_LARGE).append(centerText(type));
                formattedText.append(ESC_FONT_SIZE_RESET);

                formattedText.append("\n" + "-".repeat((int) lineLength) + "\n");
            }

            String orderTime = data.getString("order_time"); // "2025-06-06 06:51:53"

            // Parse the original date string
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = inputFormat.parse(orderTime);

            // Format to desired output
            SimpleDateFormat outputFormat = new SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault());
            String formattedDate = outputFormat.format(date);

            formattedText.append("Date: ").append(formattedDate).append("\n");

//            formattedText.append("Date: ").append(data.getString("order_time")).append("\n");
            formattedText.append("Customer: ").append(data.getString("firstname")).append("\n");
            formattedText.append("Address: ").append(data.getString("address")).append("\n");

            formattedText.append("\n" + "-".repeat((int) lineLength) + "\n");
            formattedText.append(ESC_FONT_SIZE_MEDIUM).append(centerText("Items")).append(ESC_FONT_SIZE_RESET).append("\n");

//            int lineSpace = lineLength - 5;
            for (int i = 0; i < details.length(); i++) {
                JSONObject item = details.getJSONObject(i);

                formattedText.append(ESC_FONT_SIZE_MEDIUM);

                String itemName = item.optString("item", "Item");
                String quantity = item.optString("quantity", "1");
                double amount = Double.parseDouble(item.optString("amount", "0.00"));

                double unitPrice = amount / Double.parseDouble(quantity);

                double total = Double.parseDouble(quantity) * unitPrice;

//                String quantityAmount = quantity + " X " + String.format("%.2f", amount);String.format("%.2f", unitPrice);
                String quantityAmount = quantity + " X " + String.format("%.2f", unitPrice);
                String totalString = "£" + String.format("%.2f", total);

                int lineSpace = lineLength - 5;
                int totalLength = quantityAmount.length() + totalString.length();
                int padding = Math.max(lineSpace - totalLength, 1);

                formattedText.append(itemName).append("\n");
                formattedText.append(quantityAmount)
                        .append(" ".repeat(padding))
                        .append(totalString)
                        .append("\n\n");

                totalItems += Integer.parseInt(quantity);

                formattedText.append(ESC_FONT_SIZE_RESET);
            }

            formattedText.append("-".repeat((int) lineLength) + "\n");

            // Footer details
            formattedText.append(formatFooterLine(subtotalLabel, "£" + data.getString("sub_total")));
//            formattedText.append(formatFooterLine(subtotalLabel, "£" + data.getString("discount")));
//            formattedText.append(formatFooterLine(bagFeeLabel, "£" + data.getString("bag_fee")));

            String discountValue = data.getString("discount");
            if (!discountValue.equals("0.00")) {
                formattedText.append(formatFooterLine(discountLabel, "£" + discountValue));
            }


            formattedText.append(formatFooterLine(deliveryLabel, "£" + data.getString("deliveryfee")));
            formattedText.append(ESC_FONT_SIZE_MEDIUM);
            formattedText.append(formatFooterLine(totalPayLabel, "£" + data.getString("grandtotal")));
            formattedText.append(ESC_FONT_SIZE_RESET);

            String payMethod = data.getString("payment_method");
            if(payMethod.equals("cashondelivery")){
                payMethod = "Cash On Delivery";
            }else{
                payMethod = "Card Payment";
            }
            formattedText.append(formatFooterLine(payModeLabel, payMethod));
            formattedText.append(formatFooterLine("Accepted for: ",  data.getString("deliverytime")));

            formattedText.append("\nSpecial Instruction: " + data.getString("instruction"));
            formattedText.append("\n" + "-".repeat((int) lineLength) + "\n");
            formattedText.append(ESC_FONT_SIZE_MEDIUM).append(centerText("Thank you for visiting us!")).append("\n").append(ESC_FONT_SIZE_RESET)/*.append("\u001DVA0")*/;

        } catch (Exception e) {
            Log.e("API", "Error formatting print text", e);
        }

        return formattedText.toString();
    }

    private String centerText(String text) {
        int spaces = (int) ((lineLength - text.length()) / 2);
        return " ".repeat(Math.max(spaces, 0)) + text + " ".repeat(Math.max(spaces, 0));
    }

    private String formatFooterLine(String label, String value) {

        return label + " ".repeat((int) ((lineLength - 5) - label.length() - value.length())) + value + "\n";
    }
}
