import { useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { newMeetingBody } from "../../utils/meetings.js";
import { labelled } from "../../utils/format.js";

const REPEATS = [["", "Does not repeat"], ["WEEKLY:1", "Every week"], ["WEEKLY:2", "Every two weeks"], ["MONTHLY:1", "Every month"]];

function tomorrow() {
    const day = new Date();
    day.setDate(day.getDate() + 1);
    return `${day.getFullYear()}-${String(day.getMonth() + 1).padStart(2, "0")}-${String(day.getDate()).padStart(2, "0")}`;
}

/** A new meeting, once or repeated every week, two weeks or month until a day or for a number of meetings. */
export default function NewMeeting({ projectId, onCreated, onCancel }) {
    const { t } = useTranslation();
    const [form, setForm] = useState({ title: "", date: tomorrow(), start: "10:00", end: "11:00", location: "", repeat: "", ends: "count", count: "4", until: "" });
    const [saving, setSaving] = useState(false);
    const set = (field) => (event) => setForm({ ...form, [field]: event.target.value });

    const submit = async (event) => {
        event.preventDefault();
        setSaving(true);
        try {
            onCreated(await librepm.meetingCreate(projectId, newMeetingBody(form)));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        } finally {
            setSaving(false);
        }
    };

    return (
        <section className="time-panel" aria-labelledby="new-meeting-title">
            <h2 className="time-panel-title" id="new-meeting-title"><i className="bi bi-calendar-plus" aria-hidden="true"></i>{t("New meeting")}</h2>
            <form className="grant-form" onSubmit={submit}>
                <div className="grant-field-wide">
                    <label className="form-label" htmlFor="new-meeting-name">{t("Title")}</label>
                    <input id="new-meeting-name" className="form-control" value={form.title} onChange={set("title")} required maxLength={255} autoFocus />
                </div>
                <div>
                    <label className="form-label" htmlFor="new-meeting-date">{t("Date")}</label>
                    <input id="new-meeting-date" type="date" className="form-control" value={form.date} onChange={set("date")} required />
                </div>
                <div>
                    <label className="form-label" htmlFor="new-meeting-start">{t("Starts at")}</label>
                    <input id="new-meeting-start" type="time" className="form-control" value={form.start} onChange={set("start")} required />
                </div>
                <div>
                    <label className="form-label" htmlFor="new-meeting-end">{t("Ends at")}</label>
                    <input id="new-meeting-end" type="time" className="form-control" value={form.end} onChange={set("end")} required />
                </div>
                <div className="grant-field-wide">
                    <label className="form-label" htmlFor="new-meeting-place">{t("Place or link")}</label>
                    <input id="new-meeting-place" className="form-control" value={form.location} onChange={set("location")} maxLength={500} />
                </div>
                <div>
                    <label className="form-label" htmlFor="new-meeting-repeat">{t("Repeat")}</label>
                    <select id="new-meeting-repeat" className="form-select" value={form.repeat} onChange={set("repeat")}>
                        {REPEATS.map(([value, label]) => <option key={value} value={value}>{t(label)}</option>)}
                    </select>
                </div>
                {form.repeat && (
                    <fieldset className="mtg-ends">
                        <legend className="form-label">{t("Ends")}</legend>
                        <div className="mtg-ends-row">
                            <input className="form-check-input" type="radio" name="new-meeting-ends" id="new-meeting-ends-count" value="count"
                                checked={form.ends === "count"} onChange={set("ends")} />
                            <label className="form-check-label" htmlFor="new-meeting-ends-count">{t("After")}</label>
                            <input type="number" className="form-control form-control-sm mtg-count" min={2} max={104} value={form.count}
                                onChange={set("count")} disabled={form.ends !== "count"} required={form.ends === "count"} aria-label={t("Number of meetings")} />
                            <span aria-hidden="true">{t("meetings")}</span>
                        </div>
                        <div className="mtg-ends-row">
                            <input className="form-check-input" type="radio" name="new-meeting-ends" id="new-meeting-ends-until" value="until"
                                checked={form.ends === "until"} onChange={set("ends")} />
                            <label className="form-check-label" htmlFor="new-meeting-ends-until">{t("On")}</label>
                            <input type="date" className="form-control form-control-sm mtg-until" value={form.until} min={form.date}
                                onChange={set("until")} disabled={form.ends !== "until"} required={form.ends === "until"} aria-label={t("Last day of the series")} />
                        </div>
                    </fieldset>
                )}
                <div className="grant-field-wide fin-actions">
                    <button type="submit" className="btn btn-primary" disabled={saving || !form.title.trim()}>
                        <i className="bi bi-check-lg me-1" aria-hidden="true"></i>{t("Create meeting")}
                    </button>
                    <button type="button" className="btn btn-outline-secondary" onClick={onCancel}>{t("Cancel")}</button>
                </div>
            </form>
        </section>
    );
}
