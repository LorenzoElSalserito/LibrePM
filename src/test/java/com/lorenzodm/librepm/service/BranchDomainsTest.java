package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.Task;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The normal form of proposed values: what a branch stores is what the merge compares, field by field. */
class BranchDomainsTest {

    private final ObjectMapper json = new ObjectMapper();
    private final BranchDomains domains = new BranchDomains(null, null, null, json);

    @Test
    void valuesComeInOneNormalFormWhateverTheirSpelling() throws Exception {
        assertEquals(json.readTree("{\"plannedFinish\":\"2027-03-12T17:00\",\"deadline\":\"2027-03-15\",\"estimatedEffort\":1200}"),
                domains.values(BranchDomains.TASK, "{\"plannedFinish\":\"2027-03-12T17:00:00\",\"deadline\":\"2027-03-15\",\"estimatedEffort\":1200}"));
        assertEquals(1500.0, domains.values(BranchDomains.BUDGET_LINE, "{\"plannedAmount\":1500.004}").get("plannedAmount").doubleValue());
        assertTrue(domains.values(BranchDomains.TASK, "{\"deadline\":null}").get("deadline").isNull());
    }

    @Test
    void anythingOutsideTheDomainOrOutOfRangeIsRefused() {
        for (String bad : List.of("{}", "[]", "{\"priority\":\"HIGH\"}", "{\"title\":\"\"}", "{\"estimatedEffort\":1.5}",
                "{\"estimatedEffort\":-1}", "{\"plannedStart\":\"soon\"}", "{\"deadline\":\"1800-01-01\"}", "{\"title\":\"a\",\"title\":\"b\"}",
                "{\"title\":\"a\"} {}")) {
            assertThrows(BadRequestException.class, () -> domains.values(BranchDomains.TASK, bad), bad);
        }
        for (String bad : List.of("{\"plannedAmount\":-1}", "{\"plannedAmount\":\"10\"}", "{\"plannedAmount\":1e13}", "{\"name\":\"x\"}")) {
            assertThrows(BadRequestException.class, () -> domains.values(BranchDomains.BUDGET_LINE, bad), bad);
        }
    }

    @Test
    void aStoredVersionKeepsOnlyTheFieldsABranchCanPropose() {
        var known = domains.known(BranchDomains.TASK, "{\"title\":\"Kick-off\",\"status\":\"DONE\",\"colour\":1}");
        assertEquals(List.of("title"), List.copyOf(BranchDomains.names(known)));
        assertThrows(BadRequestException.class, () -> domains.known(BranchDomains.TASK, "not json"));
    }

    @Test
    void applyingWritesTheFieldsAndRefusesAFinishBeforeTheStart() {
        Task task = new Task();
        task.setTitle("Survey");
        task.setPlannedStart(LocalDateTime.of(2027, 5, 10, 9, 0));
        domains.apply(task, domains.values(BranchDomains.TASK,
                "{\"plannedFinish\":\"2027-05-12T17:00\",\"deadline\":\"2027-05-20\",\"estimatedEffort\":90,\"description\":null}"));
        assertEquals(LocalDateTime.of(2027, 5, 12, 17, 0), task.getPlannedFinish());
        assertEquals(LocalDate.of(2027, 5, 20), task.getDeadline());
        assertEquals(90, task.getEstimatedEffort());
        assertEquals(domains.values(BranchDomains.TASK, "{\"plannedFinish\":\"2027-05-12T17:00:00\",\"estimatedEffort\":90}"),
                domains.current(task, domains.values(BranchDomains.TASK, "{\"plannedFinish\":null,\"estimatedEffort\":null}")));
        assertThrows(BadRequestException.class, () -> domains.apply(task,
                domains.values(BranchDomains.TASK, "{\"plannedFinish\":\"2027-05-01T17:00\"}")));
        assertTrue(BranchDomains.touchesPlan(List.of(domains.values(BranchDomains.TASK, "{\"deadline\":\"2027-05-21\"}"))));
        assertFalse(BranchDomains.touchesPlan(List.of(domains.values(BranchDomains.TASK, "{\"title\":\"Other\"}"))));
    }
}
