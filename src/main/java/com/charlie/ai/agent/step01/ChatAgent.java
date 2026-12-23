package com.charlie.ai.agent.step01;

import com.charlie.ai.agent.Agent;
import com.charlie.ai.llm.ChatModel;
import com.charlie.ai.llm.Message;
import com.charlie.ai.llm.Models;
import com.charlie.ai.llm.OpenAiChatModel;

import java.util.List;


public interface ChatAgent extends Agent {

    class Impl implements ChatAgent {

        private final ChatModel model;

        public Impl(ChatModel model) {
            this.model = model;
        }

        @Override
        public String name() {
            return "Step01 - 对话智能体（最小 MVP）";
        }

        @Override
        public String chat(String input) {
            return model.chat(List.of(Message.user(input)));
        }
    }

    public static void main(String[] args) {
        OpenAiChatModel openAiChatModel = Models.openAiOrNull();
        System.out.println(new Impl(openAiChatModel).chat("用一句话介绍你自己"));
    }

}