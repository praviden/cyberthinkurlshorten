package com.example.orchestrator.telemetry;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

public class JsonlLineageLogger implements AutoCloseable {
    private final BufferedWriter writer;
    private final String scenarioId;

    public JsonlLineageLogger(String scenarioId, Path outputFile) {
        this.scenarioId = scenarioId;
        try {
            Files.createDirectories(outputFile.getParent());
            this.writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not open lineage log: " + outputFile, exception);
        }
    }

    public synchronized void log(String event, String stage, int attempt, String details) {
        String json = "{\"timestamp\":\"" + escape(Instant.now().toString())
                + "\",\"scenarioId\":\"" + escape(scenarioId)
                + "\",\"event\":\"" + escape(event)
                + "\",\"stage\":" + nullableString(stage)
                + ",\"attempt\":" + attempt
                + ",\"details\":\"" + escape(details) + "\"}";
        try {
            writer.write(json);
            writer.newLine();
            writer.flush();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not write lineage event", exception);
        }
    }

    private String nullableString(String value) {
        return value == null ? "null" : "\"" + escape(value) + "\"";
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    @Override
    public void close() {
        try {
            writer.close();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not close lineage log", exception);
        }
    }
}
