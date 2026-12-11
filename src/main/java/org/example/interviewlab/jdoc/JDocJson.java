package org.example.interviewlab.jdoc;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import org.example.interviewlab.jdoc.model.Document;

import java.io.IOException;

/** Shared Jackson configuration for the JDoc format. */
public final class JDocJson {

    private JDocJson() {
    }

    public static ObjectMapper mapper() {
        return new ObjectMapper()
                .registerModule(new ParameterNamesModule())
                .registerModule(new JavaTimeModule())
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public static Document read(String json) throws IOException {
        return mapper().readValue(json, Document.class);
    }

    public static String write(Document document) throws IOException {
        return mapper().writeValueAsString(document);
    }
}
