package com.example;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.Scanner;
import java.util.TreeMap;

public class Main {

    public static void main(String[] args) {
        String webhook = System.getenv("DISCORD_WEBHOOK");
        if (webhook == null || webhook.isEmpty()) {
            System.err.println("Error: DISCORD_WEBHOOK environment variable is not set.");
            System.err.println("Set it with: export DISCORD_WEBHOOK=\"your_webhook_url\"");
            System.exit(1);
        }

        Map<String, String> contacts = loadContacts();
        if (contacts.isEmpty()) {
            System.out.println("Warning: No contacts loaded. You can add them to contacts.properties");
        }

        Scanner scanner = new Scanner(System.in);
        HttpClient client = HttpClient.newHttpClient();

        System.out.println("--- C4 QUOTE LOGGER ---");
        System.out.println("Napiste 'exit' pro ukonceni.");

        while (true) {
            System.out.print("\nQuote (Hlaska) > ");
            String quote = scanner.nextLine();
            if (quote.equalsIgnoreCase("exit")) break;
            if (quote.trim().isEmpty()) continue;

            System.out.println("Kdo to rekl?");

            String[] keys = contacts.keySet().toArray(new String[0]);
            for (int i = 0; i < keys.length; i++) {
                System.out.println("  [" + (i + 1) + "] " + keys[i]);
            }
            System.out.println(
                "  ... nebo proste napiste jine jmeno rucne (napr. 'Petr')"
            );

            System.out.print("Vyber > ");
            String selection = scanner.nextLine();

            String selectedID = "";
            String selectedName = "";

            try {
                int index = Integer.parseInt(selection) - 1;
                if (index >= 0 && index < keys.length) {
                    selectedName = keys[index];
                    selectedID = contacts.get(selectedName);
                } else {
                    selectedName = selection;
                    selectedID = "";
                }
            } catch (NumberFormatException e) {
                if (contacts.containsKey(selection)) {
                    selectedName = selection;
                    selectedID = contacts.get(selection);
                } else {
                    selectedName = selection;
                    selectedID = "";
                }
            }

            String authorTag = selectedID.isEmpty()
                ? selectedName
                : "<@" + selectedID + ">";

            String safeQuote = quote.replace("\"", "\\\"");

            String jsonPayload =
                "{" +
                "\"content\": \"\\\"" +
                safeQuote +
                "\\\"\\n" +
                authorTag +
                "\"" +
                "}";

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(webhook))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

            try {
                HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
                );
                if (response.statusCode() == 204) {
                    System.out.println(
                        "   [Odeslano: \"" +
                            quote +
                            "\" - " +
                            selectedName +
                            "]"
                    );
                }
            } catch (Exception e) {
                System.out.println("   [Chyba] Nelze odeslat zpravu.");
            }
        }
    }

    private static Map<String, String> loadContacts() {
        Map<String, String> contacts = new TreeMap<>();
        Properties props = new Properties();

        try (InputStreamReader reader = new InputStreamReader(
                new FileInputStream("contacts.properties"), StandardCharsets.UTF_8)) {
            props.load(reader);
            for (String name : props.stringPropertyNames()) {
                contacts.put(name, props.getProperty(name));
            }
        } catch (IOException e) {
            // contacts.properties not found - that's okay, user can enter names manually
        }

        return contacts;
    }
}
