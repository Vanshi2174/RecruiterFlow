/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        serif: ['Newsreader', 'Georgia', 'Cambria', 'Times New Roman', 'serif'],
        sans: ['Inter', 'system-ui', '-apple-system', 'sans-serif'],
      },
      colors: {
        canvas: '#F7F9FC',
        paleBlue: '#EEF4FF',
        navy: '#0F172A',
        slateMuted: '#475569',
        accent: '#5B86F7',
        accentHover: '#4774EB',
      },
      boxShadow: {
        card: '0 12px 32px -12px rgba(15, 23, 42, 0.06), 0 1px 3px rgba(15, 23, 42, 0.03)',
        soft: '0 4px 16px -4px rgba(91, 134, 247, 0.22)',
      },
    },
  },
  plugins: [],
}
