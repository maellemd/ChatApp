import java.io.*;
import java.net.*;

public class ChatClient {

    private static final String SERVER_ADDRESS = "localhost";
    private static final int SERVER_PORT = 5000;

    public static void main(String[] args) {
        Socket socket = null;

        try {
            socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            System.out.println("Connected to chat server at " + SERVER_ADDRESS + ":" + SERVER_PORT);

            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader userInput = new BufferedReader(new InputStreamReader(System.in));

            // Thread who is listening for messages from the server
            Thread listenerThread = new Thread(new IncomingMessageReader(in));
            listenerThread.start();

            System.out.println("You can start typing messages below.");
            System.out.println("Type /quit to leave the chat.");
            System.out.println("-------------------");

            String userMessage;
            // Thread who keeps reading what the user types and sends out
            while ((userMessage = userInput.readLine()) != null) {

                out.println(userMessage);
                if (userMessage.equalsIgnoreCase("/quit")) {
                    break;
                }
            }

            socket.close();
            System.out.println("Disconnected from the server.");

        } catch (UnknownHostException e) {
            System.out.println("Could not find server: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Connection error: " + e.getMessage());
        }
    }
    static class IncomingMessageReader implements Runnable {

        private BufferedReader in;

        public IncomingMessageReader(BufferedReader in) {
            this.in = in;
        }

        public void run() {
            try {
                String serverMessage;
                while ((serverMessage = in.readLine()) != null) {
                    System.out.println(serverMessage);
                }
            } catch (IOException e) {
                System.out.println("Lost connection to server.");
            }
        }
    }
}