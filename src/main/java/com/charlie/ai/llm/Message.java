package com.charlie.ai.llm;


import java.util.List;

public record Message(String role, String content, List<ToolCall> toolCalls, String toolCallId) {

    public Message(String role, String content) {
        this(role, content, null, null);
    }

    public static Message system(String content) {
        return new Message("system", content);
    }

    public static Message user(String content) {
        return new Message("user", content);
    }

    public static Message assistant(String content) {
        return new Message("assistant", content);
    }

    /**
     * assistant 消息携带工具调用请求（模型说：请帮我执行这些工具）。
     */
    public static Message assistantToolCalls(List<ToolCall> toolCalls) {
        return new Message("assistant", "", toolCalls, null);
    }

    /**
     * assistant 消息同时携带正文与工具调用请求。
     * <p>
     * 多轮工具调用回填时必须使用本方法：模型的这一轮回复（content + tool_calls）
     * 需要原样进入上下文，后续 tool 消息的 tool_call_id 才找得到对应来源。
     */
    public static Message assistantWithToolCalls(String content, List<ToolCall> toolCalls) {
        return new Message("assistant", content == null ? "" : content, toolCalls, null);
    }

    /** 工具结果回填消息：按 tool_call_id 对号入座。 */
    public static Message tool(String toolCallId, String content) {
        return new Message("tool", content, null, toolCallId);
    }


}
