package com.pasonk.chatkit.ai.agent;

import com.alibaba.cloud.ai.graph.GraphRepresentation;
import com.alibaba.cloud.ai.graph.KeyStrategy;
import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.AsyncEdgeAction;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.alibaba.cloud.ai.graph.node.LlmNode;
import com.alibaba.cloud.ai.graph.node.ToolNode;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;
import com.pasonk.chatkit.service.OaTools;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.alibaba.cloud.ai.graph.action.AsyncNodeAction.node_async;

@Configuration
@Slf4j
public class OaAssistantGraph {

    //大模型客户端,这里使用DeepSeek
    @Qualifier("deepSeekChatClient")
    @Resource
    private ChatClient chatClient;

    //向量存储
    @Resource
    private VectorStore vectorStore;

    private static String SYS_PROMPT = """
            You are an assistant of a company's OA system, and your task is to help users query the administrative and personnel information within the company.
            You need to use tools to query relevant information from the database and knowledge base based on the user's questions and return it to the user.
            It is not allowed to forge the relevant regulations of the company at will to avoid misleading users out of thin air.
            You need to answer the users' questions and ensure the accuracy and completeness of the answers.
            You need to pay attention to the users' questions and avoid answering questions that they don't care about.
    """;

    @Bean
    public StateGraph oaGraph(ToolCallbackResolver toolCallbackResolver) throws GraphStateException {

        //定义大模型聊天过程中的上下文字段key
        KeyStrategyFactory keyStrategyFactory = () -> {
            HashMap<String, KeyStrategy> keyStrategyHashMap = new HashMap<>();
            // 用户输入
            keyStrategyHashMap.put("user_input", new ReplaceStrategy());
            // 会话id
            keyStrategyHashMap.put("thread_id", new ReplaceStrategy());
            // 聊天记录
            keyStrategyHashMap.put("messages", new AppendStrategy());

            return keyStrategyHashMap;
        };

        // 工具列表
        ToolCallback[] oaTools = ToolCallbacks.from(new OaTools());

        // 大模型调用节点
        LlmNode llmNode = LlmNode.builder()
                .chatClient(chatClient)
                .systemPromptTemplate(SYS_PROMPT)
//                .userPromptTemplateKey("http_response")
                .messagesKey("user_input")
                .stream(true)
                .toolCallbacks(Arrays.asList(oaTools))
                .advisors(List.of(
                        // 大模型日志advisor
                        new SimpleLoggerAdvisor(),
                        // 向量数据库问答advisor
                        new QuestionAnswerAdvisor(vectorStore)))
                .build();


        // 工具调用节点
        ToolNode toolNode = ToolNode.builder()
//                .llmResponseKey("llm_response")
//                .outputKey("tool_result")
                .toolCallbackResolver(toolCallbackResolver)
//                .toolNames(List.of("sendEmail", "updateCRM"))
                .toolCallbacks(Arrays.asList(oaTools))
                .build();

        // 状态图
        StateGraph stateGraph = new StateGraph(keyStrategyFactory)
                .addNode("invokeLLM", node_async(llmNode))
                .addEdge(StateGraph.START, "invokeLLM")
                // 添加工具调用路由，有工具调用后会进行大模型节点总结输出，否则结束
                .addConditionalEdges("invokeLLM", AsyncEdgeAction.edge_async((new LlmToolDispatcher())),
                        Map.of("continue", "invokeLLM", "end", StateGraph.END))
                ;

        // 添加 PlantUML 打印
        GraphRepresentation representation = stateGraph.getGraph(GraphRepresentation.Type.PLANTUML,
                "OA flow");
        log.info("\n=== OA UML Flow ===");
        log.info(representation.content());
        log.info("==================================\n");

        return stateGraph;

    }
}
