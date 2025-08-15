package com.pasonk.chatkit.ai.agent;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.EdgeAction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;

import java.util.List;

@Slf4j
public class LlmToolDispatcher implements EdgeAction {

    @Override
    public String apply(OverAllState state) throws Exception {
        List<Message> messages = (List)state.value("messages").orElseThrow();
        AssistantMessage message = (AssistantMessage)messages.get(messages.size() - 1);
        log.debug("message.hasToolCalls(): {}", message.hasToolCalls());
        return message.hasToolCalls() ? "continue" : "end";
    }
}
