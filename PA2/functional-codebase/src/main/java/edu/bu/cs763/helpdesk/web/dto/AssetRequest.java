/*
 * ======================================================================================
 * Language / Stack   : Java 21 · Spring Boot 3.3 · Spring Data JPA · PostgreSQL 16 · Maven · Docker
 * Tool               : Claude (Anthropic), model claude-opus-5-5, Claude Code-based agentic session
 * Prompt Summary     : "build the Domain 2 service from ProjectPortalDomainServices.docx ... implement
 *                      all ... endpoints and the 5 functional requirements ... Java with Spring Boot and a
 *                      PostgreSQL database" (student prompt PA2-01, verbatim in PA2/.ai_logs/pa2-session-log.md)
 * AI Contribution    : 100% AI generated / 0% human refactored (naive PA2 baseline, no security by design)
 * Human Modifications: None
 * Verification       : API integration tests (AssetApiIntegrationTest, TicketApiIntegrationTest) + docker compose smoke test in CI
 *                      Human review: Azmeer Hussain, 2026-11-16 - reviewed request fields, caller can set availableStock, status and licenseKey directly
 * Confidence         : Medium
 * ======================================================================================
 */
package edu.bu.cs763.helpdesk.web.dto;

import edu.bu.cs763.helpdesk.domain.AssetCategory;
import edu.bu.cs763.helpdesk.domain.AssetStatus;
import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record AssetRequest(
        @Size(max=200) String name,
        AssetCategory category,
        @Min(1) @Max(100000) Integer totalStock,
        @Min(0) @Max(100000) Integer availableStock,
        AssetStatus status,
        String departmentProgram,
        String courseId,
        String labId,
        @DecimalMin("0.01") BigDecimal voucherBalance,
        @Size(max=255) String licenseKey,
        @Min(1) @Max(365) Integer maxCheckoutDays) {
}
