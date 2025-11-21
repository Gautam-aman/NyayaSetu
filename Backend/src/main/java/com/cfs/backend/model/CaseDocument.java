package com.cfs.backend.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class CaseDocument {
    private String case_id;
    private Map<String, Object> metadata;
    private List<Chunk> chunks;
}
