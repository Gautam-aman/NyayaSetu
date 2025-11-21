package com.cfs.backend.Preprocessing;

import java.util.HashMap;
import java.util.Map;

public class MetadataBuilder {
    public static Map<String, Object> BuildMetaData(Map<String, String> row) {
        Map<String, Object> meta = new HashMap<>();
        meta.put("case_id", row.getOrDefault("case_id", ""));
        meta.put("title", row.getOrDefault("title", ""));
        meta.put("date", row.getOrDefault("date", ""));
        meta.put("court", row.getOrDefault("court", ""));
        return meta;
    }
}
