package marketdata;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final String protocol;

    public ClientHandler(Socket socket, String protocol) {
        this.socket = socket;
        this.protocol = protocol;
    }

    @Override
    public void run() {

        try (
            Socket connection = socket;

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                    connection.getInputStream(),
                    StandardCharsets.UTF_8));

            BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(
                    connection.getOutputStream(),
                    StandardCharsets.UTF_8))
        ) {

            System.out.println("[" + protocol
                    + "] Client connected: "
                    + connection.getRemoteSocketAddress());

            String request = reader.readLine();

            if (request == null) {
                return;
            }

            Subscription subscription;

            try {
                subscription = Subscription.parse(request);

            } catch (IllegalArgumentException e) {

                writer.write("ERROR " + e.getMessage());
                writer.newLine();
                writer.flush();

                return;
            }

            System.out.println("[" + protocol
                    + "] Subscription: " + request);

            streamMarketData(subscription, writer);

            writer.write("END");
            writer.newLine();
            writer.flush();

            System.out.println("[" + protocol
                    + "] Streaming completed.");

        } catch (IOException e) {

            System.err.println("[" + protocol
                    + "] Connection error: "
                    + e.getMessage());

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

        }
    }

    private void streamMarketData(
            Subscription subscription,
            BufferedWriter writer)
            throws IOException, InterruptedException {

        int tickCount = subscription.getTickCount();

        long intervalNanos = TimeUnit.MILLISECONDS
                .toNanos(subscription.getInterval());

        long startTime = System.nanoTime();

        for (int i = 0; i < tickCount; i++) {

            long targetTime = startTime
                    + i * intervalNanos;

            long remainingTime = targetTime
                    - System.nanoTime();

            if (remainingTime > 0) {
                TimeUnit.NANOSECONDS.sleep(remainingTime);
            }

            for (String symbol : subscription.getSymbols()) {

                String tick =
                        MarketDataGenerator.generateTick(symbol);

                writer.write(tick);
                writer.newLine();
                writer.flush();
            }
        }

        long endTime = startTime + TimeUnit.MILLISECONDS
                .toNanos(subscription.getDuration());

        long remainingTime = endTime - System.nanoTime();

        if (remainingTime > 0) {
            TimeUnit.NANOSECONDS.sleep(remainingTime);
        }
    }
}