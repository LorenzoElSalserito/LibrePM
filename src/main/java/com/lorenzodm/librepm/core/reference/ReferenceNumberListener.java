package com.lorenzodm.librepm.core.reference;

import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.Task;
import jakarta.persistence.PrePersist;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Project register numbers: a project gets LPM-year-number (one sequence per year), a task the next
 * number inside its project. Numbers are assigned once, at creation, and never reused: deleted rows
 * keep theirs. Every way of creating a project or task goes through persist, so every one gets a number.
 * Rows that arrive with a number (an import) keep it.
 */
@Component
public class ReferenceNumberListener {

    /** The row new projects queue on; made by the migration that made the table. */
    static final String PROJECTS_LOCK = "lock:projects";

    private final JdbcTemplate jdbc;

    public ReferenceNumberListener(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PrePersist
    public void assign(Object entity) {
        if (entity instanceof Project project && project.getReferenceNumber() == null) {
            Instant created = project.getCreatedAt() != null ? project.getCreatedAt() : Instant.now();
            int year = created.atZone(ZoneOffset.UTC).getYear();
            project.setReferenceYear(year);
            // New projects of every year queue on one row, made by the migration.
            jdbc.update("UPDATE reference_counters SET last_value = last_value WHERE counter_key = ?", PROJECTS_LOCK);
            project.setReferenceNumber(next("project:" + year,
                    "SELECT COALESCE(MAX(reference_number), 0) FROM projects WHERE reference_year = ?", year));
        } else if (entity instanceof Task task && task.getReferenceNumber() == null
                && task.getProject() != null && task.getProject().getId() != null) {
            String projectId = task.getProject().getId();
            // New tasks of a project queue on the project's row.
            jdbc.update("UPDATE projects SET id = id WHERE id = ?", projectId);
            task.setReferenceNumber(next("task:" + projectId,
                    "SELECT COALESCE(MAX(reference_number), 0) FROM tasks WHERE project_id = ?", projectId));
        }
    }

    /**
     * The next number of a sequence: one more than both the highest number stored and the last one handed out. The
     * caller has locked a row that already exists, so on a shared MariaDB database a concurrent creation of the same
     * sequence waits for this transaction to end. The counter is then updated before it is read: an update reads the
     * latest committed value, where a plain read could still see the snapshot taken before the wait. The stored highest
     * covers rows that arrived with their own number (an import); the counter covers rows of this transaction not yet
     * flushed, and numbers of rows created and deleted since.
     */
    private int next(String key, String sql, Object argument) {
        Integer stored = jdbc.queryForObject(sql, Integer.class, argument);
        int highest = stored == null ? 0 : stored;
        if (raise(key, highest) == 0) {
            jdbc.update("INSERT INTO reference_counters (counter_key, last_value) VALUES (?, ?)", key, highest + 1);
            return highest + 1;
        }
        return jdbc.queryForObject("SELECT last_value FROM reference_counters WHERE counter_key = ?", Integer.class, key);
    }

    private int raise(String key, int highest) {
        return jdbc.update("UPDATE reference_counters SET last_value = CASE WHEN last_value > ? THEN last_value ELSE ? END + 1 "
                + "WHERE counter_key = ?", highest, highest, key);
    }

    /** Register code of a project, for example LPM-2026-014. */
    public static String projectCode(Integer year, Integer number) {
        return year == null || number == null ? null : String.format("LPM-%d-%03d", year, number);
    }

    /** The register code of a task: the code of its project, a slash and the number of the task in the project. */
    public static String taskCode(Project project, Task task) {
        String projectCode = projectCode(project.getReferenceYear(), project.getReferenceNumber());
        return projectCode == null || task.getReferenceNumber() == null ? null : projectCode + "/" + task.getReferenceNumber();
    }
}
