import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Semaphore;

public class ChatServer {
    private final Map<String, ClientHandler> clients = new HashMap<>();
    private final Semaphore slots = new Semaphore(32);

    // Synchronization keeps two clients from registering the same username.
    synchronized boolean register(String name, ClientHandler client) {
        String key = name.toLowerCase(Locale.ROOT);
        if (clients.containsKey(key)) return false;
        client.send("OK");
        clients.put(key, client);
        broadcast("[Server] " + name + " joined the chat.");
        return true;
    }

    synchronized void broadcast(String message) {
        for (ClientHandler client : clients.values()) {
            client.send(message);
        }
    }

    synchronized void remove(String name, ClientHandler client) {
        if (name != null && clients.remove(name.toLowerCase(Locale.ROOT), client)) {
            broadcast("[Server] " + name + " left the chat.");
        }
    }

    void start(String host, int port) throws IOException {
        try (ServerSocket server = new ServerSocket()) {
            server.bind(new InetSocketAddress(host, port));
            System.out.println("Chat server listening on " + host + ":" + port);
            while (true) {
                Socket socket = server.accept();
                if (!slots.tryAcquire()) {
                    socket.close();
                    continue;
                }
                // Each connection has its own thread so one user waiting for input
                // does not stop the server from accepting other connections.
                new Thread(() -> {
                    try {
                        new ClientHandler(this, socket).run();
                    } finally {
                        slots.release();
                    }
                }).start();
            }
        }
    }

    public static void main(String[] args) {
        try {
            int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;
            String host = args.length > 1 ? args[1] : "127.0.0.1";
            if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid port");
            new ChatServer().start(host, port);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }
}
