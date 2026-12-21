import { useTranslation } from "react-i18next";

/** Shown to people who can read the project's tasks but not change them. */
export default function ReadOnlyNote() {
    const { t } = useTranslation();
    return (
        <p className="jl-readonly-note" role="note">
            <i className="bi bi-eye" aria-hidden="true"></i> {t("You can see this project's tasks but not change them.")}
        </p>
    );
}
