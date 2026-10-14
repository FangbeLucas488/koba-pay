/** Analyse les composants et gabarits Angular afin de générer uniquement les classes utilisées. */
module.exports = {
  content: ['./src/**/*.{html,ts}'],
  theme: {
    extend: {
      colors: {
        ink: '#102a43',
        orange: {
          DEFAULT: '#c2410c',
          hover: '#9a3412',
          300: '#fdba74',
        },
        mist: '#fff7ed',
      },
    },
  },
  plugins: [],
};
