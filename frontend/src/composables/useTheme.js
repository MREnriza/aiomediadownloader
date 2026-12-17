import { ref } from 'vue'

/**
 * Light/dark theme state. It follows the OS preference until the user toggles
 * it manually; the choice is then persisted in localStorage. index.html runs
 * the same logic before Vue loads so there is no flash of the wrong theme.
 */

const theme = ref('dark')
let initialized = false

function apply(value) {
  theme.value = value
  document.documentElement.classList.toggle('dark', value === 'dark')
}

export function useTheme() {
  if (!initialized && typeof window !== 'undefined') {
    initialized = true
    const stored = localStorage.getItem('theme')
    const system = window.matchMedia('(prefers-color-scheme: dark)')
    apply(stored === 'light' || stored === 'dark' ? stored : system.matches ? 'dark' : 'light')
    // Follow the OS while the user has not picked a theme manually.
    system.addEventListener('change', (event) => {
      if (!localStorage.getItem('theme')) apply(event.matches ? 'dark' : 'light')
    })
  }

  function toggle() {
    const next = theme.value === 'dark' ? 'light' : 'dark'
    localStorage.setItem('theme', next)
    apply(next)
  }

  return { theme, toggle }
}
