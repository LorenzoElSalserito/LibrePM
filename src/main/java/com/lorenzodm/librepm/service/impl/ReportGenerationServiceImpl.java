package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.reference.ReferenceNumberListener;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.service.PdfFonts;
import com.lorenzodm.librepm.service.ReportGenerationService;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportGenerationServiceImpl implements ReportGenerationService {

    private final ProjectRepository projectRepo;
    private final TaskRepository taskRepo;
    private final DeliverableRepository deliverableRepo;
    private final RiskRegisterEntryRepository riskRepo;
    private final ProjectCharterRepository charterRepo;
    private final PhaseRepository phaseRepo;

    public ReportGenerationServiceImpl(ProjectRepository projectRepo,
                                       TaskRepository taskRepo,
                                       DeliverableRepository deliverableRepo,
                                       RiskRegisterEntryRepository riskRepo,
                                       ProjectCharterRepository charterRepo,
                                       PhaseRepository phaseRepo) {
        this.projectRepo = projectRepo;
        this.taskRepo = taskRepo;
        this.deliverableRepo = deliverableRepo;
        this.riskRepo = riskRepo;
        this.charterRepo = charterRepo;
        this.phaseRepo = phaseRepo;
    }

    @Override
    public byte[] generateReport(String projectId, ReportType type) {
        Project project = projectRepo.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + projectId));

        String html = switch (type) {
            case EXECUTIVE_SUMMARY -> buildExecutiveSummaryHtml(project, projectId);
            case CHARTER -> buildCharterHtml(project, projectId);
            case DELIVERABLE_STATUS -> buildDeliverableStatusHtml(project, projectId);
            case RISK_MATRIX -> buildRiskMatrixHtml(project, projectId);
        };

        return renderPdf(html);
    }

    private byte[] renderPdf(String html) {
        try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            PdfFonts.register(builder);
            builder.withHtmlContent(html, null);
            builder.toStream(os);
            builder.run();
            return os.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF: " + e.getMessage(), e);
        }
    }

    private String buildExecutiveSummaryHtml(Project project, String projectId) {
        List<Task> tasks = taskRepo.findByProjectId(projectId);
        long totalTasks = tasks.size();
        long completedTasks = tasks.stream().filter(t -> t.getStatus() != null && "Done".equalsIgnoreCase(t.getStatus().getName())).count();
        double pct = totalTasks > 0 ? (completedTasks * 100.0 / totalTasks) : 0;

        List<Deliverable> deliverables = deliverableRepo.findByProjectId(projectId);
        List<RiskRegisterEntry> risks = riskRepo.findByProjectId(projectId);

        return wrapHtml(project, "Executive Summary — " + esc(project.getName()),
            "<h1>" + esc(project.getName()) + "</h1>" +
            "<p><strong>Date:</strong> " + LocalDate.now() + "</p>" +
            "<h2>Task Progress</h2>" +
            "<p>Total: " + totalTasks + " | Completed: " + completedTasks + " (" + String.format("%.1f", pct) + "%)</p>" +
            "<h2>Deliverables</h2>" +
            "<p>Total: " + deliverables.size() + "</p>" +
            "<h2>Risks</h2>" +
            "<p>Total: " + risks.size() + "</p>"
        );
    }

    private String buildCharterHtml(Project project, String projectId) {
        var charter = charterRepo.findByProjectId(projectId).orElse(null);
        StringBuilder sb = new StringBuilder();
        sb.append("<h1>Project Charter — ").append(esc(project.getName())).append("</h1>");
        if (charter != null) {
            if (charter.getObjectives() != null) sb.append("<h2>Objectives</h2><p>").append(esc(charter.getObjectives())).append("</p>");
            if (charter.getProblemStatement() != null) sb.append("<h2>Problem Statement</h2><p>").append(esc(charter.getProblemStatement())).append("</p>");
            if (charter.getBusinessCase() != null) sb.append("<h2>Business Case</h2><p>").append(esc(charter.getBusinessCase())).append("</p>");
            if (charter.getSponsor() != null) sb.append("<h2>Sponsor</h2><p>").append(esc(charter.getSponsor())).append("</p>");
            if (charter.getProjectManager() != null) sb.append("<h2>Project Manager</h2><p>").append(esc(charter.getProjectManager())).append("</p>");
        } else {
            sb.append("<p><em>No charter defined.</em></p>");
        }
        return wrapHtml(project, "Charter — " + esc(project.getName()), sb.toString());
    }

    private String buildDeliverableStatusHtml(Project project, String projectId) {
        List<Deliverable> deliverables = deliverableRepo.findByProjectId(projectId);
        StringBuilder sb = new StringBuilder();
        sb.append("<h1>Deliverable Status — ").append(esc(project.getName())).append("</h1>");
        sb.append("<table><thead><tr><th>Name</th><th>Risk Status</th></tr></thead><tbody>");
        for (Deliverable d : deliverables) {
            sb.append("<tr><td>").append(esc(d.getName())).append("</td><td>")
              .append(d.getRiskStatus() != null ? d.getRiskStatus().name() : "-").append("</td></tr>");
        }
        sb.append("</tbody></table>");
        return wrapHtml(project, "Deliverables — " + esc(project.getName()), sb.toString());
    }

    private String buildRiskMatrixHtml(Project project, String projectId) {
        List<RiskRegisterEntry> risks = riskRepo.findByProjectId(projectId);
        StringBuilder sb = new StringBuilder();
        sb.append("<h1>Risk Matrix — ").append(esc(project.getName())).append("</h1>");
        sb.append("<table><thead><tr><th>Description</th><th>Impact</th><th>Probability</th><th>Mitigation</th></tr></thead><tbody>");
        for (RiskRegisterEntry r : risks) {
            sb.append("<tr>")
              .append("<td>").append(esc(r.getDescription())).append("</td>")
              .append("<td>").append(r.getImpact() != null ? r.getImpact().name() : "-").append("</td>")
              .append("<td>").append(r.getProbability() != null ? r.getProbability().name() : "-").append("</td>")
              .append("<td>").append(r.getMitigationStrategy() != null ? esc(r.getMitigationStrategy()) : "-").append("</td>")
              .append("</tr>");
        }
        sb.append("</tbody></table>");
        return wrapHtml(project, "Risk Matrix — " + esc(project.getName()), sb.toString());
    }

    /**
     * Every report opens like the project's dossier: the register code, so a printed page can be traced back to its
     * file, and the band of phases in order with their state written out (not shown by colour alone).
     */
    private String wrapHtml(Project project, String title, String body) {
        String code = ReferenceNumberListener.projectCode(project.getReferenceYear(), project.getReferenceNumber());
        String register = (code == null ? "" : "<p class=\"register\">" + esc(code) + "</p>") + phaseBand(project);
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8"/>
                <title>%s</title>
                <style>
                    body { font-family: %s; margin: 40px; font-size: 12px; color: #333; }
                    h1 { color: #1a5276; border-bottom: 2px solid #1a5276; padding-bottom: 8px; }
                    h2 { color: #2e86c1; margin-top: 24px; }
                    table { width: 100%%; border-collapse: collapse; margin-top: 12px; }
                    th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }
                    th { background-color: #f2f2f2; font-weight: bold; }
                    tr:nth-child(even) { background-color: #fafafa; }
                    p { line-height: 1.6; }
                    .register { margin: 0 0 4px; font-size: 10px; font-weight: bold; color: #3f5165; }
                    table.phases { margin: 0 0 16px; }
                    table.phases td { border: 0; border-top: 3px solid #3f5165; background: #f5f7fa; font-size: 10px; vertical-align: top; }
                    table.phases td.current { border-top-color: #134f86; font-weight: bold; }
                </style>
            </head>
            <body>%s%s</body>
            </html>
            """.formatted(title, PdfFonts.FAMILY, register, body);
    }

    private String phaseBand(Project project) {
        List<Phase> phases = phaseRepo.findByProjectIdOrderBySortOrderAsc(project.getId());
        if (phases.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("<table class=\"phases\"><tr>");
        for (int i = 0; i < phases.size(); i++) {
            Phase phase = phases.get(i);
            boolean current = phase.getStatus() == Phase.Status.IN_PROGRESS;
            sb.append(current ? "<td class=\"current\">" : "<td>")
              .append("Phase ").append(i + 1).append("<br/>").append(esc(phase.getName())).append("<br/>")
              .append(switch (phase.getStatus()) {
                  case COMPLETED -> "Completed";
                  case IN_PROGRESS -> "In progress (current)";
                  case ON_HOLD -> "On hold";
                  case NOT_STARTED -> "Not started";
              })
              .append("</td>");
        }
        return sb.append("</tr></table>").toString();
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
