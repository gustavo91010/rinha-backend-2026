package br.com.gustavo;

public record TransactionData(
    double amount,
    int installments,
    String requestedAt,
    double customerAvgAmount,
    int customerTxCount24h,
    String[] customerKnownMerchants,
    String merchantId,
    String merchantMcc,
    double merchantAvgAmount,
    boolean terminalIsOnline,
    boolean terminalCardPresent,
    double terminalKmFromHome,
    LastTransaction lastTransaction
) {
    public record LastTransaction(
        String timestamp,
        double kmFromCurrent
    ) {}
}
