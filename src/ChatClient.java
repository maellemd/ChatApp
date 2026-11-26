import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatClient extends JFrame {
    private final JTextArea history = new JTextArea(18, 48);
    private final JTextField input = new JTextField();
    private final JButton sendButton = new JButton("Send");
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private volatile Socket socket;
    private volatile PrintWriter writer;
    private volatile boolean closed;

    public ChatClient(String host, int port, String username) {
        super("ChatApp - " + username);
        history.setEditable(false);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);
        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(sendButton, BorderLayout.EAST);
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(new JScrollPane(history), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        setContentPane(content);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                closed = true;
                sender.shutdownNow();
                closeSocket();
                dispose();
            }
        });
        sendButton.addActionListener(e -> sendMessage());
        input.addActionListener(e -> sendMessage());
        setChatEnabled(false);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        // Network reads can block, so they must not run on Swing's UI thread.
        new Thread(() -> connect(host, port, username), "chat-reader").start();
    }

    private void connect(String host, int port, String username) {
        try (Socket connection = new Socket()) {
            socket = connection;
            if (closed) return;
            connection.connect(new InetSocketAddress(host, port), 5000);
            connection.setSoTimeout(15000);
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter output = new PrintWriter(new OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8), true)) {
                writer = output;
                output.print(username + "\n");
                output.flush();
                String response = reader.readLine();
                if (!"OK".equals(response)) {
                    append(response == null ? "Server rejected the connection." : response);
                    return;
                }
                connection.setSoTimeout(0);
                append("Connected to " + host + ":" + port);
                SwingUtilities.invokeLater(() -> { if (!closed) setChatEnabled(true); });
                String message;
                while ((message = reader.readLine()) != null) append(message);
            }
        } catch (IOException e) {
            if (!closed) append("Connection error: " + e.getMessage());
        } finally {
            writer = null;
            sender.shutdownNow();
            SwingUtilities.invokeLater(() -> setChatEnabled(false));
            if (!closed) append("Disconnected. Close and reopen ChatApp to reconnect.");
        }
    }

    private void sendMessage() {
        String message = input.getText().strip();
        if (message.isEmpty()) return;
        if (message.length() > 500 || message.chars().anyMatch(Character::isISOControl)) {
            append("Enter up to 500 characters without control characters.");
            return;
        }
        PrintWriter output = writer;
        if (output == null || sender.isShutdown()) return;
        input.setText("");
        try {
            sender.execute(() -> {
                output.print(message + "\n");
                output.flush();
                if (output.checkError()) closeSocket();
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            append("The connection has closed.");
        }
    }

    private void append(String message) {
        // Swing components should only be updated on the event dispatch thread.
        SwingUtilities.invokeLater(() -> {
            if (closed) return;
            history.append(message + "\n");
            // Keep long chat sessions from filling memory indefinitely.
            if (history.getDocument().getLength() > 50000) history.replaceRange("", 0, 10000);
            history.setCaretPosition(history.getDocument().getLength());
        });
    }

    private void setChatEnabled(boolean enabled) {
        input.setEnabled(enabled);
        sendButton.setEnabled(enabled);
    }

    private void closeSocket() {
        Socket connection = socket;
        if (connection != null) {
            try { connection.close(); } catch (IOException ignored) { }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String username = JOptionPane.showInputDialog(null, "Choose a username (letters, numbers, underscores):");
            if (username == null) return;
            if (!username.matches("[A-Za-z0-9_]{1,20}")) {
                JOptionPane.showMessageDialog(null, "Invalid username.");
                return;
            }
            try {
                String host = args.length > 0 ? args[0] : "127.0.0.1";
                int port = args.length > 1 ? Integer.parseInt(args[1]) : 5000;
                if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid port");
                new ChatClient(host, port, username);
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(null, "Invalid port.");
            }
        });
    }
}
