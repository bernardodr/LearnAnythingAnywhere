// https://docs.expo.dev/guides/using-eslint/
const { defineConfig } = require('eslint/config');
const expoConfig = require('eslint-config-expo/flat');

// No em dashes in anything the app shows (the owner, issue #80): strings, template text and JSX text. Comments are
// free. The server filters every AI-written word the same way (com.laa.safety.Dashes).
const EM_DASH = '[—―⸺⸻]';
const noEmDash = 'No em dashes in the app’s text: use a comma, a colon or a full stop (issue #80).';

// On the web, react-native-svg hands every prop of an Svg to the <svg> element, and React rejects React Native's
// accessibility props there with a warning (issue #96). A drawing is hidden from screen readers by a View around it,
// as Ornament in ui.tsx does; the Svg itself takes only aria-hidden.
const SVG_NATIVE_A11Y = '^(accessible|importantForAccessibility|accessibilityElementsHidden)$';
const svgA11y = 'Put this on a View around the Svg, not on the Svg: on the web it reaches the <svg> element, and React rejects it (issue #96).';

module.exports = defineConfig([
  expoConfig,
  {
    ignores: ['dist/*'],
  },
  {
    rules: {
      'no-restricted-syntax': [
        'error',
        { selector: `Literal[value=/${EM_DASH}/]`, message: noEmDash },
        { selector: `TemplateElement[value.raw=/${EM_DASH}/]`, message: noEmDash },
        { selector: `JSXText[value=/${EM_DASH}/]`, message: noEmDash },
        { selector: `JSXOpeningElement[name.name='Svg'] > JSXAttribute[name.name=/${SVG_NATIVE_A11Y}/]`, message: svgA11y },
      ],
    },
  },
]);
