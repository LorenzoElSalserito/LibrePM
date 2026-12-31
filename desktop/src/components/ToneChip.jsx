/** A status or a priority: its colour in the catalogue is a dot and a tint, never the ground of the text. */
export default function ToneChip({ color, children, ...rest }) {
    return <span className="jl-tone-chip" style={color ? { "--tone": color } : undefined} {...rest}>{children}</span>;
}
