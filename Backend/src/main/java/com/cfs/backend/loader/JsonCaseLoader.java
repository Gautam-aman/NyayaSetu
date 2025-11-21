package com.cfs.backend.loader;

import com.cfs.backend.model.CaseDocument;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;

public class JsonCaseLoader {
    public static CaseDocument load(String path) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(new File(path), CaseDocument.class);
    }
}
