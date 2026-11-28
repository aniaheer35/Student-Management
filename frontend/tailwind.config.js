/** @type {import('tailwindcss').Config} */
export default {
  darkMode: ["class"],
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      fontFamily: {
        sans: ["Inter", "system-ui", "-apple-system", "sans-serif"],
      },
      colors: {
        background: "var(--bg-main)",
        foreground: "var(--text-primary)",
        card: "var(--bg-card)",
        sidebar: "var(--bg-sidebar)",
        border: "var(--border-color)",
        primary: {
          DEFAULT: "var(--brand-primary)",
          secondary: "var(--brand-secondary)",
          foreground: "#FFFFFF",
        },
        muted: {
          DEFAULT: "var(--bg-muted)",
          foreground: "var(--text-secondary)",
        },
        success: "#16A34A",
        warning: "#D97706",
        danger: "#DC2626",
      },
      borderRadius: {
        xl: "14px",
        lg: "12px",
        md: "10px",
      },
    },
  },
  plugins: [],
};
