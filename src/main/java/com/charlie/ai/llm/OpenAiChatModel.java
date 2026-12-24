package com.charlie.ai.llm;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public final class OpenAiChatModel implements ChatModel {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // http://127.0.0.1:8777/ http://127.0.0.1:8777
    public OpenAiChatModel(String baseUrl, String apiKey, String model) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String chat(List<Message> messages) {
        LinkedHashMap<Object, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages.stream()
                .map(m -> Map.of("role", m.role(), "content", m.content()))
                .toList());
        body.put("temperature", 0.7);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(body)))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("模型调用失败 HTTP " + response.statusCode() + ": " + response.body());
            }
            Object root = Json.parse(response.body());
            Object choices = ((Map<?, ?>) root).get("choices");
            Object first = ((List<?>) choices).get(0);
            Object message = ((Map<?, ?>) first).get("message");

            return String.valueOf(((Map<?, ?>) message).get("content"));
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }

    }

    //{
    //    "choices": [
    //        {
    //            "finish_reason": "tool_calls",
    //            "index": 0,
    //            "logprobs": null,
    //            "matched_stop": null,
    //            "message": {
    //                "content": "",
    //                "reasoning_content": "The user wants to know the weather in Beijing. I should call the get_weather tool for Beijing.",
    //                "role": "assistant",
    //                "tool_calls": [
    //                    {
    //                        "function": {
    //                            "arguments": "{\"city\": \"北京\"}",
    //                            "name": "get_weather"
    //                        },
    //                        "id": "call_eafb5d4bc3214f7c8e9402f5",
    //                        "index": 0,
    //                        "type": "function"
    //                    }
    //                ]
    //            }
    //        }
    //    ],
    //    "created": 1793023200,
    //    "id": "8da4566827c04b719757fa4bf77dc790",
    //    "metadata": {
    //        "weight_version": "default",
    //        "weight_versions": [
    //            {
    //                "end": 67,
    //                "start": 0,
    //                "version": "default"
    //            }
    //        ]
    //    },
    //    "model": "deepseek_for_coding",
    //    "object": "chat.completion",
    //    "usage": {
    //        "completion_tokens": 67,
    //        "prompt_tokens": 292,
    //        "prompt_tokens_details": {
    //            "cached_tokens": 256
    //        },
    //        "reasoning_tokens": 22,
    //        "total_tokens": 359
    //    }
    //}
    @Override
    public ChatResponse chat(List<Message> messages, List<Map<String, Object>> tools) {
        LinkedHashMap<Object, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages.stream()
                .map(OpenAiChatModel::toWire)
                .toList());
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
        }
        body.put("temperature", 0.7);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(body)))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("模型调用失败 HTTP " + response.statusCode() + ": " + response.body());
            }

            Object root = Json.parse(response.body());
            Object choices = ((Map<?, ?>) root).get("choices");
            Object first = ((List<?>) choices).get(0);
            Object message = ((Map<?, ?>) first).get("message");

            Object contentObj = ((Map<?, ?>) message).get("content");
            String content = contentObj == null ? "" : String.valueOf(contentObj);

            List<ToolCall> toolCalls = new ArrayList<>();

            Object rawCalls = ((Map<?, ?>) message).get("tool_calls");
            if (rawCalls instanceof List<?> list) {
                for (Object item : list) {
                    Map<?, ?> call = (Map<?, ?>) item;
                    Map<?, ?> fn = (Map<?, ?>) call.get("function");
                    toolCalls.add(new ToolCall(String.valueOf(call.get("id")), Json.str(fn, "name"),
                            Json.str(fn, "arguments")));
                }
            }

            return new ChatResponse(content, List.copyOf(toolCalls));
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }

    }

    /**
     * {
     * "id": "chatcmpl-tool-001",
     * "object": "chat.completion",
     * "created": 1764719970,
     * "model": "gpt-4o",
     * "choices": [
     * {
     * "index": 0,
     * "message": {
     * "role": "assistant",
     * "content": null,
     * "refusal": null,
     * "tool_calls": [
     * {
     * "id": "call_001",
     * "type": "function",
     * "function": {
     * "name": "get_weather",
     * "arguments": "{\"city\":\"北京\"}"
     * }
     * }
     * ]
     * },
     * "logprobs": null,
     * "finish_reason": "tool_calls"
     * }
     * ],
     * "usage": {
     * "prompt_tokens": 98,
     * "completion_tokens": 16,
     * "total_tokens": 114,
     * "prompt_tokens_details": {
     * "cached_tokens": 0
     * },
     * "completion_tokens_details": {
     * "reasoning_tokens": 0
     * }
     * },
     * "service_tier": "default",
     * "system_fingerprint": "fp_44709d6fcb"
     * }
     *
     * @param m
     * @return map
     */
    private static Map<String, Object> toWire(Message m) {
        Map<String, Object> wire = Json.obj();
        wire.put("role", m.role());
        if (m.toolCalls() != null && !m.toolCalls()
                .isEmpty()) {
            wire.put("tool_calls", m.toolCalls()
                    .stream()
                    .map(toolCall -> {
                        Map<String, Object> fn = Json.obj();
                        fn.put("name", toolCall.name());
                        fn.put("arguments", toolCall.argumentsJson());

                        Map<String, Object> call = Json.obj();
                        call.put("id", toolCall.id());
                        call.put("type", "function");
                        call.put("function", fn);

                        return call;
                    })
                    .toList());
            if (m.content() != null && !m.content()
                    .isBlank()) {
                wire.put("content", m.content());
            }
        } else {

            // {
            //  "role": "tool",
            //  "tool_call_id": "call_001",
            //  "content": "{\"temp\":22,\"weather\":\"晴\"}"
            //}
            wire.put("content", m.content() == null ? "" : m.content());

            if ("tool".equals(m.role())) {
                wire.put("tool_call_id", m.toolCallId());
            }
        }
        return wire;
    }

}