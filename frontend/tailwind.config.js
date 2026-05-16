/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        bg:     '#0f172a',
        card:   '#1e293b',
        border: '#334155',
        bull:   '#22c55e',
        bear:   '#ef4444',
        warn:   '#f59e0b',
      },
    },
  },
  plugins: [],
};
