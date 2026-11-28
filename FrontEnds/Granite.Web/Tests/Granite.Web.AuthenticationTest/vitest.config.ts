//////////////////////////////////////////////////////////////////////////////
// Granite.Web.AuthenticationTest
//////////////////////////////////////////////////////////////////////////////

import { defineConfig } from "vitest/config";

export default defineConfig({
    cacheDir: ".yarn/vite",
    resolve: {
        dedupe: ["@mantine/core", "@mantine/hooks", "react", "react-dom", "react-router", "react-router-dom"],
    },
    test: {
        environment: "jsdom",
        include:     ["src/test/typescript/**/*Test.{ts,tsx}"],
        setupFiles:  ["src/test/typescript/setup.ts"],
    },
});

//////////////////////////////////////////////////////////////////////////////
