package br.com.gustavo;

import io.vertx.core.buffer.Buffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * High-performance manual JSON parser for the Rinha payload.
 * Goal: Minimize allocations and avoid Jackson overhead.
 */
public class FastParser {

    public static TransactionData parse(Buffer buffer) {
        // This is a simplified manual parser. 
        // In a real production scenario, we'd use a more robust byte-scanning state machine.
        // For the Rinha, we can optimize for the expected structure.
        
        String json = buffer.toString(StandardCharsets.UTF_8);
        
        // Extracting fields using manual substring/indexOf to avoid full Jackson tree
        double amount = parseDouble(json, "\"amount\":");
        int installments = parseInt(json, "\"installments\":");
        String requestedAt = parseString(json, "\"requested_at\":");
        
        double customerAvgAmount = parseDouble(json, "\"avg_amount\":"); // Note: multiple avg_amount, order matters
        int customerTxCount24h = parseInt(json, "\"tx_count_24h\":");
        String[] customerKnownMerchants = parseStringArray(json, "\"known_merchants\":");
        
        String merchantId = parseString(json, "\"id\":", json.indexOf("\"merchant\":"));
        String merchantMcc = parseString(json, "\"mcc\":");
        
        // Find merchant.avg_amount specifically
        int merchantIdx = json.indexOf("\"merchant\":");
        double merchantAvgAmount = parseDouble(json, "\"avg_amount\":", merchantIdx);
        
        boolean terminalIsOnline = parseBoolean(json, "\"is_online\":");
        boolean terminalCardPresent = parseBoolean(json, "\"card_present\":");
        double terminalKmFromHome = parseDouble(json, "\"km_from_home\":");
        
        TransactionData.LastTransaction lastTx = null;
        int lastTxIdx = json.indexOf("\"last_transaction\":");
        if (lastTxIdx != -1 && !json.startsWith("null", lastTxIdx + "\"last_transaction\":".length() + 1)) {
            String lastTs = parseString(json, "\"timestamp\":", lastTxIdx);
            double lastKm = parseDouble(json, "\"km_from_current\":", lastTxIdx);
            lastTx = new TransactionData.LastTransaction(lastTs, lastKm);
        }
        
        return new TransactionData(
            amount, installments, requestedAt,
            customerAvgAmount, customerTxCount24h, customerKnownMerchants,
            merchantId, merchantMcc, merchantAvgAmount,
            terminalIsOnline, terminalCardPresent, terminalKmFromHome,
            lastTx
        );
    }

    private static String parseString(String json, String key) {
        return parseString(json, key, 0);
    }

    private static String parseString(String json, String key, int startFrom) {
        int idx = json.indexOf(key, startFrom);
        if (idx == -1) return null;
        int start = json.indexOf("\"", idx + key.length()) + 1;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }

    private static double parseDouble(String json, String key) {
        return parseDouble(json, key, 0);
    }

    private static double parseDouble(String json, String key, int startFrom) {
        int idx = json.indexOf(key, startFrom);
        if (idx == -1) return 0;
        int start = idx + key.length();
        while (start < json.length() && (Character.isWhitespace(json.charAt(start)) || json.charAt(start) == ':')) {
            start++;
        }
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.' || json.charAt(end) == '-')) {
            end++;
        }
        return Double.parseDouble(json.substring(start, end));
    }

    private static int parseInt(String json, String key) {
        int idx = json.indexOf(key);
        if (idx == -1) return 0;
        int start = idx + key.length();
        while (start < json.length() && (Character.isWhitespace(json.charAt(start)) || json.charAt(start) == ':')) {
            start++;
        }
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Integer.parseInt(json.substring(start, end));
    }

    private static boolean parseBoolean(String json, String key) {
        int idx = json.indexOf(key);
        if (idx == -1) return false;
        int start = idx + key.length();
        while (start < json.length() && (Character.isWhitespace(json.charAt(start)) || json.charAt(start) == ':')) {
            start++;
        }
        return json.startsWith("true", start);
    }

    private static String[] parseStringArray(String json, String key) {
        int idx = json.indexOf(key);
        if (idx == -1) return new String[0];
        int start = json.indexOf("[", idx) + 1;
        int end = json.indexOf("]", start);
        String content = json.substring(start, end).trim();
        if (content.isEmpty()) return new String[0];
        
        String[] parts = content.split(",");
        String[] result = new String[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            result[i] = p.substring(1, p.length() - 1);
        }
        return result;
    }
}
