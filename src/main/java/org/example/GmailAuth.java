package org.example;

import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;

import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.ListMessagesResponse;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.List;

public class GmailAuth {

    private static final List<String> SCOPES = List.of(
            GmailScopes.GMAIL_READONLY // you can also add GmailScopes.GMAIL_SEND
    );

    private static final String CREDENTIALS_FILE_PATH = "credentials.json";

    public static void main(String[] args) throws Exception {

        var httpTransport = GoogleNetHttpTransport.newTrustedTransport();

        // Load client secrets
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(
                GsonFactory.getDefaultInstance(),
                new InputStreamReader(new FileInputStream(CREDENTIALS_FILE_PATH))
        );

        // Build flow
        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                httpTransport,
                GsonFactory.getDefaultInstance(),
                clientSecrets,
                SCOPES
        ).setDataStoreFactory(new FileDataStoreFactory(Paths.get("tokens").toFile()))
                .setAccessType("offline")
                .build();

        // Local server receiver listens on http://localhost:8888
        LocalServerReceiver receiver = new LocalServerReceiver.Builder()
                .setPort(8888)
                .build();

        // Authorize and get credential
        var credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");

        // Build Gmail service
        Gmail service = new Gmail.Builder(httpTransport, GsonFactory.getDefaultInstance(), credential)
                .setApplicationName("Gmail API Demo")
                .build();

        // Fetch emails (first 10)
        ListMessagesResponse response = service.users().messages().list("me").setMaxResults(10L).execute();

        System.out.println("Fetched message IDs:");
        if (response.getMessages() != null) {
            response.getMessages().forEach(msg -> System.out.println(msg.getId()));
        } else {
            System.out.println("No messages found.");
        }
    }
}
