
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class Server {

    static List<String> items =
        Collections.synchronizedList(new ArrayList<>());

    static List<ClientHandler> clients =
        Collections.synchronizedList(new ArrayList<>());

    static final Path STORAGE_FILE = Paths.get("items.txt");

    // Load previously saved reports
    static void loadItems() {

        try {

            if (!Files.exists(STORAGE_FILE)) {
                Files.createFile(STORAGE_FILE);
            }

            List<String> savedItems = Files.readAllLines(
                STORAGE_FILE, StandardCharsets.UTF_8
            );

            synchronized (items) {
                items.addAll(savedItems);
            }

            System.out.println(
                savedItems.size() + " previous reports loaded."
            );

        } catch (IOException e) {
            System.out.println("Error loading reports: " + e);
        }
    }

    // Save a new report permanently
    static boolean saveItem(String report) {

        try {

            synchronized (items) {

                Files.writeString(
                    STORAGE_FILE,
                    report + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
                );

                items.add(report);
            }

            return true;

        } catch (IOException e) {

            System.out.println("Storage Error: " + e);
            return false;
        }
    }

    public static void main(String[] args) {

        loadItems();

        try {

            ServerSocket server = new ServerSocket(5000);

            System.out.println("Smart Lost & Found Server Started!");
            System.out.println("Waiting for clients...");

            while (true) {

                Socket socket = server.accept();

                System.out.println("New client connected!");

                ClientHandler client =
                    new ClientHandler(socket);

                clients.add(client);

                Thread thread = new Thread(client);
                thread.start();
            }

        } catch (IOException e) {

            System.out.println("Server Error: " + e);
        }
    }

    // Send alerts to all connected clients
    static void broadcast(String message, ClientHandler sender) {

        synchronized (clients) {

            for (ClientHandler client : clients) {

                if (client != sender) {
                    client.send("ALERT|" + message);
                }
            }
        }
    }

    static class ClientHandler implements Runnable {

        Socket socket;
        BufferedReader input;
        PrintWriter output;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        synchronized void send(String message) {
            output.println(message);
        }

        public void run() {

            try {

                input = new BufferedReader(
                    new InputStreamReader(
                        socket.getInputStream()
                    )
                );

                output = new PrintWriter(
                    socket.getOutputStream(), true
                );

                String message;

                while ((message = input.readLine()) != null) {

                    String[] data = message.split("\\|", 5);

                    if (data[0].equals("REPORT")) {

                        String type = data[1];
                        String item = data[2];
                        String location = data[3];
                        String contact = data[4];

                        String report = type + " | " + item
                            + " | Location: " + location
                            + " | Contact: " + contact;

                        if (saveItem(report)) {

                            System.out.println(
                                "\nNew Report Saved: " + report
                            );

                            send("ACK|Item saved successfully!");

                            broadcast(report, this);

                        } else {

                            send("ACK|Unable to save item!");
                        }
                    }

                    else if (data[0].equals("SEARCH")) {

                        String keyword = data[1];
                        boolean found = false;

                        synchronized (items) {

                            for (String report : items) {

                                if (report.toLowerCase()
                                    .contains(keyword.toLowerCase())) {

                                    send("RESULT|" + report);
                                    found = true;
                                }
                            }
                        }

                        if (!found) {
                            send("RESULT|No matching items found.");
                        }

                        send("END");
                    }

                    else if (data[0].equals("EXIT")) {
                        break;
                    }
                }

            } catch (IOException e) {

                System.out.println("Client disconnected.");

            } finally {

                clients.remove(this);

                try {
                    socket.close();
                } catch (IOException e) {
                    System.out.println(e);
                }
            }
        }
    }
}
