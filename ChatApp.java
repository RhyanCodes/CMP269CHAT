import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ChatApp extends Application {
    
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    
    private TextArea chatArea;
    private TextField messageField;
    private Button sendButton;
    
    private String serverAddress;
    private String username;
    
    @Override
    public void start(Stage primaryStage) {
        // Show connection dialog first
        if (!showConnectionDialog()) {
            Platform.exit();
            return;
        }
        
        // Create main chat UI
        primaryStage.setTitle("Chat App - " + username);
        
        // Chat area (non-editable) - displays conversation history
        chatArea = new TextArea();
        chatArea.setEditable(false);
        chatArea.setWrapText(true);
        chatArea.setStyle("-fx-font-family: 'Consolas'; -fx-font-size: 14px;");
        
        // Message input field
        messageField = new TextField();
        messageField.setPromptText("Type your message here...");
        messageField.setPrefWidth(450);
        
        // Send button
        sendButton = new Button("Send");
        sendButton.setPrefWidth(80);
        
        // Input area layout (HBox at bottom)
        HBox inputBox = new HBox(10);
        inputBox.setAlignment(Pos.CENTER);
        inputBox.setPadding(new Insets(10));
        inputBox.getChildren().addAll(messageField, sendButton);
        
        // Main layout using BorderPane (TextArea in Center, HBox in Bottom)
        BorderPane root = new BorderPane();
        root.setCenter(chatArea);
        root.setBottom(inputBox);
        root.setPadding(new Insets(10));
        
        // Event handlers - Send on button click AND Enter key
        sendButton.setOnAction(e -> sendMessage());
        messageField.setOnAction(e -> sendMessage());
        
        Scene scene = new Scene(root, 600, 450);
        primaryStage.setScene(scene);
        
        // Clean shutdown when window closes
        primaryStage.setOnCloseRequest(e -> {
            disconnect();
        });
        
        primaryStage.show();
        messageField.requestFocus();
        
        // Connect to server
        connectToServer();
    }
    
    private boolean showConnectionDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Connect to Chat Server");
        dialog.setHeaderText("Enter connection details");
        
        // Create input fields
        TextField serverField = new TextField("localhost");
        serverField.setPromptText("Server address");
        
        TextField usernameField = new TextField();
        usernameField.setPromptText("Your username");
        
        // Layout
        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.getChildren().addAll(
            new Label("Server Address:"), serverField,
            new Label("Username:"), usernameField
        );
        
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        // Show dialog and process result
        var result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            serverAddress = serverField.getText().trim();
            username = usernameField.getText().trim();
            
            if (serverAddress.isEmpty()) serverAddress = "localhost";
            if (username.isEmpty()) username = "User" + System.currentTimeMillis() % 1000;
            
            return true;
        }
        return false;
    }
    
    private void connectToServer() {
        try {
            // 1. Connect Socket
            socket = new Socket(serverAddress, 59001);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            
            appendMessage("Connected to server at " + serverAddress + ":59001");
            
            // 2. Start background thread to listen for incoming messages
            Thread listenerThread = new Thread(() -> {
                try {
                    String line;
                    // Wait for server prompt and other messages
                    while ((line = in.readLine()) != null) {
                        final String message = line;
                        // Use Platform.runLater() to update UI safely from background thread
                        Platform.runLater(() -> chatArea.appendText(message + "\n"));
                        
                        // 3. When server asks for name, auto-send the username
                        if (line.contains("Enter your") && line.contains("name")) {
                            out.println(username);
                        }
                    }
                } catch (IOException e) {
                    Platform.runLater(() -> {
                        chatArea.appendText("Disconnected from server.\n");
                        sendButton.setDisable(true);
                        messageField.setDisable(true);
                    });
                }
            });
            listenerThread.setDaemon(true);
            listenerThread.start();
            
        } catch (IOException e) {
            appendMessage("Error connecting to server: " + e.getMessage());
            sendButton.setDisable(true);
            messageField.setDisable(true);
        }
    }
    
    private void sendMessage() {
        String message = messageField.getText().trim();
        if (!message.isEmpty() && out != null) {
            // Check for QUIT command
            if (message.equalsIgnoreCase("QUIT")) {
                appendMessage("Disconnecting...");
                disconnect();
                Platform.exit();
                return;
            }
            
            out.println(message);
            messageField.clear();
        }
        messageField.requestFocus();
    }
    
    private void appendMessage(String message) {
        // Safely update UI from any thread
        if (Platform.isFxApplicationThread()) {
            chatArea.appendText(message + "\n");
        } else {
            Platform.runLater(() -> chatArea.appendText(message + "\n"));
        }
    }
    
    private void disconnect() {
        // Clean shutdown - close socket gracefully
        // Server will detect closed stream and announce departure
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}
