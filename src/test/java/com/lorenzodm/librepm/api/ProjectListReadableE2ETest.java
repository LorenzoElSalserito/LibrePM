package com.lorenzodm.librepm.api;

import com.lorenzodm.librepm.api.dto.request.CreateProjectRequest;
import com.lorenzodm.librepm.api.dto.request.CreateRoleRequest;
import com.lorenzodm.librepm.api.dto.request.CreateUserRequest;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.service.ProjectService;
import com.lorenzodm.librepm.service.RoleService;
import com.lorenzodm.librepm.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The project list tells which projects the person's role lets them open. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProjectListReadableE2ETest {
    @Autowired MockMvc mvc;
    @Autowired UserService users;
    @Autowired ProjectService projects;
    @Autowired RoleService roles;

    private String user(String name) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return users.create(new CreateUserRequest(name + suffix, null, "password-" + suffix, name)).getId();
    }

    private void readable(String userId, boolean expected) throws Exception {
        mvc.perform(get("/api/users/" + userId + "/projects").header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].readable").value(expected));
    }

    @Test
    void aRoleWithoutProjectReadingIsListedAsNotReadable() throws Exception {
        String owner = user("owner");
        String viewer = user("viewer");
        String evidence = user("evidence");
        String project = projects.create(owner, new CreateProjectRequest("Archivio", null, null, null, null, null, null, null, null, null)).getId();
        projects.addMember(owner, project, viewer, ProjectMember.Role.VIEWER);
        projects.addMember(owner, project, evidence, ProjectMember.Role.EDITOR);
        String role = roles.create(owner, new CreateRoleRequest("Evidence " + UUID.randomUUID().toString().substring(0, 6), null)).getId();
        roles.addPermission(owner, role, "EVIDENCE_READ");
        projects.updateMemberRole(owner, project, evidence, "EDITOR", role);

        readable(owner, true);
        readable(viewer, true);
        readable(evidence, false);

        // The pages it does cover open: its own permissions are readable, the other members' are not.
        String members = "/api/users/" + evidence + "/projects/" + project + "/members";
        mvc.perform(get(members + "/permissions/mine").header("X-User-Id", evidence))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value("EVIDENCE_READ"));
        mvc.perform(get(members + "/permissions").header("X-User-Id", evidence)).andExpect(status().isForbidden());
        // Only one's own, whoever the header names.
        mvc.perform(get(members + "/permissions/mine").header("X-User-Id", viewer)).andExpect(status().isForbidden());
        mvc.perform(get(members + "/permissions/mine").header("X-User-Id", user("outsider"))).andExpect(status().isForbidden());
    }
}
