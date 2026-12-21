package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.WorkflowTransition;
import com.lorenzodm.librepm.service.WorkflowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Status changes allowed per task type. Like the statuses themselves ({@code /api/task-statuses}), they belong to
 * the workspace, not to a project.
 */
@RestController
@RequestMapping("/api/workflow/transitions")
public class WorkflowController {

    private final WorkflowService workflow;

    public WorkflowController(WorkflowService workflow) {
        this.workflow = workflow;
    }

    public record TransitionView(String taskType, String fromStatusId, String toStatusId) {
        static TransitionView of(WorkflowTransition t) {
            return new TransitionView(t.getTaskType().name(), t.getFromStatusId(), t.getToStatusId());
        }
    }

    @GetMapping
    public List<TransitionView> list() {
        return workflow.list().stream().map(TransitionView::of).toList();
    }

    @PutMapping("/{taskType}")
    public List<TransitionView> replace(@PathVariable String taskType, @RequestBody List<WorkflowService.Transition> transitions) {
        return workflow.replace(taskType, transitions).stream().map(TransitionView::of).toList();
    }
}
