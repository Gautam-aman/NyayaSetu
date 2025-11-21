package com.cfs.backend.service;

import java.util.List;

public interface EmbeddingModel {
    List<Double> embed(String text) throws Exception;
}

