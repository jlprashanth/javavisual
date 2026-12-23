import { fileURLToPath } from "node:url";
import { defineConfig } from "vite";

const path = (relative: string) => fileURLToPath(new URL(relative, import.meta.url));

export default defineConfig({
  // Relative paths: the page is served from a folder (GitHub Pages: /javavisual/).
  base: "./",
  resolve: {
    alias: {
      "virtual:engine-java": path("./engine/build/generated/teavm/js/java.js"),
      "virtual:engine-typescript": path("./engine/build/generated/teavm/js/typescript.js"),
    },
  },
  worker: { format: "es" },
  // The lesson files are read from the app's assets, outside web/.
  server: { fs: { allow: [path("..")] } },
});
