/**
 * Saves a chart drawn in SVG as a PNG image or as a one-page PDF, in the renderer and without libraries.
 * The page's style sheets do not travel with an SVG turned into an image, so the styles that draw the chart are
 * copied onto each element first.
 */

const STYLE_PROPERTIES = ["fill", "fill-opacity", "stroke", "stroke-width", "stroke-opacity", "stroke-dasharray", "opacity",
    "font-family", "font-size", "font-weight", "text-anchor", "dominant-baseline", "display", "visibility"];

/** A copy of the SVG that draws the same without the page's style sheets. */
export function standaloneSvg(svg, background) {
    const copy = svg.cloneNode(true);
    const sources = [svg, ...svg.querySelectorAll("*")];
    const targets = [copy, ...copy.querySelectorAll("*")];
    sources.forEach((node, index) => {
        const computed = getComputedStyle(node);
        targets[index].setAttribute("style", STYLE_PROPERTIES.map((name) => `${name}:${computed.getPropertyValue(name)}`).join(";"));
    });
    const { width, height } = svg.getBoundingClientRect();
    copy.setAttribute("xmlns", "http://www.w3.org/2000/svg");
    copy.setAttribute("width", String(Math.ceil(width)));
    copy.setAttribute("height", String(Math.ceil(height)));
    const backdrop = document.createElementNS("http://www.w3.org/2000/svg", "rect");
    backdrop.setAttribute("width", "100%");
    backdrop.setAttribute("height", "100%");
    backdrop.setAttribute("fill", background);
    copy.insertBefore(backdrop, copy.firstChild);
    return { markup: new XMLSerializer().serializeToString(copy), width: Math.ceil(width), height: Math.ceil(height) };
}

/** Draws the SVG on a canvas at twice its size, for a sharp image. */
export async function svgToCanvas(svg, background, scale = 2) {
    const { markup, width, height } = standaloneSvg(svg, background);
    const image = new Image();
    image.src = `data:image/svg+xml;charset=utf-8,${encodeURIComponent(markup)}`;
    await image.decode();
    const canvas = document.createElement("canvas");
    canvas.width = width * scale;
    canvas.height = height * scale;
    const context = canvas.getContext("2d");
    context.scale(scale, scale);
    context.drawImage(image, 0, 0, width, height);
    return canvas;
}

export const canvasBlob = (canvas, type, quality) => new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error("canvas"))), type, quality);
});

/**
 * A PDF with one landscape A4 page holding a JPEG image, scaled to fit inside a margin and centred.
 * @param {Uint8Array} jpeg the image bytes
 * @param {number} width image width in pixels
 * @param {number} height image height in pixels
 * @returns {Uint8Array}
 */
export function pdfWithImage(jpeg, width, height) {
    const page = { width: 842, height: 595 };
    const margin = 24;
    const scale = Math.min((page.width - 2 * margin) / width, (page.height - 2 * margin) / height);
    const drawn = { width: +(width * scale).toFixed(2), height: +(height * scale).toFixed(2) };
    const x = +((page.width - drawn.width) / 2).toFixed(2);
    const y = +((page.height - drawn.height) / 2).toFixed(2);
    const content = `q ${drawn.width} 0 0 ${drawn.height} ${x} ${y} cm /Im0 Do Q`;

    const encoder = new TextEncoder();
    const parts = [];
    const offsets = [];
    let length = 0;
    const push = (chunk) => {
        const bytes = typeof chunk === "string" ? encoder.encode(chunk) : chunk;
        parts.push(bytes);
        length += bytes.length;
    };
    const object = (number, body, stream) => {
        offsets[number] = length;
        push(`${number} 0 obj\n${body}\n`);
        if (stream) {
            push("stream\n");
            push(stream);
            push("\nendstream\n");
        }
        push("endobj\n");
    };

    push("%PDF-1.4\n");
    object(1, "<< /Type /Catalog /Pages 2 0 R >>");
    object(2, "<< /Type /Pages /Kids [3 0 R] /Count 1 >>");
    object(3, `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${page.width} ${page.height}] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>`);
    object(4, `<< /Type /XObject /Subtype /Image /Width ${width} /Height ${height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.length} >>`, jpeg);
    object(5, `<< /Length ${content.length} >>`, encoder.encode(content));
    const xref = length;
    push(`xref\n0 6\n0000000000 65535 f \n${offsets.slice(1).map((offset) => `${String(offset).padStart(10, "0")} 00000 n \n`).join("")}`);
    push(`trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`);

    const pdf = new Uint8Array(length);
    let at = 0;
    for (const bytes of parts) {
        pdf.set(bytes, at);
        at += bytes.length;
    }
    return pdf;
}

/** A file name made of the project name, what the file holds and today's date. */
export function exportFileName(projectName, kind, extension, today = new Date()) {
    const name = String(projectName || "").normalize("NFKD").replace(/[̀-ͯ]/g, "")
        .replace(/[^\p{L}\p{N}]+/gu, "-").replace(/^-+|-+$/g, "").toLowerCase() || "librepm";
    const date = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
    return `${name}-${kind}-${date}.${extension}`;
}

export function downloadBlob(blob, fileName) {
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = fileName;
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 0);
}
