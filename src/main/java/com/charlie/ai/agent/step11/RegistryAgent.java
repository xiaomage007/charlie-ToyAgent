package com.charlie.ai.agent.step11;

import com.charlie.ai.agent.Agent;
import com.charlie.ai.llm.ChatModel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public interface RegistryAgent extends Agent {

    class Impl implements RegistryAgent {

        private final ChatModel model;

        private final ToolRegistry registry = new ToolRegistry();

        private final Map<String, Runnable> disposers = new HashMap<>();

        public Impl(ChatModel model) {
            this.model = model;
            registerDefaults();
        }

        private void registerDefaults() {
            disposers.put("get_weather", registry.register(new WeatherTool()));
            disposers.put("calculator", registry.register(new CalculatorTool()));
            disposers.put("get_time", registry.register(new TimeTool()));
        }

        @Override
        public String name() {
            return "";
        }

        @Override
        public String chat(String input) {
            return "";
        }

        /**
         * 天气查询工具：实现协议四件套，即插即用。
         */
        record WeatherTool() implements ToolDefinition {

            private static final Map<String, String> DATA = Map.of(
                    "北京", "晴，26℃", "上海", "多云，28℃",
                    "广州", "雷阵雨，31℃", "深圳", "阵雨，30℃",
                    "杭州", "晴，27℃", "成都", "阴，22℃");

            @Override
            public String name() {
                return "get_weather";
            }

            @Override
            public String description() {
                return "查询指定城市的实时天气";
            }

            @Override
            public Map<String, Object> parameters() {
                return Map.of("city", Map.of("type", "string", "description", "城市名，如：北京"));
            }

            @Override
            public String execute(Map<String, Object> args) throws Exception {
                String city = String.valueOf(args.getOrDefault("city", ""))
                                    .trim();
                return DATA.getOrDefault(city, "未收录城市 " + city + " 的数据");
            }
        }

        /**
         * 四则运算工具。
         */
        record CalculatorTool() implements ToolDefinition {
            @Override
            public String name() {
                return "calculator";
            }

            @Override
            public String description() {
                return "计算四则运算，如 12*8";
            }

            @Override
            public Map<String, Object> parameters() {
                return Map.of("expression", Map.of("type", "string", "description", "四则运算表达式，如 12*8"));
            }

            @Override
            public String execute(Map<String, Object> args) {
                Matcher m = Pattern.compile("\\s*(\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(\\d+(?:\\.\\d+)?)\\s*")
                                   .matcher(String.valueOf(args.getOrDefault("expression", "")));
                if (!m.matches()) return "无法解析表达式";
                double a = Double.parseDouble(m.group(1));
                double b = Double.parseDouble(m.group(3));
                return switch (m.group(2)) {
                    case "+" -> String.valueOf(a + b);
                    case "-" -> String.valueOf(a - b);
                    case "*" -> String.valueOf(a * b);
                    case "/" -> b == 0 ? "除数不能为 0" : String.valueOf(a / b);
                    default -> "不支持的运算符";
                };
            }
        }

        /**
         * 时间工具。
         */
        record TimeTool() implements ToolDefinition {
            @Override
            public String name() {
                return "get_time";
            }

            @Override
            public String description() {
                return "获取当前时间";
            }

            @Override
            public Map<String, Object> parameters() {
                return Map.of();
            }

            @Override
            public String execute(Map<String, Object> args) {
                return LocalDateTime.now()
                                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
        }
    }
}
