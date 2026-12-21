package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.CodeRepository;
import com.lorenzodm.librepm.repository.CodeLinkRepository;
import com.lorenzodm.librepm.repository.CodeRepositoryRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.security.AuthProperties;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** On a shared server a GitLab repository may point only at gitlab.com and the instances its operator allows. */
class CodeRepositoryGitlabHostsTest {

    private static CodeRepositoryService service(boolean shared) {
        CodeRepositoryRepository repositories = mock(CodeRepositoryRepository.class);
        when(repositories.save(any(CodeRepository.class))).thenAnswer(call -> call.getArgument(0));
        AuthProperties auth = new AuthProperties();
        auth.setEnabled(shared);
        return new CodeRepositoryService(repositories, mock(CodeLinkRepository.class), mock(TaskRepository.class),
                mock(GitReader.class), mock(CodeProviderClient.class), mock(SecretStore.class), mock(TaskActivityService.class),
                mock(NotificationService.class), mock(PermissionChecker.class), auth, mock(PlatformTransactionManager.class),
                "", " git.example.org , Code.Internal.Lan ");
    }

    private static Map<String, Object> gitlab(String baseUrl) {
        return Map.of("kind", "GITLAB", "remotePath", "team/sito", "baseUrl", baseUrl);
    }

    @Test
    void aSharedServerCallsOnlyGitlabComAndTheListedInstances() {
        CodeRepositoryService service = service(true);
        for (String allowed : new String[]{"https://gitlab.com", "https://git.example.org/", "https://CODE.internal.lan"}) {
            assertEquals(allowed.replaceAll("/+$", ""), service.create("p1", gitlab(allowed)).get("baseUrl"), allowed);
        }
        for (String refused : new String[]{"https://127.0.0.1", "https://10.0.0.5:8443", "https://169.254.169.254", "https://git.example.org.evil.test"}) {
            BadRequestException error = assertThrows(BadRequestException.class, () -> service.create("p1", gitlab(refused)), refused);
            assertEquals("CODE_HOST_NOT_ALLOWED", error.getMessage());
        }
        // A workspace import skips such a repository instead of failing.
        assertNull(service.restore("p1", gitlab("https://10.0.0.5")));
    }

    @Test
    void theDesktopAppCallsTheInstanceItIsGiven() {
        assertEquals("https://192.168.1.20", service(false).create("p1", gitlab("https://192.168.1.20")).get("baseUrl"));
    }
}
