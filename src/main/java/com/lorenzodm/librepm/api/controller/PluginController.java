package com.lorenzodm.librepm.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.InstalledPlugin;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.plugin.PluginManifest;
import com.lorenzodm.librepm.service.plugin.Plugins;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Declarative plugins: Settings › Plugins checks a manifest and shows what it adds before installing it; each
 * project turns the installed plugins on; tasks carry the values of their fields; the plugin's saved lists read the
 * project's tasks.
 */
@RestController
@RequestMapping("/api")
public class PluginController {

    private final Plugins plugins;

    public PluginController(Plugins plugins) {
        this.plugins = plugins;
    }

    @GetMapping("/plugins")
    public List<Map<String, Object>> list() {
        return plugins.list().stream().map(this::view).toList();
    }

    /** {@code {manifest}} with the manifest's text: valid or not, and what it adds and asks. */
    @PostMapping("/plugins/preview")
    public Map<String, Object> preview(@RequestBody Map<String, Object> body) {
        return plugins.preview(manifestText(body));
    }

    /** {@code {manifest, acknowledged}}: installs it, or upgrades an older version of the same plugin. */
    @PostMapping("/plugins")
    public ResponseEntity<Map<String, Object>> install(@CurrentUser String actor, @RequestBody Map<String, Object> body) {
        InstalledPlugin plugin = plugins.install(actor, manifestText(body), Boolean.TRUE.equals(body.get("acknowledged")));
        return ResponseEntity.status(HttpStatus.CREATED).body(view(plugin));
    }

    @DeleteMapping("/plugins/{pluginId}")
    public ResponseEntity<Void> remove(@PathVariable String pluginId) {
        plugins.remove(pluginId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/projects/{projectId}/plugins")
    public Map<String, Object> forProject(@CurrentUser String actor, @PathVariable String projectId) {
        return plugins.forProject(actor, projectId);
    }

    /** {@code {enabled}}; only who manages the project. */
    @PutMapping("/projects/{projectId}/plugins/{pluginId}")
    public Map<String, Object> setEnabled(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pluginId,
                                                @RequestBody Map<String, Object> body) {
        if (!(body.get("enabled") instanceof Boolean enabled)) throw new BadRequestException("enabled is true or false");
        plugins.setEnabled(actor, projectId, pluginId, enabled);
        return plugins.forProject(actor, projectId);
    }

    @GetMapping("/projects/{projectId}/plugins/{pluginId}/views/{viewKey}")
    public Map<String, Object> view(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pluginId,
                                    @PathVariable String viewKey) {
        return plugins.view(actor, projectId, pluginId, viewKey);
    }

    @GetMapping("/projects/{projectId}/tasks/{taskId}/plugin-values")
    public Map<String, Map<String, Object>> values(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String taskId) {
        return plugins.values(actor, projectId, taskId);
    }

    /** {@code {values: {key: value or null}}} for one plugin; answers all the task's plugin values. */
    @PutMapping("/projects/{projectId}/tasks/{taskId}/plugin-values/{pluginId}")
    public Map<String, Map<String, Object>> setValues(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String taskId,
                                                      @PathVariable String pluginId, @RequestBody JsonNode body) {
        JsonNode values = body == null ? null : body.get("values");
        if (values == null || !values.isObject()) throw new BadRequestException("values is an object of field keys");
        Map<String, JsonNode> changes = new LinkedHashMap<>();
        values.properties().forEach(entry -> changes.put(entry.getKey(), entry.getValue()));
        return plugins.setValues(actor, projectId, taskId, pluginId, changes);
    }

    private Map<String, Object> view(InstalledPlugin plugin) {
        PluginManifest manifest = plugins.manifest(plugin);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("plugin", manifest);
        out.put("installedAt", plugin.getInstalledAt());
        out.put("updatedAt", plugin.getUpdatedAt());
        out.put("installedByName", plugins.installedByName(plugin));
        out.put("usage", plugins.usage(plugin.getId()));
        return out;
    }

    private static String manifestText(Map<String, Object> body) {
        if (!(body.get("manifest") instanceof String text)) throw new BadRequestException("manifest is the text of the manifest");
        return text;
    }
}
