package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.repository.ProjectRepository;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.*;

/**
 * The notes of a meeting as a PDF: when and where, who came, the agenda with what was noted, decisions and actions.
 * Headings follow the language of the interface; the fonts are embedded ({@link PdfFonts}), so Latin, Greek and
 * Cyrillic text prints. They are project notes, not the minutes of an association's statutory body.
 */
@Service
public class MeetingPdf {

    private static final List<String> KEYS = List.of("title", "project", "when", "where", "status", "participants", "agenda",
            "notes", "decisions", "rationale", "changeRequest", "actions", "assignee", "due", "done", "presenter", "task",
            "PLANNED", "HELD", "CANCELLED", "INVITED", "PRESENT", "ABSENT", "EXCUSED", "general", "min");

    private static final Map<String, List<String>> LABELS = Map.of(
            "en", List.of("Meeting notes", "Project", "When", "Where", "Status", "Participants", "Agenda", "Notes", "Decisions",
                    "Rationale", "Change request", "Actions", "Assignee", "Due", "Done", "Presented by", "Task",
                    "Planned", "Held", "Cancelled", "Invited", "Present", "Absent", "Excused", "General notes", "min"),
            "it", List.of("Appunti della riunione", "Progetto", "Quando", "Dove", "Stato", "Partecipanti", "Agenda", "Note", "Decisioni",
                    "Motivazione", "Richiesta di modifica", "Azioni", "Assegnatario", "Scadenza", "Completata", "Presenta", "Attività",
                    "Pianificata", "Tenuta", "Annullata", "Invitato", "Presente", "Assente", "Giustificato", "Note generali", "min"),
            "de", List.of("Besprechungsnotizen", "Projekt", "Wann", "Wo", "Status", "Teilnehmende", "Agenda", "Notizen", "Entscheidungen",
                    "Begründung", "Änderungsantrag", "Aktionen", "Zuständig", "Fällig", "Erledigt", "Vorgestellt von", "Aufgabe",
                    "Geplant", "Stattgefunden", "Abgesagt", "Eingeladen", "Anwesend", "Abwesend", "Entschuldigt", "Allgemeine Notizen", "Min."),
            "es", List.of("Notas de la reunión", "Proyecto", "Cuándo", "Dónde", "Estado", "Participantes", "Agenda", "Notas", "Decisiones",
                    "Justificación", "Solicitud de cambio", "Acciones", "Responsable", "Vencimiento", "Completada", "Presenta", "Tarea",
                    "Prevista", "Celebrada", "Cancelada", "Invitado", "Presente", "Ausente", "Justificado", "Notas generales", "min"),
            "fr", List.of("Notes de réunion", "Projet", "Quand", "Où", "État", "Participants", "Agenda", "Notes", "Décisions",
                    "Justification", "Demande de modification", "Actions", "Responsable", "Échéance", "Terminée", "Présenté par", "Tâche",
                    "Prévue", "Tenue", "Annulée", "Invité", "Présent", "Absent", "Excusé", "Notes générales", "min"),
            "nl", List.of("Vergadernotities", "Project", "Wanneer", "Waar", "Status", "Deelnemers", "Agendalijst", "Notities", "Besluiten",
                    "Onderbouwing", "Wijzigingsverzoek", "Acties", "Toegewezen aan", "Vervaldatum", "Klaar", "Gepresenteerd door", "Taak",
                    "Gepland", "Gehouden", "Geannuleerd", "Uitgenodigd", "Aanwezig", "Afwezig", "Afgemeld", "Algemene notities", "min"),
            "pl", List.of("Notatki ze spotkania", "Projekt", "Kiedy", "Gdzie", "Status", "Uczestnicy", "Agenda", "Notatki", "Decyzje",
                    "Uzasadnienie", "Wniosek o zmianę", "Działania", "Osoba przypisana", "Termin", "Wykonane", "Prezentuje", "Zadanie",
                    "Planowane", "Odbyte", "Anulowane", "Zaproszony", "Obecny", "Nieobecny", "Usprawiedliwiony", "Notatki ogólne", "min"),
            "pt", List.of("Notas da reunião", "Projeto", "Quando", "Onde", "Estado", "Participantes", "Agenda", "Notas", "Decisões",
                    "Justificação", "Pedido de alteração", "Ações", "Responsável", "Vencimento", "Concluída", "Apresentado por", "Tarefa",
                    "Prevista", "Realizada", "Cancelada", "Convidado", "Presente", "Ausente", "Justificado", "Notas gerais", "min"));

    private final ProjectRepository projects;

    public MeetingPdf(ProjectRepository projects) {
        this.projects = projects;
    }

    /** The PDF of a meeting as {@code MeetingController} describes it; an unknown language prints in English. */
    @SuppressWarnings("unchecked")
    public byte[] render(String projectId, Map<String, Object> meeting, String lang) {
        String language = LABELS.containsKey(lang) ? lang : "en";
        Map<String, String> l = new HashMap<>();
        for (int i = 0; i < KEYS.size(); i++) l.put(KEYS.get(i), LABELS.get(language).get(i));
        Locale locale = Locale.forLanguageTag(language);
        DateTimeFormatter day = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale);
        DateTimeFormatter time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale);
        LocalDateTime start = LocalDateTime.parse((String) meeting.get("startsAt"));
        LocalDateTime end = LocalDateTime.parse((String) meeting.get("endsAt"));
        String project = projects.findById(projectId).map(p -> p.getName()).orElse("");

        StringBuilder h = new StringBuilder();
        h.append("<h1>").append(esc(meeting.get("title"))).append("</h1>");
        h.append("<p class=\"kind\">").append(esc(l.get("title"))).append("</p>");
        h.append("<table class=\"facts\">");
        fact(h, l.get("project"), project);
        String when = day.format(start) + ", " + time.format(start) + " – "
                + (end.toLocalDate().equals(start.toLocalDate()) ? "" : day.format(end) + ", ") + time.format(end);
        fact(h, l.get("when"), when);
        if (meeting.get("location") != null) fact(h, l.get("where"), (String) meeting.get("location"));
        fact(h, l.get("status"), l.getOrDefault((String) meeting.get("status"), (String) meeting.get("status")));
        h.append("</table>");
        if (meeting.get("description") != null) h.append(paragraphs(meeting.get("description")));

        List<Map<String, Object>> people = (List<Map<String, Object>>) meeting.get("participants");
        if (!people.isEmpty()) {
            h.append("<h2>").append(esc(l.get("participants"))).append("</h2><table class=\"list\">");
            for (Map<String, Object> p : people) {
                h.append("<tr><td>").append(esc(p.get("name"))).append("</td><td>")
                        .append(esc(l.getOrDefault((String) p.get("attendance"), (String) p.get("attendance")))).append("</td></tr>");
            }
            h.append("</table>");
        }

        List<Map<String, Object>> sections = (List<Map<String, Object>>) meeting.get("sections");
        if (!sections.isEmpty()) {
            h.append("<h2>").append(esc(l.get("agenda"))).append("</h2>");
            int number = 0;
            for (Map<String, Object> section : sections) {
                h.append("<h3>").append(esc(section.get("title"))).append("</h3>");
                for (Map<String, Object> item : (List<Map<String, Object>>) section.get("items")) {
                    number++;
                    h.append("<div class=\"item\"><p class=\"item-title\">").append(number).append(". ").append(esc(item.get("title")));
                    if (item.get("durationMinutes") != null) h.append(" <span class=\"muted\">(").append(item.get("durationMinutes")).append(' ').append(esc(l.get("min"))).append(")</span>");
                    h.append("</p>");
                    if (item.get("presenter") != null) h.append("<p class=\"muted\">").append(esc(l.get("presenter"))).append(": ").append(esc(item.get("presenter"))).append("</p>");
                    if (item.get("taskTitle") != null) h.append("<p class=\"muted\">").append(esc(l.get("task"))).append(": ").append(esc(item.get("taskTitle"))).append("</p>");
                    if (item.get("notes") != null) h.append(paragraphs(item.get("notes")));
                    if (item.get("minutes") != null) h.append("<div class=\"minutes\">").append(paragraphs(item.get("minutes"))).append("</div>");
                    h.append("</div>");
                }
            }
        }
        if (meeting.get("minutes") != null) {
            h.append("<h2>").append(esc(l.get("general"))).append("</h2>").append(paragraphs(meeting.get("minutes")));
        }

        List<Map<String, Object>> decisions = (List<Map<String, Object>>) meeting.get("decisions");
        if (!decisions.isEmpty()) {
            h.append("<h2>").append(esc(l.get("decisions"))).append("</h2>");
            for (Map<String, Object> d : decisions) {
                h.append("<div class=\"item\"><p class=\"item-title\">").append(esc(d.get("title"))).append("</p>").append(paragraphs(d.get("decision")));
                if (d.get("rationale") != null) h.append("<p class=\"muted\">").append(esc(l.get("rationale"))).append(": ").append(esc(d.get("rationale"))).append("</p>");
                if (d.get("changeRequest") instanceof Map<?, ?> cr) h.append("<p class=\"muted\">").append(esc(l.get("changeRequest"))).append(": ").append(esc(cr.get("title"))).append("</p>");
                h.append("</div>");
            }
        }

        List<Map<String, Object>> actions = (List<Map<String, Object>>) meeting.get("actions");
        if (!actions.isEmpty()) {
            h.append("<h2>").append(esc(l.get("actions"))).append("</h2><table class=\"list\"><tr><th></th><th>")
                    .append(esc(l.get("assignee"))).append("</th><th>").append(esc(l.get("due"))).append("</th></tr>");
            DateTimeFormatter shortDay = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale);
            for (Map<String, Object> a : actions) {
                h.append("<tr><td>").append(esc(a.get("title")));
                if (Boolean.TRUE.equals(a.get("done"))) h.append(" <span class=\"muted\">(").append(esc(l.get("done"))).append(")</span>");
                h.append("</td><td>").append(esc(a.get("assignee"))).append("</td><td>")
                        .append(a.get("deadline") == null ? "" : esc(shortDay.format(LocalDate.parse((String) a.get("deadline"))))).append("</td></tr>");
            }
            h.append("</table>");
        }
        return pdf("<!DOCTYPE html><html lang=\"" + language + "\"><head><meta charset=\"UTF-8\"/><title>" + esc(meeting.get("title"))
                + "</title><style>" + CSS + "</style></head><body>" + h + "</body></html>");
    }

    private static final String CSS = "@page{size:A4;margin:18mm 16mm}body{font-family:" + PdfFonts.FAMILY + ";font-size:10.5pt;color:#1f2937;line-height:1.45}"
            + "h1{font-size:19pt;font-weight:600;margin:0;color:#0f3d63}.kind{margin:2pt 0 10pt;color:#0e7c86;font-weight:600}"
            + "h2{font-size:13pt;font-weight:600;color:#0f3d63;border-bottom:1pt solid #cfd8e3;padding-bottom:2pt;margin:16pt 0 6pt}"
            + "h3{font-size:11pt;font-weight:600;margin:10pt 0 4pt}table{border-collapse:collapse;width:100%}"
            + ".facts td{padding:2pt 8pt 2pt 0;vertical-align:top}.facts td:first-child{color:#4b5563;width:28%}"
            + ".list td,.list th{border-bottom:0.5pt solid #e5e7eb;padding:3pt 6pt 3pt 0;text-align:left;vertical-align:top}"
            + ".list th{font-weight:600;color:#4b5563}.item{margin:0 0 8pt}.item-title{font-weight:600;margin:0}"
            + ".muted{color:#4b5563;margin:1pt 0}.minutes{border:0.75pt solid #b9dfe2;background:#f1f8f9;padding:3pt 6pt;margin:3pt 0}p{margin:2pt 0}";

    private static void fact(StringBuilder h, String label, String value) {
        h.append("<tr><td>").append(esc(label)).append("</td><td>").append(esc(value)).append("</td></tr>");
    }

    private static String paragraphs(Object text) {
        StringBuilder out = new StringBuilder();
        for (String line : String.valueOf(text).split("\\R")) out.append("<p>").append(line.isBlank() ? "&#160;" : esc(line)).append("</p>");
        return out.toString();
    }

    private static String esc(Object value) {
        if (value == null) return "";
        // The renderer reads XML 1.0: control characters (pasted from other programs) would stop the whole document.
        return String.valueOf(value).replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\uFFFE\\uFFFF]", "")
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static byte[] pdf(String html) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            PdfFonts.register(builder);
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("The meeting PDF could not be made", e);
        }
    }
}
