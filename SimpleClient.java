import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class SimpleClient {
    private static final String SERVER_ADDRESS = "127.0.0.1";
    private static final int SERVER_PORT = 59001;

    private static class IncomingMessageHandler extends Thread {
        private BufferedReader reader;
        public IncomingMessageHandler(BufferedReader reader) {
            this.reader = reader;
        }
        @Override
        public void run() {
            String message;
            try {
                while ((message = reader.readLine()) != null) {
                    System.out.println(message);
                }
            } catch (IOException e) {
                System.out.println("Error reading messages from server: " + e.getMessage());
            }
        }
    }
    public static void main(String[] args) {
        // Client needs to know the server's IP address and port number
        Socket socket = null;
        PrintWriter writer = null;
        BufferedReader reader = null;
        try {
            socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            System.out.println("Connected to server at " + SERVER_ADDRESS + ":" + SERVER_PORT);
            writer = new PrintWriter(socket.getOutputStream(), true);
            reader = new BufferedReader(new java.io.InputStreamReader(socket.getInputStream()));
            Thread incomingMessageHandler = new IncomingMessageHandler(reader);
            incomingMessageHandler.start();
            System.out.println("Connected to chat server.");
            System.out.println("Type your messages below. Type 'exit' to quit.");
            Scanner scanner = new Scanner(System.in);   
            while (scanner.hasNextLine()) {
                String message = scanner.nextLine();
                
                writer.println(message);
            }
        } catch (IOException e) {
            System.out.println("Error connecting to server: " + e.getMessage());
        } finally {
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException e) {
                    System.out.println("Error closing socket: " + e.getMessage());
                }
            }
        }
    }
}
