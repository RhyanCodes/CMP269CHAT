import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class ConsoleClient {
    private static final String SERVER_ADDRESS = "localhost";
    private static final int SERVER_PORT = 59001;

    public static void main(String[] args) {
        Socket socket = null;
        PrintWriter out = null;
        BufferedReader in = null;
        Scanner scanner = new Scanner(System.in);

        try {
            // 1. Connect Socket
            socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            System.out.println("Connected to server at " + SERVER_ADDRESS + ":" + SERVER_PORT);
            
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            
            // 2. Start background thread for receiving messages
            final BufferedReader reader = in;
            Thread receiveThread = new Thread(() -> {
                try {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        System.out.println(line);
                    }
                } catch (IOException e) {
                    System.out.println("Disconnected from server.");
                }
            });
            receiveThread.setDaemon(true);
            receiveThread.start();
            
            // 3. Main loop: read user input and send to server
            System.out.println("Type your messages. Type 'QUIT' to exit.");
            
            final Socket finalSocket = socket;
            final PrintWriter finalOut = out;
            
            while (scanner.hasNextLine()) {
                String message = scanner.nextLine();
                
                // Check for QUIT command (clean shutdown)
                if (message.equalsIgnoreCase("QUIT")) {
                    System.out.println("Disconnecting...");
                    break;
                }
                
                finalOut.println(message);
            }
            
        } catch (IOException e) {
            System.out.println("Error connecting to server: " + e.getMessage());
        } finally {
            // Clean shutdown - close socket gracefully
            if (socket != null && !socket.isClosed()) {
                try {
                    socket.close();
                    System.out.println("Connection closed.");
                } catch (IOException e) {
                    System.out.println("Error closing socket: " + e.getMessage());
                }
            }
            scanner.close();
        }
    }
}
