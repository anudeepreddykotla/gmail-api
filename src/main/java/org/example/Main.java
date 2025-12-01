package org.example;

import org.example.services.GmailReadService;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Gmail CLI App ===");
        System.out.println("Type 'start' or 'yes' to begin.");
        System.out.print("> ");

        String input = scanner.nextLine().trim().toLowerCase();

        if (!input.equals("start") && !input.equals("yes")) {
            System.out.println("Exiting...");
            return;
        }

        GmailReadService reader = new GmailReadService();

        boolean running = true;

        while (running) {
            System.out.println("\n=== Main Menu ===");
            System.out.println("1. Read latest emails");
            System.out.println("2. Read a specific email");
            System.out.println("3. Search by sender email");
            System.out.println("4. Mark all messages as read");
            System.out.println("5. Exit\n");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> {
                    System.out.println("How many emails?");
                    System.out.print("> ");
                    int count = Integer.parseInt(scanner.nextLine());

                    var ids = reader.listMessageIds(count);

                    for (String id : ids) {
                        var email = reader.getMessage(id);
                        System.out.println("\n--- Email ---");
                        System.out.println("ID: " + email.id);
                        System.out.println("From: " + email.from);
                        System.out.println("Subject: " + email.subject);
                        System.out.println("Body:");
                        System.out.println(email.body);
                    }
                }

                case "2" -> {
                    System.out.println("Enter Email ID:");
                    System.out.print("> ");
                    String id = scanner.nextLine();

                    var email = reader.getMessage(id);

                    System.out.println("\n--- Email ---");
                    System.out.println("ID: " + email.id);
                    System.out.println("From: " + email.from);
                    System.out.println("Subject: " + email.subject);
                    System.out.println("Body:");
                    System.out.println(email.body);
                }

                case "3" -> {
                    System.out.println("Enter sender email:");
                    System.out.print("> ");
                    String sender = scanner.nextLine().trim();

                    var response = reader.searchBySender(sender);

                    if (response.isEmpty()) {
                        System.out.println("No emails found from " + sender);
                    } else {
                        for (var email : response) {
                            System.out.println("\n--- Email ---");
                            System.out.println("From: " + email.from);
                            System.out.println("Subject: " + email.subject);
                            System.out.println("Body:");
                            System.out.println(email.body);
                        }
                    }
                }

                case "4" -> {
                    System.out.println("Marking all messages as read...");

                    reader.markAllAsRead();

                    System.out.println("Finished.");
                }

                case "5" -> {
                    running = false;
                    System.out.println("Goodbye!");
                }

                default -> System.out.println("Invalid choice. Try again.");
            }
        }
    }
}
