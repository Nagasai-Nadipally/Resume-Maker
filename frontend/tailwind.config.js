/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          DEFAULT: '#101F3C',
          800: '#0B1729',
          700: '#16294A',
          600: '#1E3358',
          500: '#2B4470',
        },
        parchment: {
          DEFAULT: '#F4EFE2',
          100: '#FBF9F3',
          200: '#EDE6D3',
        },
        gold: {
          DEFAULT: '#C9A227',
          600: '#B08F1F',
          300: '#E0C465',
        },
        cleared: {
          DEFAULT: '#3F7D58',
          100: '#E4EFE8',
        },
        hold: {
          DEFAULT: '#A63D40',
          100: '#F5E4E4',
        },
      },
      fontFamily: {
        display: ['"Space Grotesk"', 'sans-serif'],
        sans: ['"IBM Plex Sans"', 'ui-sans-serif', 'sans-serif'],
        mono: ['"IBM Plex Mono"', 'ui-monospace', 'monospace'],
      },
      backgroundImage: {
        'grain': "url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='120' height='120'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='0.035'/%3E%3C/svg%3E\")",
      },
    },
  },
  plugins: [],
};
