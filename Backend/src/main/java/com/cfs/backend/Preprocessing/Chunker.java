package com.cfs.backend.Preprocessing;

import java.util.ArrayList;
import java.util.List;

public class Chunker {

    public static List<String> chunk(String text, int size) {
        String[] words = text.split("\\s+");
        List<String> chunks = new ArrayList<>();

        StringBuilder sb = new StringBuilder();
        int count = 0;

        for (String w : words) {
            sb.append(w).append(" ");
            count++;

            if (count >= size) {
                chunks.add(sb.toString().trim());
                sb.setLength(0);
                count = 0;
            }
        }

        if (!sb.isEmpty())
            chunks.add(sb.toString().trim());

        return chunks;
    }
}

