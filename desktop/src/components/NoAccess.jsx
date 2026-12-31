/** In place of a page or a tab that the person's role in the project does not cover. */
export default function NoAccess({ children }) {
    return (
        <div className="text-center py-5 text-muted">
            <i className="bi bi-lock fs-1 d-block mb-3" aria-hidden="true"></i>
            <p className="mb-0">{children}</p>
        </div>
    );
}
