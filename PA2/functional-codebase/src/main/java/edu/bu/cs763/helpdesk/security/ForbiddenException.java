/*
 * ==============================================================================
 * Tool: GitHub Copilot CLI / Auto
 * Prompt Summary: Stable authorization exception.
 * AI Contribution: 100% AI / 0% human
 * Human Modifications: None
 * Verification: 403 integration tests
 * Confidence: High
 * ==============================================================================
 */
package edu.bu.cs763.helpdesk.security;

public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
