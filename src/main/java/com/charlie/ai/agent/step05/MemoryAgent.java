package com.charlie.ai.agent.step05;

import com.charlie.ai.agent.Agent;
import com.charlie.ai.llm.ChatModel;
import com.charlie.ai.llm.Message;
import com.charlie.ai.llm.Models;
import com.charlie.ai.llm.OpenAiChatModel;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public interface MemoryAgent extends Agent {

    class Impl implements MemoryAgent {

        private final ChatModel model;

        private static final int MAX_SHOT_MESSAGES = 4;

        private final Path file;

        private final List<Message> shorMemory = new ArrayList<>();

        private final Map<String, String> database = new LinkedHashMap<>();

        private String summary = "";

        public Impl(ChatModel model, Path file) {
            this.model = model;
            this.file = file;
            loadFile();
        }

        public Impl(ChatModel model) {
            this(model, Path.of("runtime", "step05-memory.properties"));
        }

        private void loadFile() {
            Properties properties = new Properties();
            if (Files.exists(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    properties.load(in);
                    for (String key : properties.stringPropertyNames()) {
                        if (key.startsWith("db.")) {
                            database.put(key.substring(3), properties.getProperty(key));
                        }
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("读取长期记忆失败", e);
                }
            }
        }

        private void saveFile() {
            try {
                Files.createDirectories(file.getParent());
                Properties properties = new Properties();
                database.forEach((k, v) -> properties.setProperty("db." + k, v));
                try (OutputStream out = Files.newOutputStream(file)) {
                    properties.store(out, "Step05 long-term memory");
                }
            } catch (IOException e) {
                throw new IllegalStateException("写入长期记忆失败", e);
            }
        }

        private String readMemoryText() {
            if (database.isEmpty()) return "空";
            return String.join("\n", database.keySet()
                    .stream()
                    .map(k -> k + " = " + database.get(k))
                    .toList());
        }

        private List<Message> buildContext(String databaseMemory) {
            List<Message> context = new ArrayList<>();

            context.add(Message.system("""
                    你是一个有记忆的助手，回答时优先使用“记忆区”里的信息。
                    如果记忆里没有，就明确说不知道，不要编造。
                    """));

            context.add(Message.system("【长期记忆/文件】\n" + readMemoryText()));
            context.add(Message.system("【结构记忆/数据库】\n" + databaseMemory));

            if (!summary.isEmpty()) {
                context.add(Message.system("【压缩摘要】\n" + summary));
            }

            context.addAll(shorMemory);
            return context;
        }

        private String recallDatabase(String input) {
            String k;
            if (input.contains("咖啡")) k = "coffee";
            else if (input.contains("项目")) k = "project";
            else if (input.contains("名字")) k = "name";
            else k = "";
            if (k.isBlank() || !database.containsKey(k)) {
                return "没有命中";
            }
            return k + "=" + database.get(k);
        }

        private String clip(String text) {
            String value = text.replaceAll("\\s+", " ")
                    .trim();
            return value.length() > 28 ? value.substring(0, 28) + "..." : value;
        }

        private void compress() {
            Message question = shorMemory.remove(0);
            Message answer = shorMemory.remove(0);

            String digest = clip(question.content()) + "->" + clip(answer.content());
            summary = summary.isEmpty() ? digest : summary + digest;
        }

        public void rememberInDatabase(String k, String v) {
            database.put(k, v);
            saveFile();
        }

        @Override
        public String name() {
            return "Step05 - 上下文记忆";
        }

        @Override
        public String chat(String input) {
            shorMemory.add(Message.user(input));

            if (shorMemory.size() > MAX_SHOT_MESSAGES) {
                compress();
            }

            String databaseMemory = recallDatabase(input);
            List<Message> messages = buildContext(databaseMemory);

            String answer = model.chat(messages);
            shorMemory.add(Message.assistant(answer));

            saveFile();

            return answer;
        }
    }

    public static void main(String[] args) {
        OpenAiChatModel model = Models.openAiOrNull();

        Impl agent = new Impl(model);

        agent.rememberInDatabase("name", "小傅哥");
        agent.rememberInDatabase("coffee", "冰拿铁");
        agent.rememberInDatabase("project", "ToyAgent");

        String[][] script = {{"我叫小傅哥，记住我的名字", "第一轮：名字写入数据库记忆"}, {"我最近在做 ToyAgent ", "第二轮：项目事实进入短期记忆"}, {"我想优化上下文压缩", "第三轮：触发滑动窗口压缩"}, {"新会话测试：我平时喝什么咖啡", "第四轮：短期记忆已重置，仍查询长期记忆"}, {"那我叫什么名字，在做什么项目？", "第五轮：一次回答引入结构记忆"},};

        for (int i = 0; i < script.length; i++) {
            if (i == 3) {
                agent.reset();
                System.out.println("\n[操作] 模拟用户重新打开一个会话（reset 短期记忆）");
            }

            String[] step = script[i];
            System.out.println("\n[输入] " + step[0]);
            System.out.println("[输出] " + agent.chat(step[0]));
            System.out.println("[说明] " + step[1]);
        }
    }

}