import { useTranslation } from "react-i18next";

/** Shown to people who can read something of the project (its tasks, unless `children` says otherwise) but not change it. */
export default function ReadOnlyNote({ children }) {
    const { t } = useTranslation();
    return (
        <p className="jl-readonly-note" role="note">
            <i className="bi bi-eye" aria-hidden="true"></i> {children ?? t("You can see this project's tasks but not change them.")}
        </p>
    );
}
