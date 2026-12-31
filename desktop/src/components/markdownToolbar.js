import { cloneElement, isValidElement, useMemo } from "react";
import { useTranslation } from "react-i18next";
import { commands } from "@uiw/react-md-editor";

/** "Bold (Ctrl+B)": the editor's own labels are in English and keep the shortcut in brackets. */
function label(t, command) {
    const heading = /^heading(\d)$/.exec(command.name);
    const name = heading ? t("markdown.heading", { level: heading[1] }) : t(`markdown.${command.name}`);
    const shortcut = /\(([^)]+)\)/.exec(command.buttonProps["aria-label"])?.[1];
    return shortcut ? `${name} (${shortcut.replace(/\s/g, "").replace(/(^|\+)([a-z])/g, (_, plus, letter) => plus + letter.toUpperCase())})` : name;
}

// The SVG icons ship with role="img" and no name, which screen readers announce as unnamed images (axe svg-img-alt):
// the button carries the name, the icon is decorative.
function localized(t, command) {
    if (!command.buttonProps) return command;
    const name = label(t, command);
    return {
        ...command,
        buttonProps: { ...command.buttonProps, "aria-label": name, title: name },
        ...(isValidElement(command.icon) && { icon: cloneElement(command.icon, { "aria-hidden": "true", focusable: "false" }) }),
        ...(Array.isArray(command.children) && { children: command.children.map((child) => localized(t, child)) }),
    };
}

/** The buttons of the Markdown editor, named in the language of the interface: spread it on `<MDEditor>`. */
export function useMarkdownToolbar() {
    const { t } = useTranslation();
    return useMemo(() => ({
        commands: commands.getCommands().map((command) => localized(t, command)),
        extraCommands: commands.getExtraCommands().map((command) => localized(t, command)),
    }), [t]);
}
