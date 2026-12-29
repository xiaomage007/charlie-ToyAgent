package com.charlie.ai.agent.step11;


import java.util.*;

public final class ToolRegistry {

    private final Map<String, ToolDefinition> tools = new HashMap<>();

    /**
     * 注册一个工具到当前注册表 —— <b>注册即生效</b>：
     * 注册完成后，下一次构造 LLM 请求时 {@link #toolSchemas()} 会把这个工具的 function schema
     * 一并放进请求体的 {@code tools} 字段，模型立刻就能看到并调用它，
     * 无需修改任何提示词或业务代码；反过来，工具被移除后它也会从下一次请求中消失。
     *
     * <p><b>返回值的语义（重点）：</b>
     * 返回的<b>不是</b>“注册成功”的标记，而是��个<b>注销句柄</b>（deregister handle）：
     * 执行它（{@code handle.run()}）会把刚才注册的工具从注册表中移除。
     * 典型用法是「作用域注册」——把工具的可见范围限定在一段会话 / 一次任务内：
     *
     * <pre>{@code
     * Runnable unregister = registry.register(new WeatherTool());
     * try {
     *     // 这个作用域内，模型请求的 tools 字段里带着 WeatherTool
     *     agent.chat("北京今天天气？");
     * } finally {
     *     unregister.run();   // 作用域结束，工具立即从后续请求中消失
     * }
     * }</pre>
     *
     * <p><b>线程安全：</b>
     * 方法整体在 {@code this} 监视器锁下执行，与其余 {@code synchronized} 方法
     * （{@link #lookup()}、{@link #toolSchemas()}、{@link #clear()} 等）互斥，
     * 因此「注册 / 注销」与「读取清单」之间不会看到中间态，不会出现半更新的 tools 列表。
     * 返回的 Runnable 内部再次 {@code synchronized (ToolRegistry.this)}，
     * 锁的是同一个监视器（Java 锁可重入），所以即便在已经持锁的代码块里 run 也不会死锁。
     *
     * <p><b>边界条件与已知风险：</b>
     * <ul>
     *   <li><b>重名即覆盖</b>：{@code tools} 以 {@link ToolDefinition#name()} 为 key，
     *       重复注册同名工具不会报错，而是<b>静默替换</b>成后注册的那个。
     *       工具名是模型侧唯一的寻址键，重名意味着“模型最终调到的是谁”取决于注册顺序，
     *       建议工具名全局唯一并带业务前缀（如 {@code fs_read}、{@code shell_exec}）。</li>
     *   <li><b>注销句柄的 ABA 风险</b>：句柄是<b>按工具名</b>删除，而不是按注册实例删除。
     *       如果同名工具在此之后被重新注册过，再执行旧句柄会把<b>新注册的那个</b>一并移除，
     *       而当初注册的那个早已不在表里。需要严格配对时，请保证「注册 → 注销」在同一作用域内一一对应。</li>
     *   <li><b>name 必须稳定且非空</b>：注销时用的是捕获对象的 {@code name()}，
     *       若实现类的 {@code name()} 返回值随状态变化，注销会删错 key；
     *       name 为 null 时会落到 HashMap 的 null key 上，协议层将生成非法 tools 条目，
     *       因此注册前请自行做非空 / 非空白校验。</li>
     *   <li><b>参数不可为 null</b>：{@code tool} 为 null 会在 {@code tool.name()} 处直接抛 NPE。</li>
     *   <li><b>注销基本幂等</b>（在名字未被重新占用的前提下）：句柄重复 run 不会报错，
     *       第二次 remove 是个 no-op。</li>
     * </ul>
     *
     * @param tool 要注册的工具实现；其 {@link ToolDefinition#name()} 决定协议里的 function.name，
     *             {@code description()} / {@code parameters()} 决定模型如何理解与调用它
     * @return 注销句柄，{@code run()} 即从注册表中移除该工具
     */
    public synchronized Runnable register(ToolDefinition tool) {
        // 以工具名为 key 写入：同名工具即覆盖（不抛错），这是 tools 协议寻址的要求
        tools.put(tool.name(), tool);
        // 返回注销句柄，调用方在作用域结束时（或 finally 块里）run() 即可移除
        return () -> {
            synchronized (ToolRegistry.this) {
                // 注意：按名字删除 —— 同名被重新注册过时会误删新实例（见上方 ABA 风险说明）
                tools.remove(tool.name());
            }
        };
    }

    public synchronized Optional<ToolDefinition> lookup(String name) {
        return Optional.ofNullable(name == null ? null : tools.get(name));
    }

    public synchronized int size() {
        return tools.size();
    }

    /**
     * 是否为空。
     */
    public synchronized boolean isEmpty() {
        return tools.isEmpty();
    }

    /**
     * 清空注册表（重置场景时使用）。
     */
    public synchronized void clear() {
        tools.clear();
    }

    /**
     * 把当前目录收集成 OpenAI tools 协议的完整清单（每个工具调 {@link ToolDefinition#toolSchema()}）——
     * <b>这个列表就是请求体里的 tools 字段</b>：模型能调用什么，完全由注册表当前内容决定。
     * 注册即生效，注销即消失，无需改任何代码或提示词。
     */
    public synchronized List<Map<String, Object>> toolSchemas() {
        List<Map<String, Object>> schemas = new ArrayList<>();
        for (ToolDefinition t : tools.values()) {
            schemas.add(t.toolSchema());
        }
        return schemas;
    }

    /**
     * 人读版工具清单（本地「查看工具清单」指令、轨迹展示用）——
     * 协议层的清单见 {@link #toolSchemas()}，这份只是同一目录的文本投影。
     */
    public synchronized String promptCatalog() {
        StringBuilder sb = new StringBuilder();
        for (ToolDefinition t : tools.values()) {
            sb.append("- ")
                    .append(t.name())
                    .append("(");
            int i = 0;
            for (Map.Entry<String, Object> p : t.parameters()
                    .entrySet()) {
                if (i++ > 0) sb.append(", ");
                sb.append(p.getKey());
                Object type = p.getValue() instanceof Map<?, ?> m ? m.get("type") : null;
                if (type != null) sb.append(": ")
                        .append(type);
            }
            sb.append(") — ")
                    .append(t.description())
                    .append("\n");
        }
        return sb.toString();
    }

}