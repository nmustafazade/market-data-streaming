package marketdata;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;

public class Benchmark {

    private static final String HOST = "localhost";

    private static final int TCP_PORT = 2026;
    private static final int SSL_PORT = 2027;

    private static final int RUNS = 10;
    private static final int INTERVAL = 20;
    private static final int DURATION = 10000;

    private static final String REQUEST =
            "BTC " + INTERVAL + " " + DURATION;

    private static final int EXPECTED_TICKS =
            DURATION / INTERVAL;

    private static final Path OUTPUT_DIR =
            Path.of("benchmark");

    private record RunResult(
            String protocol,
            int run,
            List<Long> arrivalTimes,
            double firstMessageMs,
            double averageIntervalMs) {
    }

    public static void runBenchmark() {

        try {

            Files.createDirectories(OUTPUT_DIR);

            List<RunResult> tcpResults = new ArrayList<>();
            List<RunResult> sslResults = new ArrayList<>();

            SSLContext sslContext =
                    SSLConfig.createClientContext();

            System.out.println("Benchmark started.");
            System.out.println("Request: " + REQUEST);
            System.out.println("Expected ticks per run: "
                    + EXPECTED_TICKS);

            for (int i = 1; i <= RUNS; i++) {

                RunResult tcpResult =
                        executeRun(false, i, sslContext);

                tcpResults.add(tcpResult);

                printResult(tcpResult);

                RunResult sslResult =
                        executeRun(true, i, sslContext);

                sslResults.add(sslResult);

                printResult(sslResult);
            }

            exportResults(tcpResults, sslResults);

            printSummary(tcpResults, "TCP");
            printSummary(sslResults, "SSL");

            System.out.println(
                    "\nBenchmark completed successfully.");

            System.out.println(
                    "Results saved in benchmark/");

        } catch (Exception e) {

            System.err.println(
                    "Benchmark error: " + e.getMessage());

            e.printStackTrace();
        }
    }

    private static Socket createSocket(
            boolean useSSL,
            SSLContext sslContext) throws Exception {

        Socket socket;

        if (useSSL) {

            socket = sslContext.getSocketFactory()
                    .createSocket(HOST, SSL_PORT);

        } else {

            socket = new Socket(HOST, TCP_PORT);
        }

        try {

            socket.setTcpNoDelay(true);
            socket.setSoTimeout(15000);

            if (socket instanceof SSLSocket sslSocket) {

                sslSocket.setEnabledProtocols(
                        new String[]{"TLSv1.3"});

                SSLParameters parameters =
                        sslSocket.getSSLParameters();

                parameters.setEndpointIdentificationAlgorithm(
                        "HTTPS");

                sslSocket.setSSLParameters(parameters);

                sslSocket.startHandshake();
            }

            return socket;

        } catch (Exception e) {

            socket.close();
            throw e;
        }
    }

    private static RunResult executeRun(
            boolean useSSL,
            int run,
            SSLContext sslContext) throws Exception {

        String protocol = useSSL ? "SSL" : "TCP";

        List<Long> arrivalTimes = new ArrayList<>();


        long startTime = System.nanoTime();

        boolean completed = false;

        try (
            Socket socket = createSocket(
                    useSSL, sslContext);

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                    socket.getInputStream(),
                    StandardCharsets.UTF_8));

            BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(
                    socket.getOutputStream(),
                    StandardCharsets.UTF_8))
        ) {

            writer.write(REQUEST);
            writer.newLine();
            writer.flush();

            String message;

            while ((message = reader.readLine()) != null) {

                long arrivalTime = System.nanoTime();

                if (message.equals("END")) {

                    completed = true;
                    break;
                }

                if (message.startsWith("ERROR")) {

                    throw new IllegalStateException(message);
                }


                arrivalTimes.add(arrivalTime - startTime);
            }
        }

        int count = arrivalTimes.size();

        if (!completed || count != EXPECTED_TICKS) {

            throw new IllegalStateException(
                    protocol + " run " + run
                    + ": expected " + EXPECTED_TICKS
                    + " ticks but received " + count);
        }

        double firstMessageMs =
                arrivalTimes.get(0) / 1_000_000.0;

        double averageIntervalMs =
                (arrivalTimes.get(count - 1)
                - arrivalTimes.get(0))
                / (count - 1)
                / 1_000_000.0;

        return new RunResult(
                protocol,
                run,
                arrivalTimes,
                firstMessageMs,
                averageIntervalMs);
    }

    private static void printResult(RunResult result) {

        System.out.printf(
                Locale.US,
                "%s Run %02d | Ticks: %d"
                + " | First: %.3f ms"
                + " | Interval: %.3f ms%n",

                result.protocol(),
                result.run(),
                result.arrivalTimes().size(),
                result.firstMessageMs(),
                result.averageIntervalMs());
    }

    private static double averageFirst(
            List<RunResult> results) {

        return results.stream()
                .mapToDouble(RunResult::firstMessageMs)
                .average()
                .orElseThrow();
    }

    private static double averageInterval(
            List<RunResult> results) {

        return results.stream()
                .mapToDouble(RunResult::averageIntervalMs)
                .average()
                .orElseThrow();
    }

    private static void printSummary(
            List<RunResult> results,
            String protocol) {

        System.out.println("\n" + protocol + " SUMMARY");

        System.out.printf(
                Locale.US,
                "Average time to first message: %.3f ms%n",
                averageFirst(results));

        System.out.printf(
                Locale.US,
                "Average inter-arrival delay: %.3f ms%n",
                averageInterval(results));
    }

    private static void exportResults(
            List<RunResult> tcpResults,
            List<RunResult> sslResults) throws Exception {

        List<RunResult> allResults = new ArrayList<>();

        allResults.addAll(tcpResults);
        allResults.addAll(sslResults);



        try (BufferedWriter writer =
                Files.newBufferedWriter(
                    OUTPUT_DIR.resolve(
                            "benchmark_results.csv"))) {

            writer.write(
                "Protocol,Run,TickCount,"
                + "FirstMessageMs,AverageIntervalMs\n");

            for (RunResult result : allResults) {

                writer.write(String.format(
                        Locale.US,
                        "%s,%d,%d,%.6f,%.6f%n",

                        result.protocol(),
                        result.run(),
                        result.arrivalTimes().size(),
                        result.firstMessageMs(),
                        result.averageIntervalMs()));
            }
        }


        try (BufferedWriter writer =
                Files.newBufferedWriter(
                    OUTPUT_DIR.resolve(
                            "arrival_times.csv"))) {

            writer.write(
                "Protocol,Run,TickNumber,"
                + "ArrivalTimeNs,ArrivalTimeMs\n");

            for (RunResult result : allResults) {

                List<Long> arrivals =
                        result.arrivalTimes();

                for (int i = 0; i < arrivals.size(); i++) {

                    writer.write(String.format(
                            Locale.US,
                            "%s,%d,%d,%d,%.6f%n",

                            result.protocol(),
                            result.run(),
                            i + 1,
                            arrivals.get(i),
                            arrivals.get(i) / 1_000_000.0));
                }
            }
        }



        try (BufferedWriter writer =
                Files.newBufferedWriter(
                    OUTPUT_DIR.resolve(
                            "benchmark_summary.csv"))) {

            writer.write(
                "Protocol,AverageFirstMessageMs,"
                + "AverageIntervalMs\n");

            writer.write(String.format(
                    Locale.US,
                    "TCP,%.6f,%.6f%n",
                    averageFirst(tcpResults),
                    averageInterval(tcpResults)));

            writer.write(String.format(
                    Locale.US,
                    "SSL,%.6f,%.6f%n",
                    averageFirst(sslResults),
                    averageInterval(sslResults)));
        }
    }
}