
import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Client {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        try {

            Socket socket = new Socket("localhost", 5000);

            BufferedReader input = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );

            PrintWriter output = new PrintWriter(
                socket.getOutputStream(), true
            );

            System.out.println("Connected to Smart Lost & Found Server!");

            // Receive messages continuously
            Thread receiver = new Thread(() -> {

                try {
                    String message;

                    while ((message = input.readLine()) != null) {

                        String[] data = message.split("\\|", 2);

                        if (data[0].equals("ALERT")) {
                            System.out.println(
                                "\n*** NEW ITEM ALERT ***"
                            );
                            System.out.println(data[1]);
                        }

                        else if (data[0].equals("ACK")) {
                            System.out.println("\n" + data[1]);
                        }

                        else if (data[0].equals("RESULT")) {
                            System.out.println(data[1]);
                        }

                        else if (data[0].equals("END")) {
                            System.out.println("Search completed.");
                        }
                    }

                } catch (IOException e) {
                    System.out.println("Server connection closed.");
                }
            });

            receiver.setDaemon(true);
            receiver.start();

            // Main menu
            while (true) {

                System.out.println("\n===== SMART LOST & FOUND =====");
                System.out.println("1. Report Lost Item");
                System.out.println("2. Report Found Item");
                System.out.println("3. Search Item");
                System.out.println("4. Exit");

                System.out.print("Enter your choice: ");

                String choice = sc.nextLine();

                if (choice.equals("1") || choice.equals("2")) {

                    String type = choice.equals("1")
                        ? "LOST" : "FOUND";

                    System.out.print("Enter item name: ");
                    String item = sc.nextLine();

                    System.out.print("Enter location: ");
                    String location = sc.nextLine();

                    System.out.print("Enter contact: ");
                    String contact = sc.nextLine();

                    output.println(
                        "REPORT|" + type + "|" + item
                        + "|" + location + "|" + contact
                    );
                }

                else if (choice.equals("3")) {

                    System.out.print("Enter item to search: ");
                    String keyword = sc.nextLine();

                    output.println("SEARCH|" + keyword);
                }

                else if (choice.equals("4")) {

                    output.println("EXIT");
                    socket.close();

                    System.out.println("Thank you for using our application!");
                    break;
                }

                else {
                    System.out.println("Invalid choice!");
                }
            }

        } catch (IOException e) {
            System.out.println("Connection Error: " + e);
        }

        sc.close();
    }
}
