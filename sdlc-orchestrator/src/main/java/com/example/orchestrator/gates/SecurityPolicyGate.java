package com.example.orchestrator.gates;

import com.example.orchestrator.agents.AgentResult;

public class SecurityPolicyGate {
    public boolean evaluate(AgentResult result) {
        return result.securityChecksPassed();
    }
}
