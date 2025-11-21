package com.cfs.backend.Preprocessing;

public class TextCleaner {

    public static String clean(String text) {
        return text
                .replaceAll("\\n{2,}", "\n")
                .replaceAll("\\s{2,}", " ")
                .replaceAll("Page \\d+", "")
                .trim();
    }
}
