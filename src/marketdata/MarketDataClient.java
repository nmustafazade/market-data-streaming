package marketdata;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class MarketDataClient {

    private static final String HOST = "localhost";
    private static final int TCP_PORT = 2026;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Market Data Streaming Client");
        System.out.println("Supported assets:");
        System.out.println("BTC, ETH, AAPL, GOLD, EURUSD");

        System.out.print("Enter asset symbols: ");
        String symbols = scanner.nextLine();

        System.out.print("Enter interval (ms): ");
        String interval = scanner.nextLine();

        System.out.print("Enter duration (ms): ");
        String duration = scanner.nextLine();

        String request = symbols + " "
                + interval + " " + duration;

        connectAndStream(request);

        scanner.close();
    }

    private static void connectAndStream(String request) {

        try (
            Socket socket = new Socket(HOST, TCP_PORT);

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                    socket.getInputStream(),
                    StandardCharsets.UTF_8));

            BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(
                    socket.getOutputStream(),
                    StandardCharsets.UTF_8))
        ) {

            socket.setTcpNoDelay(true);

            System.out.println("Connected to TCP server.");

            writer.write(request);
            writer.newLine();
            writer.flush();

            System.out.println("Subscription sent: " + request);
            System.out.println("\nReceiving market data...\n");

            String message;
            int messageCount = 0;

            while ((message = reader.readLine()) != null) {

                if (message.equals("END")) {
                    System.out.println("\nStreaming completed.");
                    break;
                }

                if (message.startsWith("ERROR")) {
                    System.out.println(message);
                    break;
                }

                System.out.println(message);
                messageCount++;
            }

            System.out.println(
                    "Total received ticks: " + messageCount);

        } catch (IOException e) {

            System.err.println(
                    "Connection error: " + e.getMessage());
        }
    }
}