package marketdata;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class MarketDataServer {

    private static final int TCP_PORT = 2026;

    public static void main(String[] args) {

        System.out.println("Market Data Server starting...");

        startTCPServer();
    }

    private static void startTCPServer() {

        try (ServerSocket serverSocket =
                new ServerSocket(TCP_PORT)) {

            System.out.println(
                    "TCP service listening on port "
                    + TCP_PORT);

            while (true) {

                Socket clientSocket = serverSocket.accept();

                clientSocket.setTcpNoDelay(true);

                ClientHandler handler =
                        new ClientHandler(clientSocket, "TCP");

                Thread clientThread = new Thread(handler);

                clientThread.start();
            }

        } catch (IOException e) {

            System.err.println(
                    "TCP server error: " + e.getMessage());
        }
    }
}