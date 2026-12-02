package com.example.orchestrator;

public record Scenario(String id, String description, boolean requiresApproval, boolean brownfield) {
}
