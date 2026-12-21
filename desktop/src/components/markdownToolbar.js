import { cloneElement, isValidElement } from "react";
import { commands } from "@uiw/react-md-editor";

// The editor's toolbar buttons already carry an aria-label; their SVG icons ship with role="img" and no name,
// which screen readers announce as unnamed images (axe svg-img-alt). Mark them decorative.
const decorative = (command) => (isValidElement(command.icon)
    ? { ...command, icon: cloneElement(command.icon, { "aria-hidden": "true", focusable: "false" }) }
    : command);

export const markdownCommands = commands.getCommands().map(decorative);
export const markdownExtraCommands = commands.getExtraCommands().map(decorative);
