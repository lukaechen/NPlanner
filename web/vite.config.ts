import { defineConfig } from "vite";

// Relative base: the same build works at any GitHub Pages path (/<repo>/) and locally.
export default defineConfig({ base: "./", define: { __VERSION__: JSON.stringify("0.1.0") }, esbuild: { jsx: "automatic", jsxImportSource: "preact" } });
