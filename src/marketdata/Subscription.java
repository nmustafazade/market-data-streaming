package marketdata;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;

public class Subscription {

    private final List<String> symbols;
    private final int interval;
    private final int duration;

    public Subscription(List<String> symbols,
                        int interval,
                        int duration) {

        this.symbols = List.copyOf(symbols);
        this.interval = interval;
        this.duration = duration;
    }

    public List<String> getSymbols() {
        return symbols;
    }

    public int getInterval() {
        return interval;
    }

    public int getDuration() {
        return duration;
    }

    public int getTickCount() {
        return duration / interval;
    }

    public static Subscription parse(String request) {

        if (request == null || request.isBlank()) {
            throw new IllegalArgumentException(
                    "Empty subscription request");
        }

        String[] parts = request.trim().split("\\s+");

        if (parts.length != 3) {
            throw new IllegalArgumentException(
                    "Expected: SYMBOLS INTERVAL DURATION");
        }

        String[] requestedSymbols =
                parts[0].toUpperCase(Locale.ROOT).split(",", -1);

        List<String> symbols = new ArrayList<>();

        for (String symbol : requestedSymbols) {

            if (!MarketDataGenerator.isValidSymbol(symbol)) {
                throw new IllegalArgumentException(
                        "Invalid asset: " + symbol);
            }

            if (!symbols.contains(symbol)) {
                symbols.add(symbol);
            }
        }

        int interval;
        int duration;

        try {
            interval = Integer.parseInt(parts[1]);
            duration = Integer.parseInt(parts[2]);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Interval and duration must be integers");
        }

        if (interval <= 0 || duration <= 0) {
            throw new IllegalArgumentException(
                    "Interval and duration must be positive");
        }

        if (duration < interval) {
            throw new IllegalArgumentException(
                    "Duration must be at least the interval");
        }

        return new Subscription(symbols, interval, duration);
    }

    public static void main(String[] args) {

        Subscription subscription =
                Subscription.parse("BTC,ETH,AAPL 20 160");

        System.out.println("Assets: " + subscription.getSymbols());

        System.out.println("Interval: "
                + subscription.getInterval() + " ms");

        System.out.println("Duration: "
                + subscription.getDuration() + " ms");

        System.out.println("Ticks per asset: "
                + subscription.getTickCount());

        System.out.println("Total messages: "
                + subscription.getTickCount()
                * subscription.getSymbols().size());
    }
}