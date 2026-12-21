import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import LanguageDetector from 'i18next-browser-languagedetector';

import { AVAILABLE_LANGUAGES, loadDictionary } from './languages.js';

/** i18next reads each language from its own chunk; changeLanguage waits for it before switching. */
const lazyDictionaries = {
  type: 'backend',
  init() {},
  read(language, namespace, callback) {
    loadDictionary(language).then((translation) => callback(null, translation), (error) => callback(error, null));
  },
};

// The page language follows the interface language (WCAG 3.1.1): screen readers and hyphenation use it.
i18n.on('languageChanged', (lng) => {
  if (typeof document !== 'undefined') document.documentElement.lang = (lng || 'en').split('-')[0];
});

/** Resolves once the language in use and the fallback are loaded: the app is mounted after it. */
export const i18nReady = i18n
  .use(lazyDictionaries)
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    detection: { order: ['localStorage', 'navigator', 'htmlTag'], lookupLocalStorage: 'librepm_language', caches: [] },
    fallbackLng: 'en',
    supportedLngs: AVAILABLE_LANGUAGES.map((language) => language.code),
    interpolation: {
      escapeValue: false, // not needed for react as it escapes by default
    },
  });

export default i18n;
