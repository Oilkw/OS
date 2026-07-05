package pryaniki.command.impl;

import pryaniki.command.Command;
import net.minecraft.util.Formatting;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static pryaniki.IMinecraft.mc;

public class AICommand extends Command {

    private static final String API_URL = "https://integrate.api.nvidia.com/v1";
    private static final String API_KEY = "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";
    private static final int MAX_REQUESTS_PER_PLAYER = 100;

    private static final Map<String, Integer> playerRequests = new HashMap<>();
    private static final Map<String, List<Message>> playerHistory = new HashMap<>();
    private static final int MAX_HISTORY = 6;
    private static String lastResetDate = "";

    public AICommand() {
        super("ai", "Задать вопрос нейросети");
    }

    @Override
    public void execute(String label, String[] args) {
        if (mc.player == null) return;

        String playerName = mc.player.getName().getString();
        checkDailyReset();
        playerHistory.putIfAbsent(playerName, new ArrayList<>());

        if (args.length == 0) {
            logDirect("Использование: .ai <вопрос>", Formatting.RED);
            logDirect("Команды: .ai clear - очистить историю, .ai limit - проверить лимит", Formatting.GRAY);
            return;
        }

        if (args[0].equalsIgnoreCase("clear")) {
            playerHistory.get(playerName).clear();
            logDirect("[AI] История диалога очищена!", Formatting.GREEN);
            return;
        }

        if (args[0].equalsIgnoreCase("limit")) {
            int used = playerRequests.getOrDefault(playerName, 0);
            logDirect("Использовано запросов: " + used + "/" + MAX_REQUESTS_PER_PLAYER, Formatting.GRAY);
            return;
        }

        int requestsUsed = playerRequests.getOrDefault(playerName, 0);
        if (requestsUsed >= MAX_REQUESTS_PER_PLAYER) {
            logDirect("Ты исчерпал лимит запросов на сегодня (" + MAX_REQUESTS_PER_PLAYER + ")", Formatting.RED);
            return;
        }

        StringBuilder question = new StringBuilder();
        for (String arg : args) {
            question.append(arg).append(" ");
        }
        final String finalQuestion = question.toString().trim();

        if (finalQuestion.isEmpty()) {
            logDirect("Что хочешь спросить?", Formatting.RED);
            return;
        }

        logDirect("AI: Думаю...", Formatting.GRAY);
        playerRequests.put(playerName, requestsUsed + 1);
        playerHistory.get(playerName).add(new Message("user", finalQuestion));

        CompletableFuture.supplyAsync(() -> askAI(playerName))
                .thenAccept(answer -> {
                    logDirect("[AI] " + answer, Formatting.AQUA);
                    playerHistory.get(playerName).add(new Message("assistant", answer));
                    List<Message> history = playerHistory.get(playerName);
                    while (history.size() > MAX_HISTORY) {
                        history.remove(0);
                    }
                })
                .exceptionally(ex -> {
                    logDirect("[AI] Ошибка: " + ex.getMessage(), Formatting.RED);
                    return null;
                });
    }

    private void checkDailyReset() {
        String today = LocalDate.now().toString();
        if (!today.equals(lastResetDate)) {
            playerRequests.clear();
            lastResetDate = today;
        }
    }

    private String askAI(String playerName) {
        try {
            HttpURLConnection conn = (HttpURLConnection) URI.create(API_URL).toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + API_KEY);
            conn.setDoOutput(true);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);

            List<Message> history = playerHistory.get(playerName);
            int startIndex = Math.max(0, history.size() - MAX_HISTORY);

            StringBuilder messagesJson = new StringBuilder("[");
            messagesJson.append("{\"role\":\"system\",\"content\":\"Ты полезный AI. Отвечай кратко.\"}");
            for (int i = startIndex; i < history.size(); i++) {
                Message msg = history.get(i);
                messagesJson.append(",{\"role\":\"").append(msg.role)
                        .append("\",\"content\":\"").append(escapeJson(msg.content)).append("\"}");
            }
            messagesJson.append("]");

            String body = String.format("{\"model\":\"deepseek-ai/deepseek-v4-pro\",\"messages\":%s,\"max_tokens\":300}", messagesJson);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() != 200) {
                return "Ошибка: " + conn.getResponseCode();
            }

            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) response.append(line);
                String answer = extractAnswer(response.toString());
                if (answer.isEmpty()) return "Не удалось получить ответ";
                if (answer.length() > 400) answer = answer.substring(0, 397) + "...";
                return answer;
            }
        } catch (Exception e) {
            return "Ошибка: " + e.getMessage();
        }
    }

    private String extractAnswer(String json) {
        String marker = "\"content\":\"";
        int idx = json.indexOf(marker);
        if (idx == -1) return "";
        int start = idx + marker.length();
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < json.length()) {
                sb.append(json.charAt(++i));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    private static class Message {
        final String role;
        final String content;

        Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
