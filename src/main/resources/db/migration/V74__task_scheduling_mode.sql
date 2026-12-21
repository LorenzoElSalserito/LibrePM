-- Scheduling mode of a task. AUTO: the planning engine moves the task after its predecessors, as every task was
-- moved until now. MANUAL: the dates stay where the person put them. Every existing task keeps AUTO, so its
-- behaviour does not change; no existing row is deleted.
ALTER TABLE tasks ADD COLUMN scheduling_mode TEXT NOT NULL DEFAULT 'AUTO';
