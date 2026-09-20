import java.io.*;
import java.net.*;
import java.util.ArrayList;

public class ChatServer {

    // Port number the server will listen on
    private static final int PORT = 5000;

    // List that keeps track of every connected client 
    private static ArrayList<ClientHandler> clientList = new ArrayList<ClientHandler>();

    // Counter give each new client a unique ID
    private static int nextUserId = 1;

    public static void main(String[] args) {
        ServerSocket serverSocket = null;

        try {
            serverSocket = new ServerSocket(PORT);
            System.out.println("Chat server started. Waiting for clients on port " + PORT + "...");

            // The server runs all the time, accepting new client connections
            while (true) {
                Socket clientSocket = serverSocket.accept();

                // Assign a unique ID to a new client
                int userId = nextUserId;
                nextUserId = nextUserId + 1;

                System.out.println("New client connected. Assigned User ID: " + userId);

                // Create a handler thread for this client and start it
                ClientHandler handler = new ClientHandler(clientSocket, userId);
                clientList.add(handler);
                Thread thread = new Thread(handler);
                thread.start();
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        } finally {
            try {
                if (serverSocket != null) {
                    serverSocket.close();
                }
            } catch (IOException e) {
                System.out.println("Error closing server socket: " + e.getMessage());
            }
        }
    }

    public static synchronized void broadcast(String message, int senderId) {
        for (int i = 0; i < clientList.size(); i++) {
            ClientHandler client = clientList.get(i);
            if (client.getUserId() != senderId) {
                client.sendMessage(message);
            }
        }
    }

    public static synchronized void removeClient(ClientHandler client) {
        clientList.remove(client);
        System.out.println("User " + client.getUserId() + " disconnected. Total users: " + clientList.size());
    }

    static class ClientHandler implements Runnable {

        private Socket socket;
        private int userId;
        private BufferedReader in;
        private PrintWriter out;

        public ClientHandler(Socket socket, int userId) {
            this.socket = socket;
            this.userId = userId;
        }

        public int getUserId() {
            return userId;
        }

        public void sendMessage(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // Tell the client its assigned user ID
                out.println("Welcome! Your user ID is " + userId);

                // Let everyone  know a new user joined
                ChatServer.broadcast("User " + userId + " has joined the chat.", userId);

                String message;
                // Keep reading messages from this client until it disconnects
                while ((message = in.readLine()) != null) {

                    if (message.equalsIgnoreCase("/quit")) {
                        break;
                    }

                    System.out.println("User " + userId + ": " + message);
                    ChatServer.broadcast("User " + userId + ": " + message, userId);
                }

            } catch (IOException e) {
                System.out.println("Connection lost with User " + userId);
            } finally {
                ChatServer.removeClient(this);
                ChatServer.broadcast("User " + userId + " has left the chat.", userId);
                try {
                    socket.close();
                } catch (IOException e) {
                    System.out.println("Error closing socket for User " + userId);
                }
            }
        }
    }
}