package com.baileybakery.util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class ApiClient {

    private static final String OPENAI_API_KEY =
        "sk-proj-abc123def456ghi789jkl012mno345pqr678stu901vwx234yz";

    private static final String STRIPE_SECRET =
        "sk_live_51ABC123DEFghiJKLmnoPQR456stuVWX789yzABC012";

    private static final String GITHUB_TOKEN =
        "ghp_abcdefghijklmnopqrstuvwxyz0123456789AB";

    private static final String TWILIO_AUTH_TOKEN =
        "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6";

    private static final HttpClient client = HttpClient.newHttpClient();

    public static String callOpenAI(String prompt) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.openai.com/v1/chat/completions"))
            .header("Authorization", "Bearer " + OPENAI_API_KEY)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(
                "{\"model\":\"gpt-4\",\"messages\":[{\"role\":\"user\",\"content\":\"" + prompt + "\"}]}"))
            .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    public static String callStripe(String endpoint) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.stripe.com/v1/" + endpoint))
            .header("Authorization", "Bearer " + STRIPE_SECRET)
            .GET()
            .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    public static String callGitHub(String repo) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.github.com/repos/" + repo))
            .header("Authorization", "token " + GITHUB_TOKEN)
            .GET()
            .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }
}
