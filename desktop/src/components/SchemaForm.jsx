import { useId } from "react";
import { useTranslation } from "react-i18next";
import { fieldErrorText } from "../utils/form-fields.js";


/**
 * The generated form: one labelled input per descriptor (utils/form-fields.js), with its help and its
 * error tied to it for assistive technology. Values are plain data: text, number, YYYY-MM-DD (YYYY-MM-DDTHH:mm for a date and time), boolean.
 */
export default function SchemaForm({ fields, values, errors = {}, onChange, disabled = false }) {
    const { t } = useTranslation();
    const prefix = useId();

    return fields.map((field) => {
        const id = `${prefix}-${field.name}`;
        const error = fieldErrorText(t, errors[field.name]);
        const described = [field.help && `${id}-help`, error && `${id}-error`].filter(Boolean).join(" ") || undefined;
        const value = values[field.name];
        const common = { id, disabled, "aria-describedby": described, "aria-invalid": error ? true : undefined, required: field.required || undefined };
        const set = (next) => onChange(field.name, next);
        const notes = (
            <>
                {field.help && <div className="form-text" id={`${id}-help`}>{field.help}</div>}
                {error && <div className="invalid-feedback d-block" id={`${id}-error`}>{error}</div>}
            </>
        );

        if (field.component === "Checkbox") {
            return (
                <div className="form-check mb-3" key={field.name}>
                    <input type="checkbox" className="form-check-input" {...common} checked={value === true} onChange={(e) => set(e.target.checked)} />
                    <label className="form-check-label" htmlFor={id}>{field.label}</label>
                    {notes}
                </div>
            );
        }

        const invalid = error ? " is-invalid" : "";
        let input;
        switch (field.component) {
            case "TextArea":
            case "MarkdownEditor":
                input = <textarea className={`form-control${invalid}`} rows={3} maxLength={field.maxLength ?? undefined} {...common}
                    value={value ?? ""} onChange={(e) => set(e.target.value)} />;
                break;
            case "NumberInput":
                input = <input type="number" className={`form-control${invalid}`} inputMode={field.integer ? "numeric" : "decimal"}
                    min={field.min ?? undefined} max={field.max ?? undefined} step={field.integer ? 1 : "any"} {...common}
                    value={value ?? ""} onChange={(e) => set(e.target.value === "" ? null : Number(e.target.value))} />;
                break;
            case "DateInput":
            case "DatePicker":
            case "DateTimePicker":
                input = <input type={field.component === "DateTimePicker" ? "datetime-local" : "date"} className={`form-control${invalid}`} {...common}
                    value={value ?? ""} onChange={(e) => set(e.target.value || null)} />;
                break;
            case "Select":
                input = (
                    <select className={`form-select${invalid}`} {...common} value={value ?? ""} onChange={(e) => set(e.target.value || null)}>
                        <option value="">{t("Not set")}</option>
                        {field.options.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                    </select>
                );
                break;
            default:
                input = <input type="text" className={`form-control${invalid}`} maxLength={field.maxLength ?? undefined} {...common}
                    value={value ?? ""} onChange={(e) => set(e.target.value)} />;
        }
        return (
            <div className="mb-3" key={field.name}>
                <label className="form-label" htmlFor={id}>{field.label}{field.required && <span aria-hidden="true"> *</span>}</label>
                {input}
                {notes}
            </div>
        );
    });
}
