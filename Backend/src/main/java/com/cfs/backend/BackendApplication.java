package com.cfs.backend;

import com.cfs.backend.service.EmbeddingModel;
import com.cfs.backend.service.EmbeddingPipeline;
import com.cfs.backend.service.OpenAIEmbeddingService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

    public static void main(String[] args) throws Exception {

        String apiKey = System.getenv("OPENAI_API_KEY");

        EmbeddingModel model = new OpenAIEmbeddingService(apiKey);
        EmbeddingPipeline pipeline = new EmbeddingPipeline(model);

        System.out.println("Starting embedding pipeline...");
        pipeline.run();
        System.out.println("Completed!");
    }

}
