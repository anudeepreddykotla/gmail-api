package org.example.services;

import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.*;
import org.example.auth.GmailAuth;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.ModifyMessageRequest;
import com.google.api.client.googleapis.json.GoogleJsonResponseException;


public class GmailReadService {

    private final Gmail gmailService;

    public GmailReadService() throws Exception {
        this.gmailService = GmailAuth.getGmailService();
    }

    // Fetches the last N message IDs
    public List<String> listMessageIds(int max) throws IOException {
        ListMessagesResponse response = gmailService.users().messages()
                .list("me")
                .setMaxResults((long) max)
                .execute();

        List<String> ids = new ArrayList<>();

        if (response.getMessages() != null) {
            for (Message m : response.getMessages()) {
                ids.add(m.getId());
            }
        }

        return ids;
    }

    // Fetch full message with subject, sender, and body
    public EmailMessage getMessage(String messageId) throws IOException {
        Message message = gmailService.users().messages()
                .get("me", messageId)
                .setFormat("full")
                .execute();

        String subject = "";
        String from = "";
        String body = extractBody(message);

        // Parse headers
        for (MessagePartHeader header : message.getPayload().getHeaders()) {
            if (header.getName().equalsIgnoreCase("Subject")) {
                subject = header.getValue();
            }
            if (header.getName().equalsIgnoreCase("From")) {
                from = header.getValue();
            }
        }

        return new EmailMessage(messageId, subject, from, body);
    }

    // Extract body (plain text or HTML)
    private String extractBody(Message message) {
        MessagePart payload = message.getPayload();

        if (payload.getBody() != null && payload.getBody().getData() != null) {
            return decode(payload.getBody().getData());
        }

        if (payload.getParts() != null) {
            for (MessagePart part : payload.getParts()) {
                if (part.getMimeType().equals("text/plain") ||
                        part.getMimeType().equals("text/html")) {
                    return decode(part.getBody().getData());
                }
            }
        }

        return "";
    }

    // Gmail encodes bodies in Base64-URL format
    private String decode(String data) {
        return new String(Base64.getUrlDecoder().decode(data));
    }

    public List<EmailMessage> searchBySender(String sender) throws IOException {
        var listResponse = gmailService.users().messages()
                .list("me")
                .setQ("from:" + sender)
                .execute();

        List<EmailMessage> result = new ArrayList<>();

        if (listResponse.getMessages() == null) return result;

        for (var m : listResponse.getMessages()) {
            result.add(getMessage(m.getId()));
        }

        return result;
    }

    public boolean markAllAsRead() {
        int markedCount = 0;

        try {
            ListMessagesResponse response = gmailService.users()
                    .messages()
                    .list("me")
                    .setQ("is:unread")
                    .execute();

            if (response == null) {
                System.err.println("Gmail API returned null response while listing unread messages.");
                return false;
            }

            // Handle pagination, just in case there are many unread messages
            while (response != null && response.getMessages() != null && !response.getMessages().isEmpty()) {
                for (Message msg : response.getMessages()) {
                    try {
                        ModifyMessageRequest mods = new ModifyMessageRequest()
                                .setRemoveLabelIds(Collections.singletonList("UNREAD"));

                        gmailService.users()
                                .messages()
                                .modify("me", msg.getId(), mods)
                                .execute();

                        markedCount++;
                    } catch (GoogleJsonResponseException e) {
                        System.err.println("Failed to mark message " + msg.getId() +
                                " as read. Status: " + e.getStatusCode() +
                                ", details: " + e.getDetails());
                        // continue with next message
                    } catch (IOException e) {
                        System.err.println("I/O error while marking message " + msg.getId() +
                                " as read: " + e.getMessage());
                        // decide whether to continue or abort; here we continue
                    }
                }

                // Get next page, if any
                String nextPageToken = response.getNextPageToken();
                if (nextPageToken == null) {
                    break;
                }

                response = gmailService.users()
                        .messages()
                        .list("me")
                        .setQ("is:unread")
                        .setPageToken(nextPageToken)
                        .execute();
            }

            if (markedCount == 0) {
                System.out.println("No unread messages found.");
            } else {
                System.out.println("Marked " + markedCount + " messages as read");
            }

            return true;

        } catch (GoogleJsonResponseException e) {
            System.err.println("Gmail API error while listing unread messages. Status: "
                    + e.getStatusCode() + ", details: " + e.getDetails());
            return false;
        } catch (IOException e) {
            System.err.println("I/O error while listing unread messages: " + e.getMessage());
            return false;
        } catch (Exception e) {
            System.err.println("Unexpected error while marking messages as read:");
            e.printStackTrace();
            return false;
        }
    }


    // POJO to return clean email data
    public static class EmailMessage {
        public String id;
        public String subject;
        public String from;
        public String body;

        public EmailMessage(String id, String subject, String from, String body) {
            this.id = id;
            this.subject = subject;
            this.from = from;
            this.body = body;
        }
    }
}
