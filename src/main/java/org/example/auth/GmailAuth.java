package org.example.auth;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.List;

public class GmailAuth {

    private static final String APPLICATION_NAME = "Gmail API Java App";
    private static final GsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static Gmail gmailService;

    // Load credentials.json from resources
    private static GoogleClientSecrets getClientSecrets() throws Exception {
        InputStream in = GmailAuth.class.getResourceAsStream("/credentials.json");
        if (in == null) {
            throw new RuntimeException("credentials.json not found in resources folder!");
        }
        return GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));
    }

    // Build authorized Gmail service
    public static Gmail getGmailService() throws Exception {
        if (gmailService != null) {
            return gmailService; // reuse existing instance
        }

        final NetHttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT,
                JSON_FACTORY,
                getClientSecrets(),
                List.of(GmailScopes.GMAIL_MODIFY))  // You can expand scopes later
                .setDataStoreFactory(new FileDataStoreFactory(
                        Paths.get("src/main/resources/tokens").toFile()))
                .setAccessType("offline")
                .build();

        LocalServerReceiver receiver = new LocalServerReceiver.Builder()
                .setPort(8888)
                .build();

        var credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");

        gmailService = new Gmail.Builder(HTTP_TRANSPORT, JSON_FACTORY, credential)
                .setApplicationName(APPLICATION_NAME)
                .build();

        return gmailService;
    }
}
