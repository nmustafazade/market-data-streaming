package marketdata;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;

public class MarketDataServer {

    private static final int TCP_PORT = 2026;
    private static final int SSL_PORT = 2027;

    public static void main(String[] args) {

        System.out.println("Market Data Server starting...");

        try {

            SSLContext sslContext =
                    SSLConfig.createServerContext();

            Thread tcpThread = new Thread(
                    MarketDataServer::startTCPServer);

            Thread sslThread = new Thread(
                    () -> startSSLServer(sslContext));

            tcpThread.start();
            sslThread.start();

        } catch (Exception e) {

            System.err.println(
                    "Server initialization error: "
                    + e.getMessage());
        }
    }

    private static void startTCPServer() {

        try (ServerSocket serverSocket =
                new ServerSocket(TCP_PORT)) {

            System.out.println(
                    "TCP service listening on port "
                    + TCP_PORT);

            acceptClients(serverSocket, "TCP");

        } catch (IOException e) {

            System.err.println(
                    "TCP server error: " + e.getMessage());
        }
    }

    private static void startSSLServer(
            SSLContext sslContext) {

        try (SSLServerSocket serverSocket =
                (SSLServerSocket) sslContext
                    .getServerSocketFactory()
                    .createServerSocket(SSL_PORT)) {

            serverSocket.setEnabledProtocols(
                    new String[]{"TLSv1.3"});

            System.out.println(
                    "SSL service listening on port "
                    + SSL_PORT);

            acceptClients(serverSocket, "SSL");

        } catch (IOException e) {

            System.err.println(
                    "SSL server error: " + e.getMessage());
        }
    }

    private static void acceptClients(
            ServerSocket serverSocket,
            String protocol) throws IOException {

        while (true) {

            Socket clientSocket = serverSocket.accept();

            clientSocket.setTcpNoDelay(true);

            ClientHandler handler =
                    new ClientHandler(clientSocket, protocol);

            Thread clientThread = new Thread(handler);

            clientThread.start();
        }
    }
}