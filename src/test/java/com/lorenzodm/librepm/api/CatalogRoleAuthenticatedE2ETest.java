package com.lorenzodm.librepm.api;

import com.lorenzodm.librepm.api.dto.request.CreateProjectRequest;
import com.lorenzodm.librepm.api.dto.request.CreateRoleRequest;
import com.lorenzodm.librepm.api.dto.request.CreateUserRequest;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.security.LibrePMPrincipal;
import com.lorenzodm.librepm.service.ProjectService;
import com.lorenzodm.librepm.service.RoleService;
import com.lorenzodm.librepm.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.util.List;
import java.util.UUID;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** With sign-in on, a catalog role works as the permission report shows it, not only as its project role. */
@SpringBootTest(properties = "librepm.auth.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogRoleAuthenticatedE2ETest {
    @Autowired MockMvc mvc;
    @Autowired UserService users;
    @Autowired ProjectService projects;
    @Autowired RoleService roles;

    private String user(String name) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return users.create(new CreateUserRequest(name + suffix, null, "password-" + suffix, name)).getId();
    }

    private static RequestPostProcessor as(String userId) {
        return authentication(new UsernamePasswordAuthenticationToken(new LibrePMPrincipal(userId), null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    @Test
    void aBudgetRoleWritesBudgetsButNotTasks() throws Exception {
        String owner = user("owner");
        String finance = user("finance");
        String viewer = user("viewer");
        String project = projects.create(owner, new CreateProjectRequest("Bilancio", null, null, null, null, null, null, null, null, null)).getId();
        projects.addMember(owner, project, finance, ProjectMember.Role.EDITOR);
        projects.addMember(owner, project, viewer, ProjectMember.Role.VIEWER);
        // A role like the shipped Finance Manager: budgets, and reading the project, but no PROJECT_WRITE.
        String role = roles.create(owner, new CreateRoleRequest("Budget " + UUID.randomUUID().toString().substring(0, 6), null)).getId();
        for (String permission : List.of("PROJECT_READ", "BUDGET_READ", "BUDGET_WRITE")) roles.addPermission(owner, role, permission);
        projects.updateMemberRole(owner, project, finance, "EDITOR", role);
        String budgets = "/api/projects/" + project + "/finance/budgets";

        mvc.perform(post(budgets).with(as(finance)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Budget\"}")).andExpect(status().isOk());
        mvc.perform(get(budgets).with(as(finance))).andExpect(status().isOk());
        mvc.perform(post(budgets).with(as(viewer)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Budget\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/users/" + finance + "/projects/" + project + "/tasks").with(as(finance)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"No\"}")).andExpect(status().isForbidden());
        // Someone outside the project reads no budget either.
        mvc.perform(get(budgets).with(as(user("outsider")))).andExpect(status().isForbidden());
    }

    @Test
    void aTaskRoleWritesTasksAndNotesWithoutWritingTheProject() throws Exception {
        String owner = user("owner");
        String planner = user("planner");
        String viewer = user("viewer");
        String project = projects.create(owner, new CreateProjectRequest("Piano", null, null, null, null, null, null, null, null, null)).getId();
        projects.addMember(owner, project, planner, ProjectMember.Role.EDITOR);
        projects.addMember(owner, project, viewer, ProjectMember.Role.VIEWER);
        String role = roles.create(owner, new CreateRoleRequest("Tasks " + UUID.randomUUID().toString().substring(0, 6), null)).getId();
        for (String permission : List.of("PROJECT_READ", "TASK_WRITE", "NOTE_WRITE")) roles.addPermission(owner, role, permission);
        projects.updateMemberRole(owner, project, planner, "EDITOR", role);

        mvc.perform(post("/api/users/" + planner + "/projects/" + project + "/tasks").with(as(planner)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Piano\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/users/" + viewer + "/projects/" + project + "/tasks").with(as(viewer)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"No\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/projects/" + project + "/notes").with(as(planner)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Nota\",\"content\":\"Sì\"}")).andExpect(status().isCreated());
        // Project settings and project data such as risks stay with PROJECT_WRITE.
        mvc.perform(post("/api/users/" + planner + "/projects/" + project + "/risks").with(as(planner)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"R\",\"probability\":\"LOW\",\"impact\":\"LOW\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/" + planner + "/projects/" + project)
                .with(as(planner)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Rinominato\"}"))
                .andExpect(status().isForbidden());
    }
}
