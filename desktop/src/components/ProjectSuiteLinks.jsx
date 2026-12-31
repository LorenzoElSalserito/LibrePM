import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { orEmpty } from "../utils/load-failed.js";

/** Project detail › Info: the records of AssociaGo linked to this project by the adoption. Nothing when there are none. */
export default function ProjectSuiteLinks({ projectId }) {
    const { t } = useTranslation();
    const id = useId();
    const [links, setLinks] = useState([]);

    useEffect(() => {
        let live = true;
        librepm.projectSuiteLinks(projectId).then((loaded) => { if (live) setLinks(loaded); }).catch(orEmpty());
        return () => { live = false; };
    }, [projectId]);

    if (links.length === 0) return null;
    return (
        <section className="mt-3 pt-3 border-top" aria-labelledby={`${id}-title`} data-testid="project-suite-links">
            <h3 className="h6" id={`${id}-title`}>{t("Linked in AssociaGo")}</h3>
            <ul className="list-unstyled mb-0">
                {links.map((link) => (
                    <li key={`${link.type}/${link.label}/${link.code ?? ""}`} className="mb-1">
                        {link.label}
                        {link.code && <span className="font-monospace text-body-secondary small ms-2">{link.code}</span>}
                        {link.state && <span className="badge text-bg-secondary ms-2">{link.state}</span>}
                    </li>
                ))}
            </ul>
        </section>
    );
}
