import React, { useRef, useLayoutEffect } from 'react';
import { ganttMetrics } from "../../utils/density.js";
import Gantt from 'frappe-gantt';
import { useTranslation } from 'react-i18next';
import 'frappe-gantt/dist/frappe-gantt.css';
import './GanttChart.css';
import { localeTag, labelOnly } from "../../utils/format.js";

const escapeHtml = (value) => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));

// Format date input preserving time when available.
// Returns 'YYYY-MM-DD HH:mm' if time info exists, otherwise 'YYYY-MM-DD'.
const formatDateStr = (dateInput) => {
    if (!dateInput) return null;

    // Date object → full datetime
    if (dateInput instanceof Date) {
        if (isNaN(dateInput.getTime())) return null;
        const y = dateInput.getFullYear();
        const m = String(dateInput.getMonth() + 1).padStart(2, '0');
        const d = String(dateInput.getDate()).padStart(2, '0');
        const hh = String(dateInput.getHours()).padStart(2, '0');
        const mm = String(dateInput.getMinutes()).padStart(2, '0');
        return `${y}-${m}-${d} ${hh}:${mm}`;
    }

    if (typeof dateInput === 'string') {
        // Already YYYY-MM-DD HH:mm
        if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}/.test(dateInput)) return dateInput.slice(0, 16);
        // ISO with T separator
        if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/.test(dateInput)) return dateInput.slice(0, 16).replace('T', ' ');
        // Date-only string
        if (/^\d{4}-\d{2}-\d{2}$/.test(dateInput)) return dateInput;
        // Try parsing anything else
        const d = new Date(dateInput);
        if (!isNaN(d.getTime())) return formatDateStr(d);
    }
    return null;
};


/**
 * GanttChart component using frappe-gantt (PRD-10-FR-004).
 *
 * Renders tasks with dependency arrows, critical path highlighting,
 * summary tasks, milestones, WBS codes, and configurable view modes.
 *
 * Layout: renders at its natural SVG height (no inner vertical scroll).
 * Only horizontal scroll is handled here; vertical scroll is delegated
 * to the parent page scroller (.jl-page).
 */
const SVG_NS = 'http://www.w3.org/2000/svg';
const DAY_MS = 86400000;
const isoDate = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
const dayNumber = (date) => Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / DAY_MS;

function svgElement(name, attributes, parent) {
    const element = document.createElementNS(SVG_NS, name);
    Object.entries(attributes).forEach(([key, value]) => element.setAttribute(key, String(value)));
    parent.appendChild(element);
    return element;
}

/** Shades the days off of the working calendar across the rows (Day and Week views, where a day has a width). */
function drawNonWorkingDays(gantt, days) {
    const { header_height, padding, bar_height, step, column_width } = gantt.options;
    const group = svgElement('g', { class: 'non-working-days', 'aria-hidden': 'true' }, gantt.layers.grid);
    const width = (24 / step) * column_width;
    const height = gantt.tasks.length * (bar_height + padding);
    const first = dayNumber(gantt.gantt_start);
    days.forEach((day) => {
        const [y, m, d] = day.split('-').map(Number);
        const x = (dayNumber(new Date(y, m - 1, d)) - first) * width;
        svgElement('rect', { class: 'non-working-day', 'data-date': day, x, y: header_height + padding / 2, width, height }, group);
    });
}

/** A thin bar under each task with the dates of the chosen baseline. */
function drawBaseline(gantt, baseline) {
    const { step, column_width, padding } = gantt.options;
    const group = document.createElementNS(SVG_NS, 'g');
    group.setAttribute('class', 'baseline-bars');
    gantt.layers.bar.insertBefore(group, gantt.layers.bar.firstChild);
    const hours = (date) => (date - gantt.gantt_start) / 3600000;
    gantt.tasks.forEach((task) => {
        const planned = baseline.get(task.id);
        const bar = gantt.get_bar(task.id);
        if (!planned?.start || !planned?.finish || !bar) return;
        const start = new Date(planned.start);
        const finish = new Date(planned.finish);
        const x = (hours(start) / step) * column_width;
        const width = Math.max(2, ((hours(finish) - hours(start)) / step) * column_width);
        const height = Math.max(2, Math.min(4, padding / 2 - 2));
        svgElement('rect', { class: 'baseline-bar', 'data-id': task.id, x, y: bar.$bar.getY() + bar.$bar.getHeight() + 2, width, height, rx: 1 }, group);
    });
}

/**
 * @param {object} props
 * @param {boolean} [props.editable] bars can be moved and stretched; otherwise they stay still
 * @param {(task: object, start: Date, end: Date) => void} [props.onDatesChange] a bar was moved or stretched
 * @param {(from: string, to: string) => Promise<string[]>} [props.loadNonWorkingDays] days off in a range
 * @param {Map<string, {start: string, finish: string}>} [props.baseline] approved dates by task
 */
export default function GanttChart({ tasks, viewMode = 'Week', onTaskClick, editable = false, onDatesChange, onProgressChange, loadNonWorkingDays, baseline }) {
    const { t, i18n } = useTranslation();
    const ganttRef = useRef(null);
    const containerRef = useRef(null);
    const ganttInstance = useRef(null);
    // Where the timeline was scrolled, so redrawing the same view after a change does not jump back to today.
    const lastView = useRef({ mode: null, left: null });



    // Scroll the container so that "today" is horizontally centered
    const scrollToToday = () => {
        const container = containerRef.current;
        if (!container) return;
        const todayEl = container.querySelector('.today-highlight');
        if (todayEl) {
            const todayX = parseFloat(todayEl.getAttribute('x')) || 0;
            const todayW = parseFloat(todayEl.getAttribute('width')) || 0;
            const center = todayX + todayW / 2;
            const scroller = container.querySelector('.gantt-container') || container;
            scroller.scrollLeft = center - scroller.clientWidth / 2;
        }
    };

    useLayoutEffect(() => {
        if (!ganttRef.current) return;

        if (!tasks || !Array.isArray(tasks) || tasks.length === 0) {
            ganttRef.current.innerHTML = '';
            return;
        }

        const ganttTasks = [];
        const validTasksMap = new Map();

        // 1. Prepare and validate tasks
        tasks.forEach(task => {
            const startStr = formatDateStr(task.plannedStart || task.start);
            const endStr = formatDateStr(task.plannedFinish || task.end);

            if (startStr && endStr) {
                let finalStart = startStr;
                let finalEnd = endStr;
                if (finalEnd < finalStart) finalEnd = finalStart;

                let customClass = '';
                if (task.type === 'MILESTONE') customClass = 'bar-milestone';
                else if (task.type === 'SUMMARY_TASK') customClass = 'bar-summary';
                if (task.isCritical) customClass += ' bar-critical';

                const gTask = {
                    id: String(task.id),
                    name: escapeHtml(task.wbsCode ? `${task.wbsCode} ${task.title}` : task.title),
                    start: finalStart,
                    end: finalEnd,
                    progress: Math.min(Math.max(task.progress || 0, 0), 100),
                    custom_class: customClass.trim(),
                    _originalDependencies: task.dependencies
                };

                ganttTasks.push(gTask);
                validTasksMap.set(String(task.id), task);
            }
        });

        if (ganttTasks.length === 0) {
            ganttRef.current.textContent = t('gantt.noTasks');
            return;
        }

        // 2. Resolve dependencies
        ganttTasks.forEach(gTask => {
            const originalDeps = gTask._originalDependencies;
            let depString = '';
            if (originalDeps && Array.isArray(originalDeps) && originalDeps.length > 0) {
                depString = originalDeps
                    .map(d => String(typeof d === 'object' ? d.predecessorId : d))
                    .filter(predId => validTasksMap.has(predId) && predId !== gTask.id)
                    .join(',');
            }
            gTask.dependencies = depString;
            delete gTask._originalDependencies;
        });

        // Clear previous content
        ganttRef.current.innerHTML = '';

        let frame;
        let dragged = null;
        const host = ganttRef.current;
        // frappe-gantt 0.6.1 cannot turn dragging off: the press is stopped before it reaches the chart when the
        // person cannot change the plan, and on summary bars, whose dates follow their children.
        const onPress = (event) => {
            const bar = event.target.closest?.('.bar-wrapper');
            if (!bar) return;
            if (!editable || bar.classList.contains('bar-summary')) event.stopPropagation();
            else dragged = bar.getAttribute('data-id');
        };
        host.addEventListener('mousedown', onPress, true);
        host.classList.toggle('gantt-readonly', !editable);
        try {
            // 3. Initialize Gantt
            let lang = 'en';
            if (i18n.language) {
                const shortLang = i18n.language.substring(0, 2).toLowerCase();
                if (['es', 'ru', 'pt', 'fr', 'en', 'tr', 'zh', 'de', 'hu'].includes(shortLang)) {
                    lang = shortLang === 'pt' ? 'ptBr' : shortLang;
                }
                if (shortLang === 'it') lang = 'en';
            }

            ganttInstance.current = new Gantt(ganttRef.current, ganttTasks, {
                header_height: 50,
                column_width: viewMode === 'Day' ? 44 : viewMode === 'Month' ? 120 : 36,
                step: 24,
                view_modes: ['Quarter Day', 'Half Day', 'Day', 'Week', 'Month', 'Year'],
                bar_height: ganttMetrics().barHeight,
                bar_corner_radius: 4,
                arrow_curve: 5,
                padding: ganttMetrics().padding,
                view_mode: viewMode,
                date_format: 'YYYY-MM-DD',
                language: lang,
                popup_trigger: 'click',

                custom_popup_html: (task) => {
                   const originalTask = validTasksMap.get(task.id);
                   const statusLabel = originalTask?.statusName || '';
                   const isCritical = originalTask?.isCritical;
                   const typeLabel = originalTask?.type && originalTask.type !== 'TASK' ? t(originalTask.type) : '';

                   const fmtOpts = viewMode === 'Day'
                       ? { dateStyle: 'medium', timeStyle: 'short' }
                       : { dateStyle: 'medium' };
                   const startDate = task._start ? task._start.toLocaleString(localeTag(), fmtOpts) : task.start;
                   const endDate = task._end ? task._end.toLocaleString(localeTag(), fmtOpts) : task.end;
                   const planned = baseline?.get(task.id);
                   let baselineLines = '';
                   if (planned?.start && planned?.finish && originalTask?.plannedFinish) {
                       const approvedStart = new Date(planned.start).toLocaleDateString(localeTag(), { dateStyle: 'medium' });
                       const approvedFinish = new Date(planned.finish).toLocaleDateString(localeTag(), { dateStyle: 'medium' });
                       const slip = dayNumber(new Date(originalTask.plannedFinish)) - dayNumber(new Date(planned.finish));
                       baselineLines = `<div><strong>${escapeHtml(labelOnly(t('Baseline')))}</strong> ${approvedStart} – ${approvedFinish}</div>`
                           + `<div data-testid="gantt-slippage"><strong>${escapeHtml(labelOnly(t('Slippage in days')))}</strong> ${slip > 0 ? `+${slip}` : slip}</div>`;
                   }

                   return `
                     <div class="gantt-popup-wrapper">
                       <div class="popup-header">
                         ${escapeHtml(originalTask?.wbsCode ? `${originalTask.wbsCode} ${originalTask.title}` : originalTask?.title)}
                         ${isCritical ? `<span class="badge bg-danger ms-2" style="font-size: 0.7em;">${escapeHtml(t('Critical path'))}</span>` : ''}
                       </div>
                       <div class="popup-content">
                         ${typeLabel ? `<div><strong>${labelOnly(t('Type'))}</strong> ${escapeHtml(typeLabel)}</div>` : ''}
                         <div><strong>${labelOnly(t('Start'))}</strong> ${startDate}</div>
                         <div><strong>${labelOnly(t('End'))}</strong> ${endDate}</div>
                         <div><strong>${labelOnly(t('Progress'))}</strong>
                           <div class="progress" style="height: 6px; width: 100px; display: inline-block; vertical-align: middle; margin-left: 5px;">
                             <div class="progress-bar" role="progressbar" style="width: ${task.progress}%" aria-valuenow="${task.progress}" aria-valuemin="0" aria-valuemax="100"></div>
                           </div>
                           <span class="ms-1">${task.progress}%</span>
                         </div>
                         ${statusLabel ? `<div><strong>${labelOnly(t('Status'))}</strong> ${escapeHtml(statusLabel)}</div>` : ''}
                         ${baselineLines}
                       </div>
                     </div>
                   `;
                },

                on_click: (task) => {
                    const originalTask = validTasksMap.get(task.id);
                    if (originalTask && onTaskClick) onTaskClick(originalTask);
                },

                // The library also moves the bars that follow the dragged one: only the dragged bar is saved, and the
                // server then places its successors.
                on_date_change: (task, start, end) => {
                    if (task.id === dragged) onDatesChange?.(validTasksMap.get(task.id), start, end);
                },
                on_progress_change: (task, progress) => {
                    if (task.id === dragged) onProgressChange?.(validTasksMap.get(task.id), progress);
                },
            });
            const gantt = ganttInstance.current;

            if (viewMode !== 'Month' && loadNonWorkingDays) {
                loadNonWorkingDays(isoDate(gantt.gantt_start), isoDate(gantt.gantt_end))
                    .then((days) => { if (ganttInstance.current === gantt) drawNonWorkingDays(gantt, days); })
                    .catch(() => {});
            }
            if (baseline?.size) drawBaseline(gantt, baseline);
            // frappe-gantt has no Italian month names: where the chart falls back to another language,
            // its date headings say which one, so screen readers read them right (WCAG 3.1.2).
            const uiLang = (i18n.language || 'en').substring(0, 2).toLowerCase();
            const chartLang = lang === 'ptBr' ? 'pt' : lang;
            if (chartLang !== uiLang) {
                host.querySelectorAll('.upper-text, .lower-text')
                    .forEach((node) => node.setAttribute('lang', chartLang));
            }

            // The library scrolls inside its own container: make it a named region reachable by keyboard.
            const scroller = host.querySelector('.gantt-container');
            if (scroller) {
                scroller.tabIndex = 0;
                scroller.setAttribute('role', 'region');
                scroller.setAttribute('aria-label', t("Gantt Chart"));
            }

            // After render, scroll so today is centered
            const keep = lastView.current.mode === viewMode ? lastView.current.left : null;
            frame = requestAnimationFrame(() => {
                if (keep !== null && scroller) scroller.scrollLeft = keep;
                else scrollToToday();
            });

        } catch (e) {
            console.error("Failed to initialize Gantt chart:", e);
            host.textContent = t('The Gantt chart could not be displayed.');
        }

        return () => {
            const scrolled = host.querySelector('.gantt-container');
            if (scrolled) lastView.current = { mode: viewMode, left: scrolled.scrollLeft };
            cancelAnimationFrame(frame);
            host.removeEventListener('mousedown', onPress, true);
            ganttInstance.current = null;
            host.replaceChildren();
        };
    }, [tasks, viewMode, onTaskClick, editable, onDatesChange, onProgressChange, loadNonWorkingDays, baseline, t, i18n.language]);

    return (
        <div className="gantt-outer" style={{ position: 'relative' }}>
            {/* Floating "Today" button */}
            <button
                onClick={scrollToToday}
                className="btn btn-sm btn-outline-primary shadow-sm"
                title={t('Today')}
                style={{
                    position: 'absolute',
                    top: '0.5rem',
                    right: '0.5rem',
                    zIndex: 5,
                    fontSize: '0.75rem',
                    padding: '0.125rem 0.625rem',
                    opacity: 0.85,
                }}
            >
                <i className="bi bi-calendar-event me-1"></i>{t('Today')}
            </button>
            <div
                ref={containerRef}
                className="gantt-container"
                style={{ overflowX: 'auto' }}
            >
                <div ref={ganttRef} />
            </div>
        </div>
    );
}
