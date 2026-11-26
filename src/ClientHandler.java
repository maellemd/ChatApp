import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {
    private final ChatServer server;
    private final Socket socket;
    private PrintWriter writer;
    private String username;

    ClientHandler(ChatServer server, Socket socket) {
        this.server = server;
        this.socket = socket;
    }

    // Read a line without allowing an unlimited amount of text into memory.
    static String readLine(Reader reader, int limit) throws IOException {
        StringBuilder line = new StringBuilder();
        int ch;
        while ((ch = reader.read()) != -1) {
            if (ch == '\n') return line.toString();
            if (ch == '\r' || Character.isISOControl(ch)) {
                throw new IOException("Invalid control character");
            }
            if (line.length() >= limit) throw new IOException("Line too long");
            line.append((char) ch);
        }
        return null;
    }

    synchronized void send(String message) {
        if (writer != null) {
            writer.print(message + "\n");
            writer.flush();
            if (writer.checkError()) {
                try { socket.close(); } catch (IOException ignored) { }
            }
        }
    }

    @Override
    public void run() {
        try (Socket connection = socket;
             BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter output = new PrintWriter(new OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8), true)) {
            writer = output;
            // The first line is the username, not a chat message.
            connection.setSoTimeout(15000);
            String name = readLine(reader, 20);
            if (name == null) return;
            if (!name.matches("[A-Za-z0-9_]{1,20}")) {
                send("ERROR Invalid username (use 1-20 letters, numbers or underscores).");
                return;
            }
            if (!server.register(name, this)) {
                send("ERROR Username already in use.");
                return;
            }
            username = name;
            connection.setSoTimeout(0);
            String message;
            while ((message = readLine(reader, 500)) != null) {
                if (message.equals("/quit")) break;
                if (!message.isBlank()) server.broadcast(username + ": " + message);
            }
        } catch (IOException e) {
            System.out.println("Connection ended: " + e.getMessage());
        } finally {
            // Also remove users who close the application without typing /quit.
            server.remove(username, this);
        }
    }
}
