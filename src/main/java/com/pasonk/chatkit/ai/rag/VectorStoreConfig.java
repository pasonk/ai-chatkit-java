package com.pasonk.chatkit.ai.rag;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
@Slf4j
public class VectorStoreConfig {


    @Bean
    CommandLineRunner ingestTermOfServiceToVectorStore(
            VectorStore vectorStore,
            @Value("classpath:handbook.txt") Resource handbookDocs
    ) {

        return args -> {
            // Ingest the document into the vector store
            /*
             * 1、文档读取TextReader 读取 resources/handbook.txt 文件内容
             * 2、TokenTextSplitter 按token长度切分文本（避免大文本超出模型限制）
             * 3、向量化存储 通过 VectorStore.write() 将文本向量存入内存（后续可用于RAG检索）
             */

            log.info("Ingesting handbook.txt into vector store...");
            vectorStore.write(new TokenTextSplitter().transform(new TextReader(handbookDocs).read()));


            log.info("Done.");
            // 相似性搜索检测
            vectorStore.similaritySearch("工作时间").forEach(doc -> {
                log.info("Similar Document: {}", doc.getText());
            });
        };
    }

    /**
     * 创建向量存储
     *  EmbeddingModel（自动注入，Alibaba的嵌入模型）
     * @param embeddingModel
     * @return
     */
    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {

        return SimpleVectorStore.builder(embeddingModel).build();
    }


    // 嵌入模型，这里使用本地自带的ollama部署的bge-m3模型
    // 如果没有显性定义，会自动使用Alibaba的嵌入模型
    @Bean
    public EmbeddingModel embeddingModel() {
        OllamaApi ollamaApi = new OllamaApi.Builder().build();
        return OllamaEmbeddingModel.builder()
                .ollamaApi(ollamaApi)
                .defaultOptions(OllamaOptions.builder().model("bge-m3").build())
                .build();
    }
}
