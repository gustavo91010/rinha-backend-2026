package br.com.gustavo;

import java.time.ZonedDateTime;
import java.time.temporal.ChronoField;
import java.time.Duration;
import java.util.Map;
import java.util.HashMap;

public class Vectorizer {

    // Constantes de normalização (normalization.json)
    private static final double MAX_AMOUNT = 10000;
    private static final int MAX_INSTALLMENTS = 12;
    private static final double AMOUNT_VS_AVG_RATIO = 10;
    private static final double MAX_MINUTES = 1440;
    private static final double MAX_KM = 1000;
    private static final int MAX_TX_COUNT_24H = 20;
    private static final double MAX_MERCHANT_AVG_AMOUNT = 10000;

    // Risco por MCC (mcc_risk.json)
    private static final Map<String, Double> MCC_RISK = new HashMap<>();
    static {
        MCC_RISK.put("5411", 0.15);
        MCC_RISK.put("5812", 0.30);
        MCC_RISK.put("5912", 0.20);
        MCC_RISK.put("5944", 0.45);
        MCC_RISK.put("7801", 0.80);
        MCC_RISK.put("7802", 0.75);
        MCC_RISK.put("7995", 0.85);
        MCC_RISK.put("4511", 0.35);
        MCC_RISK.put("5311", 0.25);
        MCC_RISK.put("5999", 0.50);
    }

    public static float[] vectorize(TransactionData data) {
        float[] vector = new float[14];
        
        ZonedDateTime requestedAt = ZonedDateTime.parse(data.requestedAt());

        // 0: amount
        vector[0] = (float) clamp(data.amount() / MAX_AMOUNT);
        
        // 1: installments
        vector[1] = (float) clamp((double) data.installments() / MAX_INSTALLMENTS);
        
        // 2: amount_vs_avg
        vector[2] = (float) clamp((data.amount() / data.customerAvgAmount()) / AMOUNT_VS_AVG_RATIO);
        
        // 3: hour_of_day
        vector[3] = (float) (requestedAt.getHour() / 23.0);
        
        // 4: day_of_week (seg=0, dom=6). getDayOfWeek() returns 1 (Mon) to 7 (Sun)
        vector[4] = (float) ((requestedAt.getDayOfWeek().getValue() - 1) / 6.0);

        if (data.lastTransaction() != null) {
            // 5: minutes_since_last_tx
            ZonedDateTime lastTs = ZonedDateTime.parse(data.lastTransaction().timestamp());
            double minutes = Math.abs(Duration.between(requestedAt, lastTs).toMinutes());
            vector[5] = (float) clamp(minutes / MAX_MINUTES);
            
            // 6: km_from_last_tx
            vector[6] = (float) clamp(data.lastTransaction().kmFromCurrent() / MAX_KM);
        } else {
            // Caso especial last_transaction: null
            vector[5] = -1.0f;
            vector[6] = -1.0f;
        }

        // 7: km_from_home
        vector[7] = (float) clamp(data.terminalKmFromHome() / MAX_KM);
        
        // 8: tx_count_24h
        vector[8] = (float) clamp((double) data.customerTxCount24h() / MAX_TX_COUNT_24H);
        
        // 9: is_online
        vector[9] = data.terminalIsOnline() ? 1.0f : 0.0f;
        
        // 10: card_present
        vector[10] = data.terminalCardPresent() ? 1.0f : 0.0f;
        
        // 11: unknown_merchant
        boolean known = false;
        if (data.customerKnownMerchants() != null) {
            for (String m : data.customerKnownMerchants()) {
                if (data.merchantId().equals(m)) {
                    known = true;
                    break;
                }
            }
        }
        vector[11] = known ? 0.0f : 1.0f; // 1 se desconhecido
        
        // 12: mcc_risk
        vector[12] = MCC_RISK.getOrDefault(data.merchantMcc(), 0.5).floatValue();
        
        // 13: merchant_avg_amount
        vector[13] = (float) clamp(data.merchantAvgAmount() / MAX_MERCHANT_AVG_AMOUNT);

        return vector;
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
