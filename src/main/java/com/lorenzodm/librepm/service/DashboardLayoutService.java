package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.DashboardLayout;
import com.lorenzodm.librepm.repository.DashboardLayoutRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The widgets a person keeps on their dashboard, in their order. Only known widgets are kept: the fixed ones and one
 * tile per metric of the registry that is not money (money is never added up across projects and currencies).
 */
@Service
public class DashboardLayoutService {

    /** The widgets that are not a single metric. */
    static final List<String> PANELS = List.of("project_health", "overdue_list", "late_milestones", "budget", "funding",
            "obligations", "approvals", "notes", "focus", "estimates", "effort_variance");
    static final String TILE = "kpi:";
    static final int MAX_WIDGETS = 40;

    private final DashboardLayoutRepository layouts;
    private final Set<String> known;
    private final ObjectMapper json = new ObjectMapper();

    public DashboardLayoutService(DashboardLayoutRepository layouts, MetricRegistry metrics) {
        this.layouts = layouts;
        this.known = Stream.concat(PANELS.stream(), metrics.definitions().stream()
                        .filter(d -> d.unit() != MetricRegistry.Unit.MONEY).map(d -> TILE + d.id()))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** The widgets that may be placed on a dashboard. */
    public Set<String> known() {
        return known;
    }

    /** The person's widgets, or null when they keep the default layout. */
    @Transactional(readOnly = true)
    public List<String> get(String userId) {
        return layouts.findById(userId).map(layout -> read(layout.getWidgets())).orElse(null);
    }

    @Transactional
    public List<String> save(String userId, List<String> widgets) {
        if (widgets == null) throw new BadRequestException("DASHBOARD_LAYOUT_REQUIRED");
        if (widgets.size() > MAX_WIDGETS) throw new BadRequestException("DASHBOARD_LAYOUT_TOO_LARGE");
        Set<String> seen = new HashSet<>();
        for (String widget : widgets) {
            if (widget == null || !known.contains(widget)) throw new BadRequestException("DASHBOARD_WIDGET_UNKNOWN");
            if (!seen.add(widget)) throw new BadRequestException("DASHBOARD_WIDGET_TWICE");
        }
        DashboardLayout layout = layouts.findById(userId).orElseGet(() -> new DashboardLayout(userId));
        try {
            layout.setWidgets(json.writeValueAsString(widgets));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        layouts.save(layout);
        return List.copyOf(widgets);
    }

    /** Back to the default layout. */
    @Transactional
    public void reset(String userId) {
        layouts.deleteById(userId);
    }

    /** A stored layout, without the widgets that no longer exist (a metric removed in a later version). */
    private List<String> read(String stored) {
        try {
            return json.readValue(stored, new TypeReference<List<String>>() {}).stream().filter(known::contains).toList();
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
