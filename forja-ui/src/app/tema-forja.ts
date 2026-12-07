import { definePreset } from '@primeuix/themes';
import Aura from '@primeuix/themes/aura';

/** Tema da Forja: Aura com a cor primária em tons de brasa (laranja) e superfícies em carvão. */
export const TemaForja = definePreset(Aura, {
  semantic: {
    primary: {
      50: '#fff4ec',
      100: '#ffe3cf',
      200: '#ffc49e',
      300: '#ff9e63',
      400: '#f8823a',
      500: '#f26b1d',
      600: '#d95712',
      700: '#b44410',
      800: '#8f3713',
      900: '#742f13',
      950: '#3f1506',
    },
    colorScheme: {
      dark: {
        surface: {
          0: '#ffffff',
          50: '#f3ede7',
          100: '#e2dad3',
          200: '#c7bdb4',
          300: '#a39890',
          400: '#7d736c',
          500: '#5c534d',
          600: '#433c37',
          700: '#322c28',
          800: '#26211e',
          900: '#1e1a17',
          950: '#14110f',
        },
      },
    },
  },
});
