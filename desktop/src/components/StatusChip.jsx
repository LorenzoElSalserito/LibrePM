// State shown with tone, icon and text together, never colour alone (shared suite grammar with AssociaGo).
const TONES = {
    success: "bi-check-circle",
    warning: "bi-exclamation-triangle",
    danger: "bi-x-circle",
    info: "bi-info-circle",
    primary: "bi-arrow-right-circle",
    neutral: "bi-circle",
};
// Bootstrap colour names used by the pages' status helpers.
const FROM_BOOTSTRAP = { secondary: "neutral", dark: "neutral", light: "neutral" };

export default function StatusChip({ tone = "neutral", children, ...rest }) {
    const resolved = TONES[tone] ? tone : FROM_BOOTSTRAP[tone] || "neutral";
    return (
        <span className={`jl-status-chip jl-status-${resolved}`} {...rest}>
            <i className={`bi ${TONES[resolved]}`} aria-hidden="true" />
            {children}
        </span>
    );
}
