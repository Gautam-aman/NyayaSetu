package com.cfs.backend.Preprocessing;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.*;

import static com.cfs.backend.Preprocessing.MetadataBuilder.BuildMetaData;

public class PreprocessPipeline {

    public static void main(String[] args) throws Exception {

        List<Map<String, String>> rows = CsvLoader.loadCsv("src/main/resources/raw-data/The_Indian_Supreme_Court_Judgement_Sentence_wise_Translations_en_ta.csv");
        ObjectMapper mapper = new ObjectMapper();

        for (Map<String, String> row : rows) {

            String caseId = row.getOrDefault("case_id", UUID.randomUUID().toString());
            String text = row.getOrDefault("text", row.getOrDefault("judgement_text", ""));


            String cleaned = TextCleaner.clean(text);

            Map<String, Object> metadata = BuildMetaData(row);

            List<String> chunks = Chunker.chunk(cleaned, 350);
            List<Map<String, Object>> chunkList = new ArrayList<>();
            int i = 1;

            for (String c : chunks) {
                Map<String, Object> ch = new HashMap<>();
                ch.put("chunk_id", caseId + "_" + i);
                ch.put("text", c);
                chunkList.add(ch);
                i++;
            }

            Map<String, Object> finalJson = new HashMap<>();
            finalJson.put("case_id", caseId);
            finalJson.put("metadata", metadata);
            finalJson.put("chunks", chunkList);

            mapper.writeValue(new File("data-final/" + caseId + ".json"), finalJson);
        }
    }
}

