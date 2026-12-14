/** Design tokens reproduced from the wireframes' :root block. */
/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        paper: '#FAF6EF',
        surface: '#FFFFFF',
        ink: '#1F2430',
        muted: '#4A5060',
        line: '#CFC7B8',
        primary: { DEFAULT: '#12403C', soft: '#E3EFEC', edge: '#B7D3CD' },
        accent: { DEFAULT: '#B4472B', soft: '#F8E4DC' },
        gold: '#E7B84B',
        ok: { DEFAULT: '#1E6B3A', soft: '#E1F1E6' },
        warn: { DEFAULT: '#7A5200', soft: '#FFF1CC' },
        err: { DEFAULT: '#A3231B', soft: '#FBE3E0' },
        info: { DEFAULT: '#1D4E89', soft: '#E1EBF7' },
        neutral: { soft: '#EFE8DA', ink: '#3B3A33', edge: '#7A7160' },
        field: '#5B6070',
        focus: '#0B5CD5',
      },
      fontFamily: {
        heading: ['Georgia', '"Times New Roman"', 'serif'],
        body: ['"Atkinson Hyperlegible"', 'Verdana', '"Segoe UI"', 'sans-serif'],
      },
      fontSize: {
        base: ['17px', '1.55'],
      },
      borderRadius: { card: '10px' },
    },
  },
  plugins: [],
};
