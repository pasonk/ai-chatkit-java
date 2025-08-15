package com.pasonk.chatkit;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class AiChatkitJavaApplicationTests {

    @Autowired
    private VectorStore vectorStore;

    @Test
    void contextLoads() {
    }

    @Test
    public void searchVector(){
        List<Document> result = vectorStore.similaritySearch(
                SearchRequest.builder().query("SpringAIAlibaba").topK("SpringAIAlibaba".length()).build());

        result.forEach(System.out::println);
    }

}
