const COLOURS: Record<string, string> = {
  'off white': '#f5f0e1', cream: '#f6edcf', 'navy blue': '#1c2b52', navy: '#1c2b52', 'sky blue': '#8cc5e8', 'light blue': '#a9cdea',
  'royal blue': '#2747a8', maroon: '#6d1a2b', 'bottle green': '#0f4a38', 'light green': '#a5cfa0', 'dark brown': '#45291a',
  'light brown': '#a9764c', brown: '#6f4326', tan: '#c08a56', coffee: '#4b3324', mustard: '#d9a21b', holud: '#f2b41c', ash: '#a8adb0',
  'light grey': '#cfd2d4', 'dark grey': '#4e5357', charcoal: '#373b40', golden: '#c9a24a', mint: '#b9e4cf', sand: '#dbc7a0', gold: '#c9a24a', wine: '#5e1f33',
}

/** The colour to paint for a name typed by the admin, or null when the name is not known. */
export function paint(name: string): string | null {
  const key = name.trim().toLowerCase()
  const css = key.replace(/\s+/g, '')
  return COLOURS[key] ?? (CSS.supports('color', css) ? css : null)
}
