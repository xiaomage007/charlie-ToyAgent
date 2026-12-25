package com.charlie.ai.agent.step06;

import com.charlie.ai.agent.Agent;
import com.charlie.ai.llm.ChatModel;


public interface RouterAgent extends Agent {

    class Impl implements RouterAgent {

        private final ChatModel model;

        private static final String ROUTER_PROMPT = """
                你是意图识别路由器，分析用户输入，只输出JSON:
                {"intent":"weather|math|chat","reason":"一句话理由"}
                - weather:查询天气
                - math:四则运算
                - chat:聊天
                """;

        public Impl(ChatModel model) {
            this.model = model;
        }

        @Override
        public String name() {
            return "Step06 - 意图识别";
        }

        @Override
        public String chat(String input) {
            return "";
        }
    }

}