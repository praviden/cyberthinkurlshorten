package com.example.orchestrator.agents;

import com.example.orchestrator.Scenario;

import java.util.Map;

public record AgentContext(Scenario scenario, Map<String, String> artifacts) {
}
