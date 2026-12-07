package marketdata;

import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public class MarketDataGenerator {

    private static final Map<String, double[]> PRICE_RANGES =
            Map.of(
                    "BTC", new double[]{50000, 95000},
                    "ETH", new double[]{3000, 3500},
                    "AAPL", new double[]{220, 240},
                    "GOLD", new double[]{2600, 2700},
                    "EURUSD", new double[]{1.0500, 1.1000}
            );

    public static boolean isValidSymbol(String symbol) {
        return PRICE_RANGES.containsKey(symbol);
    }

    public static double generatePrice(String symbol) {

        double[] range = PRICE_RANGES.get(symbol);

        if (range == null) {
            throw new IllegalArgumentException(
                    "Invalid asset symbol: " + symbol
            );
        }

        return ThreadLocalRandom.current()
                .nextDouble(range[0], range[1]);
    }

    public static String generateTick(String symbol) {

        double price = generatePrice(symbol);
        long timestamp = System.currentTimeMillis();

        String format = symbol.equals("EURUSD")
                ? "%s %d %.4f"
                : "%s %d %.2f";

        return String.format(
                Locale.US,
                format,
                symbol,
                timestamp,
                price
        );
    }

    public static void main(String[] args) {

        System.out.println(generateTick("BTC"));
        System.out.println(generateTick("ETH"));
        System.out.println(generateTick("AAPL"));
        System.out.println(generateTick("GOLD"));
        System.out.println(generateTick("EURUSD"));
    }
}