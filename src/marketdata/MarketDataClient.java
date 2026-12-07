package marketdata;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;

public class MarketDataClient {

    private static final String HOST = "localhost";

    private static final int TCP_PORT = 2026;
    private static final int SSL_PORT = 2027;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Market Data Streaming Client");

        System.out.println("1. TCP");
        System.out.println("2. SSL/TLS");
        System.out.println("3. Benchmark");

        System.out.print("Select protocol: ");
        String choice = scanner.nextLine().trim();
        
        if (choice.equals("3")) {

            Benchmark.runBenchmark();

            scanner.close();
            return;
        }

        if (!choice.equals("1") && !choice.equals("2")) {

            System.out.println("Invalid protocol selection.");

            scanner.close();
            return;
        }

        boolean useSSL = choice.equals("2");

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

        connectAndStream(request, useSSL);

        scanner.close();
    }

    private static Socket createSocket(boolean useSSL)
            throws Exception {

        if (!useSSL) {

            Socket socket = new Socket(HOST, TCP_PORT);

            socket.setTcpNoDelay(true);

            return socket;
        }

        SSLContext context =
                SSLConfig.createClientContext();

        SSLSocket socket =
                (SSLSocket) context.getSocketFactory()
                    .createSocket(HOST, SSL_PORT);

        try {

            socket.setTcpNoDelay(true);

            socket.setEnabledProtocols(
                    new String[]{"TLSv1.3"});

            SSLParameters parameters =
                    socket.getSSLParameters();

            parameters.setEndpointIdentificationAlgorithm(
                    "HTTPS");

            socket.setSSLParameters(parameters);

            socket.startHandshake();

            System.out.println("TLS protocol: "
                    + socket.getSession().getProtocol());

            System.out.println("Cipher suite: "
                    + socket.getSession().getCipherSuite());

            return socket;

        } catch (Exception e) {

            socket.close();
            throw e;
        }
    }

    private static void connectAndStream(
            String request, boolean useSSL) {

        try (
            Socket socket = createSocket(useSSL);

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                    socket.getInputStream(),
                    StandardCharsets.UTF_8));

            BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(
                    socket.getOutputStream(),
                    StandardCharsets.UTF_8))
        ) {

            String protocol = useSSL ? "SSL/TLS" : "TCP";

            System.out.println(
                    "Connected to " + protocol + " server.");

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

        } catch (Exception e) {

            System.err.println(
                    "Connection error: " + e.getMessage());
        }
    }
}