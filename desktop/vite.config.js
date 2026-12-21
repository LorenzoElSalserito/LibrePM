import { defineConfig, loadEnv } from "vite";
import { apiConnectSource, configureRendererCsp } from "./scripts/lib/renderer-csp.mjs";
import react from "@vitejs/plugin-react";
import path from "path";
import fs from "fs";

// The version shown by the app comes from package.json
const packageJson = JSON.parse(fs.readFileSync("./package.json", "utf-8"));
const appVersion = packageJson.version;

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "VITE_");
  const apiUrl = process.env.VITE_API_BASE_URL ?? env.VITE_API_BASE_URL ?? "";
  apiConnectSource(apiUrl);
  return {
    plugins: [
      react(),
      {
        name: "librepm-renderer-csp",
        transformIndexHtml: (html) => configureRendererCsp(html, apiUrl),
      },
    ],

    define: {
      __APP_VERSION__: JSON.stringify(appVersion),
    },

    // Base path for production build
    base: "./",

    // Development server
    server: {
      port: 5173,
      strictPort: true,
      host: true,
    },

    // Build configuration
    build: {
      outDir: "dist",
      emptyOutDir: true,
      sourcemap: true,
      rollupOptions: {
        output: {
          // React and the base components are needed by the start page. Everything else is split by Rollup along
          // the lazy pages: a manual chunk also takes the dependencies no other manual chunk claims (React had gone
          // into the editor chunk, Babel helpers into the calendar one), so the start page loaded the markdown editor
          // and the calendar it does not show.
          manualChunks(id) {
            const pkg = /node_modules\/((?:@[^/]+\/)?[^/]+)\//.exec(id)?.[1];
            if (["react", "react-dom", "scheduler"].includes(pkg)) return "react-vendor";
            if (["bootstrap", "react-toastify"].includes(pkg)) return "ui-vendor";
            return undefined;
          },
        },
      },
    },

    // Path aliases
    resolve: {
      alias: {
        "@": path.resolve(__dirname, "./src"),
        "@components": path.resolve(__dirname, "./src/components"),
        "@pages": path.resolve(__dirname, "./src/pages"),
        "@api": path.resolve(__dirname, "./src/api"),
        "@styles": path.resolve(__dirname, "./src/styles"),
        "@layout": path.resolve(__dirname, "./src/layout"),
      },
    },

    // CSS configuration
    css: {
      devSourcemap: true,
    },

    // Optimize dependencies
    optimizeDeps: {
      include: [
        "react",
        "react-dom",
        "bootstrap",
        "react-toastify",
        "react-big-calendar",
        "date-fns",
        "@uiw/react-md-editor",
      ],
    },
  };
});
