package com.example.orchestrator.agents;

public record AgentResult(String stage, String output, boolean passed, boolean securityChecksPassed) {
}
