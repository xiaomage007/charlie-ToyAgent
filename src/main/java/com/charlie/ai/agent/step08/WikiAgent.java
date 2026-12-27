package com.charlie.ai.agent.step08;

import com.charlie.ai.agent.Agent;
import com.charlie.ai.llm.ChatModel;

import java.util.Map;

public interface WikiAgent extends Agent {

    class Impl implements WikiAgent {

        private final ChatModel model;

        private static final Map<String, String> BASE_WIKI = Map.of(
                "架构约定", "ToyAgent 是零依赖教学项目；一个接口类就是一个智能体场景（step01~26），全部实现放在 Impl 内部类里，禁止引入第三方依赖；模型层统一走 ChatModel 模型",
                "代码规范", "Java 17 语法；类与核心方法必须有中文 Javadoc 说明教学意图；trace 事件用 type/label/detail 三段式；JSON 一律走自研 Json 工具类。",
                "部署流程", "javac -d target/classes 编译后 java -cp target/classes con.charlie.ai.Application 启动，默认端口 8099，可用环境变量 TOY_AGENT_PORT 覆盖；前端静态资源在 web/ 目录由服务直接托管。",
                "业务规则", "配置只保存在个人浏览器 localStorage 随请求生效，服务端 config.properties 仅作默认兜底；未配置 API Key 时所有场景回落 Mock 演示模型。"
        );

        public Impl(ChatModel model) {
            this.model = model;
        }

        @Override
        public String name() {
            return "Step 08 wiki";
        }

        @Override
        public String chat(String input) {
            return "";
        }
    }
}
