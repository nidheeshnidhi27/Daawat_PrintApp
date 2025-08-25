package com.example.posprint;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;

public class PayableHandler {
    private static final String TAG = "InvoiceHandler";
    private Context context;
    private JSONObject data, details;

    private JSONArray outlets;
    private String printerIP;
    private int printerPort;
    int totalItems = 0;

    private static final String ESC_FONT_SIZE_LARGE = "\u001B" + "!" + (char) 26;
    private static final String ESC_FONT_SIZE_RESET = "\u001B" + "!" + (char) 0;

    private static final String ESC_FONT_SIZE_MEDIUM = "\u001B" + "!" + (char) 12;

    int lineLength = 40;
    String subtotalLabel = "Subtotal: ";
    String bagFeeLabel = "Bag Fee: ";
    String discountLabel = "Discount: ";
    String totalPayLabel = "Total PAYABLE: ";
    String totalItemLabel = "Total Item(s) ";

    private static final String SET_CODE_PAGE_CP858 = "\u001B\u0074\u0013"; // ESC t 19 for CP858



    public PayableHandler(MainActivity context, JSONObject data, JSONArray outlets, JSONObject details, String printerIP, int printerPort) {

        this.context = context;
        this.data = data;
        this.outlets = outlets;
        this.details = details;
        this.printerIP = printerIP;
        this.printerPort = printerPort;
    }

    public void handlePayable() {
        try {
            String formattedText = formatPayableText();
            PrintConnection printConnection = new PrintConnection(printerIP, printerPort, formattedText);
            printConnection.execute();
        } catch (Exception e) {
            Log.e(TAG, "Error handling Invoice", e);
        }
    }

    String formatPayableText() {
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
                formattedText.append(centerText("Phone: "+outletPhone)).append("\n");

                String invoice = data.getString("order_no");
                formattedText.append(centerText("Invoice No:" + ESC_FONT_SIZE_LARGE+"#"+invoice)).append("\n");
                formattedText.append(ESC_FONT_SIZE_RESET);
                String type = data.getString("order_type");
                formattedText.append(ESC_FONT_SIZE_LARGE).append(centerText(type));
                formattedText.append(ESC_FONT_SIZE_RESET);

                formattedText.append("\n" + "-".repeat(40) + "\n");
            }

            formattedText.append("Date: ").append(data.getString("order_time")).append("\n");
            formattedText.append("Customer: ").append(data.getString("customer_name")).append("\n");
            formattedText.append("Address: ").append(data.getString("customer_address")).append("\n");

            formattedText.append("\n" + "-".repeat(40) + "\n");

            formattedText.append(ESC_FONT_SIZE_MEDIUM)
                    .append(centerText("STARTERS")).append("\n")
                    .append(ESC_FONT_SIZE_RESET);
//            formattedText.append(centerText("STARTERS")).append("\n");

            Iterator<String> categories = details.keys();

            while (categories.hasNext()) {
                String category = categories.next();
                JSONObject items = details.getJSONObject(category);

                Iterator<String> itemIds = items.keys();
                while (itemIds.hasNext()) {
                    String itemId = itemIds.next();
                    JSONObject item = items.getJSONObject(itemId);

                    formattedText.append(ESC_FONT_SIZE_MEDIUM);

                    formattedText.append(item.getString("item")).append("\n");

                    double quantity = Double.parseDouble(item.getString("quantity"));
                    double amount = Double.parseDouble(item.getString("amount"));
                    double total = quantity * amount;

                    // Directly use the Euro symbol as 0xA4 byte representation (for ISO-8859-15)
                    formattedText.append(String.format("%-1s X %-10.2f %-20s £%.2f\n",  // Directly using hex byte
                            item.getString("quantity"), amount, "", total));
                    formattedText.append("\n");

                    totalItems += Integer.parseInt(item.getString("quantity"));
                    formattedText.append(ESC_FONT_SIZE_RESET);
                }
            }

            formattedText.append("-".repeat(40) + "\n");

            String subtotalValue = "" + data.getString("subtotal");
            formattedText.append(subtotalLabel)
                    .append(" ".repeat(lineLength - subtotalLabel.length() - subtotalValue.length()))
                    .append("£"+subtotalValue).append("\n");

            String bagFeeValue = "" + data.getString("bag_fee");
            formattedText.append(bagFeeLabel)
                    .append(" ".repeat(lineLength - bagFeeLabel.length() - bagFeeValue.length()))
                    .append("£"+bagFeeValue).append("\n");

            String discountValue = "" + data.getString("discount");

            if (!discountValue.equals("0.00")) {
                formattedText.append(discountLabel)
                        .append(" ".repeat(lineLength - discountLabel.length() - discountValue.length()))
                        .append("£"+discountValue).append("\n");
            }

            String totalPayValue = "" + data.getString("grandtotal");
            formattedText.append(ESC_FONT_SIZE_MEDIUM).append(totalPayLabel)
                    .append(" ".repeat(lineLength - totalPayLabel.length() - totalPayValue.length()))
                    .append("£"+totalPayValue).append(ESC_FONT_SIZE_RESET).append("\n");

            int totalItemValue = totalItems;
            formattedText.append(totalItemLabel)
                    .append(" ".repeat(lineLength - totalItemLabel.length() - totalItemValue))
                    .append(totalItemValue).append("\n");

            formattedText.append("\n Special Instruction: "+data.getString("instruction"));

            formattedText.append("\n" + "-".repeat(40) + "\n");
            formattedText.append(ESC_FONT_SIZE_MEDIUM)
                    .append(centerText("Thank you for visiting us!")).append("\n")
                    .append(ESC_FONT_SIZE_RESET);

            formattedText.append("-".repeat(40) + "\n");

            formattedText.append("Served by: Waiter").append("\n");
            formattedText.append("\n");

        } catch (Exception e) {
            Log.e("API", "Error formatting print text", e);
        }

        return formattedText.toString();
    }


    private String centerText(String text) {
        int lineLength = 40;
        int spaces = (lineLength - text.length()) / 2;
        return " ".repeat(spaces) + text + " ".repeat(spaces);
    }
}
