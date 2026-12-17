import { ref } from 'vue'

/**
 * Minimal i18n: message tables per language, auto-detection from the
 * browser/system language (`navigator.languages`), and a persisted manual
 * choice. Usage: `const { t, locale, setLocale } = useI18n()` then `t('hero.title')`.
 * Placeholders look like `{n}` and are filled by the second argument.
 */

export const LANGUAGES = [
  { code: 'en', label: 'English' },
  { code: 'de', label: 'Deutsch' },
  { code: 'es', label: 'Español' },
  { code: 'fr', label: 'Français' },
]

const messages = {
  en: {
    'hero.title': 'Download videos from',
    'hero.accent': 'anywhere',
    'hero.subtitle':
      'Paste a link from YouTube, X, Instagram, Facebook, Reddit, Bluesky or LinkedIn. Batch links and playlists are queued automatically.',
    'paste.placeholder': 'Paste one or more video URLs (one per line)…',
    'paste.fetch': 'Fetch',
    'paste.fetching': 'Fetching…',
    'paste.queue': 'Queue {n} links',
    'paste.detected': 'Detected:',
    'paste.batchHint': '{n} links will be queued for batch download',
    'paste.clear': 'Clear',
    'preview.playlist': 'Playlist · {n} items',
    'quality.label': 'Quality',
    'quality.download': 'Download',
    'quality.downloading': 'Downloading…',
    'queue.title': 'Queue · {n}',
    'queue.clearFinished': 'Clear finished',
    'queue.queued': 'Queued',
    'queue.running': 'Downloading',
    'queue.done': 'Done',
    'queue.failed': 'Failed',
    'queue.waiting': 'Waiting for a worker…',
    'queue.save': 'Save',
    'queue.lost': 'Lost connection to the server',
    'hints.title': 'Recognised links',
    'loading.fetching': 'Fetching video info…',
    'theme.toLight': 'Switch to light mode',
    'theme.toDark': 'Switch to dark mode',
    'lang.label': 'Language',
    'footer.legal':
      "Only download content you own or have permission to use. Respect each platform's terms of service.",
  },
  de: {
    'hero.title': 'Videos herunterladen von',
    'hero.accent': 'überall',
    'hero.subtitle':
      'Füge einen Link von YouTube, X, Instagram, Facebook, Reddit, Bluesky oder LinkedIn ein. Stapel-Links und Playlists werden automatisch eingereiht.',
    'paste.placeholder': 'Füge eine oder mehrere Video-URLs ein (eine pro Zeile)…',
    'paste.fetch': 'Abrufen',
    'paste.fetching': 'Wird abgerufen…',
    'paste.queue': '{n} Links einreihen',
    'paste.detected': 'Erkannt:',
    'paste.batchHint': '{n} Links werden für den Stapel-Download eingereiht',
    'paste.clear': 'Leeren',
    'preview.playlist': 'Playlist · {n} Einträge',
    'quality.label': 'Qualität',
    'quality.download': 'Herunterladen',
    'quality.downloading': 'Wird heruntergeladen…',
    'queue.title': 'Warteschlange · {n}',
    'queue.clearFinished': 'Abgeschlossene entfernen',
    'queue.queued': 'Eingereiht',
    'queue.running': 'Wird geladen',
    'queue.done': 'Fertig',
    'queue.failed': 'Fehlgeschlagen',
    'queue.waiting': 'Wartet auf Worker…',
    'queue.save': 'Speichern',
    'queue.lost': 'Verbindung zum Server verloren',
    'hints.title': 'Erkannte Links',
    'loading.fetching': 'Video-Info wird abgerufen…',
    'theme.toLight': 'Zum hellen Modus wechseln',
    'theme.toDark': 'Zum dunklen Modus wechseln',
    'lang.label': 'Sprache',
    'footer.legal':
      'Lade nur Inhalte herunter, die dir gehören oder für die du die Erlaubnis hast. Beachte die Nutzungsbedingungen der Plattformen.',
  },
  es: {
    'hero.title': 'Descarga videos de',
    'hero.accent': 'cualquier lugar',
    'hero.subtitle':
      'Pega un enlace de YouTube, X, Instagram, Facebook, Reddit, Bluesky o LinkedIn. Los lotes de enlaces y las listas de reproducción se encolan automáticamente.',
    'paste.placeholder': 'Pega una o varias URL de vídeo (una por línea)…',
    'paste.fetch': 'Obtener',
    'paste.fetching': 'Obteniendo…',
    'paste.queue': 'Encolar {n} enlaces',
    'paste.detected': 'Detectado:',
    'paste.batchHint': 'Se encolarán {n} enlaces para descarga por lotes',
    'paste.clear': 'Borrar',
    'preview.playlist': 'Lista · {n} elementos',
    'quality.label': 'Calidad',
    'quality.download': 'Descargar',
    'quality.downloading': 'Descargando…',
    'queue.title': 'Cola · {n}',
    'queue.clearFinished': 'Limpiar completados',
    'queue.queued': 'En cola',
    'queue.running': 'Descargando',
    'queue.done': 'Listo',
    'queue.failed': 'Fallido',
    'queue.waiting': 'Esperando un worker…',
    'queue.save': 'Guardar',
    'queue.lost': 'Conexión perdida con el servidor',
    'hints.title': 'Enlaces reconocidos',
    'loading.fetching': 'Obteniendo información del vídeo…',
    'theme.toLight': 'Cambiar al modo claro',
    'theme.toDark': 'Cambiar al modo oscuro',
    'lang.label': 'Idioma',
    'footer.legal':
      'Descarga solo contenido propio o con permiso. Respeta los términos de cada plataforma.',
  },
  fr: {
    'hero.title': 'Téléchargez des vidéos depuis',
    'hero.accent': 'partout',
    'hero.subtitle':
      'Collez un lien de YouTube, X, Instagram, Facebook, Reddit, Bluesky ou LinkedIn. Les lots de liens et les playlists sont mis en file automatiquement.',
    'paste.placeholder': 'Collez une ou plusieurs URL de vidéo (une par ligne)…',
    'paste.fetch': 'Récupérer',
    'paste.fetching': 'Récupération…',
    'paste.queue': 'Mettre {n} liens en file',
    'paste.detected': 'Détecté :',
    'paste.batchHint': '{n} liens seront mis en file pour un téléchargement par lot',
    'paste.clear': 'Effacer',
    'preview.playlist': 'Playlist · {n} éléments',
    'quality.label': 'Qualité',
    'quality.download': 'Télécharger',
    'quality.downloading': 'Téléchargement…',
    'queue.title': 'File · {n}',
    'queue.clearFinished': 'Vider les terminés',
    'queue.queued': 'En file',
    'queue.running': 'Téléchargement',
    'queue.done': 'Terminé',
    'queue.failed': 'Échoué',
    'queue.waiting': 'En attente d’un worker…',
    'queue.save': 'Enregistrer',
    'queue.lost': 'Connexion au serveur perdue',
    'hints.title': 'Liens reconnus',
    'loading.fetching': 'Récupération des infos vidéo…',
    'theme.toLight': 'Passer en mode clair',
    'theme.toDark': 'Passer en mode sombre',
    'lang.label': 'Langue',
    'footer.legal':
      'Ne téléchargez que du contenu dont vous êtes propriétaire ou que vous êtes autorisé à télécharger. Respectez les conditions d’utilisation de chaque plateforme.',
  },
}

function detectLocale() {
  const stored = localStorage.getItem('lang')
  if (stored && messages[stored]) return stored
  const candidates =
    navigator.languages && navigator.languages.length ? navigator.languages : [navigator.language]
  for (const tag of candidates) {
    const code = String(tag).toLowerCase().split('-')[0]
    if (messages[code]) return code
  }
  return 'en'
}

const locale = ref('en')
let initialized = false

export function useI18n() {
  if (!initialized) {
    initialized = true
    locale.value = detectLocale()
    document.documentElement.lang = locale.value
  }

  function setLocale(code) {
    if (!messages[code]) return
    locale.value = code
    document.documentElement.lang = code
    localStorage.setItem('lang', code)
  }

  function t(key, params) {
    const table = messages[locale.value] || messages.en
    let text = table[key] ?? messages.en[key] ?? key
    if (params) {
      for (const [name, value] of Object.entries(params)) {
        text = text.replaceAll(`{${name}}`, value)
      }
    }
    return text
  }

  return { locale, setLocale, t, languages: LANGUAGES }
}
