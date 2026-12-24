// ==========================================================================
// Икони (линиски SVG, 24×24, во стилот на Lucide – MIT лиценца)
// Употреба: icon('check') или icon('trophy', { size: 28, cls: 'x' })
// ==========================================================================

const ICONS = {
  home: '<path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><path d="M9 22V12h6v10"/>',
  book: '<path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/>',
  grid: '<rect width="7" height="7" x="3" y="3" rx="1.5"/><rect width="7" height="7" x="14" y="3" rx="1.5"/><rect width="7" height="7" x="14" y="14" rx="1.5"/><rect width="7" height="7" x="3" y="14" rx="1.5"/>',
  users: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>',
  user: '<path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
  play: '<polygon points="6 3 20 12 6 21 6 3"/>',
  lock: '<rect width="18" height="11" x="3" y="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  check: '<path d="M20 6 9 17l-5-5"/>',
  x: '<path d="M18 6 6 18"/><path d="m6 6 12 12"/>',
  checkCircle: '<circle cx="12" cy="12" r="10"/><path d="m9 12 2 2 4-4"/>',
  xCircle: '<circle cx="12" cy="12" r="10"/><path d="m15 9-6 6"/><path d="m9 9 6 6"/>',
  alert: '<circle cx="12" cy="12" r="10"/><path d="M12 8v4"/><path d="M12 16h.01"/>',
  clock: '<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>',
  hourglass: '<path d="M5 22h14"/><path d="M5 2h14"/><path d="M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22"/><path d="M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2"/>',
  chevronRight: '<path d="m9 18 6-6-6-6"/>',
  chevronLeft: '<path d="m15 18-6-6 6-6"/>',
  chevronDown: '<path d="m6 9 6 6 6-6"/>',
  arrowRight: '<path d="M5 12h14"/><path d="m12 5 7 7-7 7"/>',
  arrowLeft: '<path d="m12 19-7-7 7-7"/><path d="M19 12H5"/>',
  logOut: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/>',
  logIn: '<path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><path d="m10 17 5-5-5-5"/><path d="M15 12H3"/>',
  trophy: '<path d="M6 9H4.5a2.5 2.5 0 0 1 0-5H6"/><path d="M18 9h1.5a2.5 2.5 0 0 0 0-5H18"/><path d="M4 22h16"/><path d="M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22"/><path d="M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22"/><path d="M18 2H6v7a6 6 0 0 0 12 0V2Z"/>',
  star: '<path d="M11.5 2.6a.6.6 0 0 1 1 0l2.6 5.3 5.8.85a.6.6 0 0 1 .33 1.02l-4.2 4.1 1 5.78a.6.6 0 0 1-.87.63L12 17.56l-5.17 2.72a.6.6 0 0 1-.87-.63l1-5.78-4.2-4.1a.6.6 0 0 1 .33-1.02l5.8-.85z"/>',
  zap: '<path d="M13 2 3 14h9l-1 8 10-12h-9l1-8z"/>',
  target: '<circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/>',
  barChart: '<path d="M12 20V10"/><path d="M18 20V4"/><path d="M6 20v-4"/>',
  refresh: '<path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/>',
  globe: '<circle cx="12" cy="12" r="10"/><path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20"/><path d="M2 12h20"/>',
  moon: '<path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9z"/>',
  settings: '<path d="M4 21v-7"/><path d="M4 10V3"/><path d="M12 21v-9"/><path d="M12 8V3"/><path d="M20 21v-5"/><path d="M20 12V3"/><path d="M1 14h6"/><path d="M9 8h6"/><path d="M17 16h6"/>',
  monitor: '<rect width="20" height="14" x="2" y="3" rx="2"/><path d="M8 21h8"/><path d="M12 17v4"/>',
  camera: '<path d="M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3z"/><circle cx="12" cy="13" r="3"/>',
  rotate: '<path d="M21 12a9 9 0 1 1-9-9c2.52 0 4.93 1 6.74 2.74L21 8"/><path d="M21 3v5h-5"/>',
  zoomIn: '<circle cx="11" cy="11" r="8"/><path d="m21 21-4.35-4.35"/><path d="M11 8v6"/><path d="M8 11h6"/>',
  zoomOut: '<circle cx="11" cy="11" r="8"/><path d="m21 21-4.35-4.35"/><path d="M8 11h6"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/>',
  ball: '<circle cx="12" cy="12" r="10"/><path d="M19.13 5.09C15.22 9.14 10 10.44 2.25 10.94"/><path d="M21.75 12.84c-6.62-1.41-12.14 1-16.38 6.32"/><path d="M8.56 2.75c4.37 6 6 9.42 8 17.72"/>',
  flask: '<path d="M9 3h6"/><path d="M10 3v6.5L4.6 18.4A1.75 1.75 0 0 0 6.1 21h11.8a1.75 1.75 0 0 0 1.5-2.6L14 9.5V3"/><path d="M7 15h10"/>',
  music: '<path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>',
  code: '<path d="m16 18 6-6-6-6"/><path d="m8 6-6 6 6 6"/>',
  landmark: '<path d="M3 22h18"/><path d="M6 18v-7"/><path d="M10 18v-7"/><path d="M14 18v-7"/><path d="M18 18v-7"/><path d="m12 2 8 5H4z"/>',
  message: '<path d="M7.9 20A9 9 0 1 0 4 16.1L2 22Z"/>',
  send: '<path d="m22 2-7 20-4-9-9-4Z"/><path d="M22 2 11 13"/>',
  sparkles: '<path d="m12 3-1.9 5.8a2 2 0 0 1-1.3 1.3L3 12l5.8 1.9a2 2 0 0 1 1.3 1.3L12 21l1.9-5.8a2 2 0 0 1 1.3-1.3L21 12l-5.8-1.9a2 2 0 0 1-1.3-1.3Z"/>',
  bulb: '<path d="M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5"/><path d="M9 18h6"/><path d="M10 22h4"/>',
  menu: '<path d="M4 6h16"/><path d="M4 12h16"/><path d="M4 18h16"/>',
  copy: '<rect width="14" height="14" x="8" y="8" rx="2"/><path d="M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2"/>',
  hash: '<path d="M4 9h16"/><path d="M4 15h16"/><path d="M10 3 8 21"/><path d="M16 3l-2 18"/>',
  gamepad: '<path d="M6 12h4"/><path d="M8 10v4"/><path d="M15 13h.01"/><path d="M18 11h.01"/><rect width="20" height="12" x="2" y="6" rx="3"/>',
  eye: '<path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>',
  eyeOff: '<path d="M9.88 9.88a3 3 0 1 0 4.24 4.24"/><path d="M10.73 5.08A10.4 10.4 0 0 1 12 5c7 0 10 7 10 7a13.2 13.2 0 0 1-1.67 2.68"/><path d="M6.61 6.61A13.5 13.5 0 0 0 2 12s3 7 10 7a9.7 9.7 0 0 0 5.39-1.61"/><path d="M2 2l20 20"/>',
  layers: '<path d="M12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83Z"/><path d="m22 17.65-9.17 4.16a2 2 0 0 1-1.66 0L2 17.65"/><path d="m22 12.65-9.17 4.16a2 2 0 0 1-1.66 0L2 12.65"/>',
  help: '<circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><path d="M12 17h.01"/>',
  award: '<circle cx="12" cy="8" r="6"/><path d="M15.48 12.89 17 22l-5-3-5 3 1.52-9.11"/>',
  crown: '<path d="m2 4 3 12h14l3-12-6 7-4-7-4 7-6-7z"/><path d="M5 20h14"/>',
  radio: '<path d="M4.9 19.1C1 15.2 1 8.8 4.9 4.9"/><path d="M7.8 16.2c-2.3-2.3-2.3-6.1 0-8.5"/><circle cx="12" cy="12" r="2"/><path d="M16.2 7.8c2.3 2.3 2.3 6.1 0 8.5"/><path d="M19.1 4.9C23 8.8 23 15.1 19.1 19"/>',
  cap: '<path d="M22 10 12 5 2 10l10 5 10-5Z"/><path d="M6 12v5c3 3 9 3 12 0v-5"/><path d="M22 10v6"/>',
  flag: '<path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><path d="M4 22v-7"/>',
  wifiOff: '<path d="M12 20h.01"/><path d="M8.5 16.43a5 5 0 0 1 7 0"/><path d="M2 2l20 20"/><path d="M5 12.86a10 10 0 0 1 5.17-2.69"/><path d="M19 12.86a10 10 0 0 0-2.01-1.49"/><path d="M2 8.82a15 15 0 0 1 4.18-2.65"/><path d="M22 8.82a15 15 0 0 0-11.29-3.76"/>',
  inbox: '<path d="M22 12h-6l-2 3h-4l-2-3H2"/><path d="M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z"/>',
  // икони за квизовите во курсевите (seed/catalog.json)
  basketball: '<circle cx="12" cy="12" r="10"/><path d="M12 2v20"/><path d="M2 12h20"/><path d="M4.93 4.93a10 10 0 0 1 0 14.14"/><path d="M19.07 4.93a10 10 0 0 0 0 14.14"/>',
  tennis: '<circle cx="12" cy="12" r="10"/><path d="M6 5.3a9 9 0 0 1 0 13.4"/><path d="M18 5.3a9 9 0 0 0 0 13.4"/>',
  building: '<path d="M6 22V4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v18Z"/><path d="M6 12H4a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2h2"/><path d="M18 9h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-2"/><path d="M10 6h4"/><path d="M10 10h4"/><path d="M10 14h4"/><path d="M10 18h4"/>',
  mountain: '<path d="m8 3 4 8 5-5 5 15H2L8 3z"/><path d="M4.14 15.08c2.62-1.57 5.24-1.43 7.86.42 2.74 1.94 5.49 2 8.23.19"/>',
  map: '<path d="M14.106 5.553a2 2 0 0 0 1.788 0l3.659-1.83A1 1 0 0 1 21 4.619v12.764a1 1 0 0 1-.553.894l-4.553 2.277a2 2 0 0 1-1.788 0l-4.212-2.106a2 2 0 0 0-1.788 0l-3.659 1.83A1 1 0 0 1 3 19.381V6.618a1 1 0 0 1 .553-.894l4.553-2.277a2 2 0 0 1 1.788 0z"/><path d="M15 5.764v15"/><path d="M9 3.236v15"/>',
  palette: '<circle cx="13.5" cy="6.5" r=".5" fill="currentColor"/><circle cx="17.5" cy="10.5" r=".5" fill="currentColor"/><circle cx="8.5" cy="7.5" r=".5" fill="currentColor"/><circle cx="6.5" cy="12.5" r=".5" fill="currentColor"/><path d="M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z"/>',
  atom: '<circle cx="12" cy="12" r="1"/><path d="M20.2 20.2c2.04-2.03.02-7.36-4.5-11.9-4.54-4.52-9.87-6.54-11.9-4.5-2.04 2.03-.02 7.36 4.5 11.9 4.54 4.52 9.87 6.54 11.9 4.5Z"/><path d="M15.7 15.7c4.52-4.54 6.54-9.87 4.5-11.9-2.03-2.04-7.36-.02-11.9 4.5-4.52 4.54-6.54 9.87-4.5 11.9 2.03 2.04 7.36.02 11.9-4.5Z"/>',
  leaf: '<path d="M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.48 19 2c1 2 2 4.18 2 8 0 5.5-4.78 10-10 10Z"/><path d="M2 21c0-3 1.85-5.36 5.08-6C9.5 14.52 12 13 13 12"/>',
  castle: '<path d="M10 5V3"/><path d="M14 5V3"/><path d="M15 21v-3a3 3 0 0 0-6 0v3"/><path d="M18 3v8"/><path d="M18 5H6"/><path d="M22 11H2"/><path d="M22 9v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9"/><path d="M6 3v8"/>',
  scroll: '<path d="M19 17V5a2 2 0 0 0-2-2H4"/><path d="M8 21h12a2 2 0 0 0 2-2v-1a1 1 0 0 0-1-1H11a1 1 0 0 0-1 1v1a2 2 0 1 1-4 0V5a2 2 0 1 0-4 0v2a1 1 0 0 0 1 1h3"/>',
  shuffle: '<path d="M2 18h1.4c1.3 0 2.5-.6 3.3-1.7l6.1-8.6c.7-1.1 2-1.7 3.3-1.7H22"/><path d="m18 2 4 4-4 4"/><path d="M2 6h1.9c1.5 0 2.9.9 3.6 2.2"/><path d="M22 18h-5.9c-1.3 0-2.6-.7-3.3-1.8l-.5-.8"/><path d="m18 14 4 4-4 4"/>',
  database: '<ellipse cx="12" cy="5" rx="9" ry="3"/><path d="M3 5V19A9 3 0 0 0 21 19V5"/><path d="M3 12A9 3 0 0 0 21 12"/>',
  // икони за проширениот каталог (цртани за проектот)
  search: '<circle cx="11" cy="11" r="7"/><path d="m21 21-5-5"/>',
  medal: '<circle cx="12" cy="15.5" r="5.5"/><path d="M8.5 11 4.5 3h5l2.5 5 2.5-5h5l-4 8"/><path d="m12 13.5.7 1.4 1.5.2-1.1 1.1.3 1.5-1.4-.7-1.4.7.3-1.5-1.1-1.1 1.5-.2z"/>',
  flame: '<path d="M12 22a7 7 0 0 0 7-7c0-4-2.5-6-4-8.5-.6 1.7-1.4 2.6-2.5 3.5C12.5 6.5 11 4 8.5 2c.3 4-3.5 6.5-3.5 13a7 7 0 0 0 7 7z"/><path d="M12 22a3 3 0 0 0 3-3c0-1.7-1.5-2.7-3-4.5-1.5 1.8-3 2.8-3 4.5a3 3 0 0 0 3 3z"/>',
  shield: '<path d="M12 22s8-3.5 8-10V5l-8-3-8 3v7c0 6.5 8 10 8 10z"/><path d="m9 12 2 2 4-4"/>',
  gear: '<circle cx="12" cy="12" r="3.2"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.93 4.93l2.12 2.12M16.95 16.95l2.12 2.12M4.93 19.07l2.12-2.12M16.95 7.05l2.12-2.12"/><circle cx="12" cy="12" r="7"/>',
  mask: '<path d="M4 5c5 1.5 11 1.5 16 0v7c0 5-4 9-8 9s-8-4-8-9z"/><path d="M8 11c.8-.8 2-.8 2.8 0M13.2 11c.8-.8 2-.8 2.8 0M9 15.5c1.8 1.5 4.2 1.5 6 0"/>',
  cpu: '<rect x="5" y="5" width="14" height="14" rx="2.5"/><rect x="9.5" y="9.5" width="5" height="5" rx="1"/><path d="M9 2v3M15 2v3M9 19v3M15 19v3M2 9h3M2 15h3M19 9h3M19 15h3"/>',
  chip: '<rect x="7" y="4" width="10" height="16" rx="2"/><path d="M10.5 4a1.5 1.5 0 0 0 3 0M3 8h4M3 12h4M3 16h4M17 8h4M17 12h4M17 16h4"/>',
  terminal: '<rect x="2" y="4" width="20" height="16" rx="2.5"/><path d="m6 9 3 3-3 3M12 15h5"/>',
  coffee: '<path d="M4 9h13v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z"/><path d="M17 10h1.5a2.5 2.5 0 0 1 0 5H17M8 2.5c-.8 1.2.8 2 0 3.5M12.5 2.5c-.8 1.2.8 2 0 3.5"/>',
  browser: '<rect x="2" y="4" width="20" height="16" rx="2.5"/><path d="M2 9h20M5.5 6.5h.01M8.5 6.5h.01"/>',
  branch: '<circle cx="12" cy="4.5" r="2.5"/><circle cx="5" cy="19.5" r="2.5"/><circle cx="19" cy="19.5" r="2.5"/><path d="M12 7v4M5 17v-2.5A2.5 2.5 0 0 1 7.5 12h9a2.5 2.5 0 0 1 2.5 2.5V17"/>',
  network: '<circle cx="12" cy="12" r="2.5"/><circle cx="4.5" cy="5" r="2"/><circle cx="19.5" cy="5" r="2"/><circle cx="4.5" cy="19" r="2"/><circle cx="19.5" cy="19" r="2"/><path d="m6 6.4 4.2 3.9M18 6.4l-4.2 3.9M6 17.6l4.2-3.9M18 17.6l-4.2-3.9"/>',
  dna: '<path d="M7 2c0 7 10 7 10 13v7M17 2c0 7-10 7-10 13v7M8 5h8M9.5 8.5h5M9.5 15h5M7.5 19h9"/>',
  brain: '<path d="M12 5a3 3 0 0 0-5.8-1A3.5 3.5 0 0 0 4 9.5 3.7 3.7 0 0 0 4.5 16 3.5 3.5 0 0 0 9 20.5a3 3 0 0 0 3-2.5zM12 5a3 3 0 0 1 5.8-1A3.5 3.5 0 0 1 20 9.5a3.7 3.7 0 0 1-.5 6.5 3.5 3.5 0 0 1-4.5 4.5 3 3 0 0 1-3-2.5z"/><path d="M8.5 9.5c1.2 0 2 .6 2 1.8M15.5 9.5c-1.2 0-2 .6-2 1.8M8 15.5c1 0 1.8-.3 2.3-1M16 15.5c-1 0-1.8-.3-2.3-1"/>',
  robot: '<rect x="4" y="8" width="16" height="12" rx="3"/><path d="M12 8V4M9.5 3.5h5M2 13v3M22 13v3M9 13v1.5M15 13v1.5M9.5 17.2h5"/>',
  scale: '<path d="M12 3v18M7 21h10M5 6.5l7-1.5 7 1.5"/><path d="m5 6.5-3 7h6zM19 6.5l-3 7h6zM2 13.5a3 3 0 0 0 6 0M16 13.5a3 3 0 0 0 6 0"/>',
  sigma: '<path d="M18 7V4H6l7 8-7 8h12v-3"/>',
  variable: '<path d="M8 20c-3-2-4.5-5-4.5-8S5 6 8 4M16 4c3 2 4.5 5 4.5 8S19 18 16 20"/><path d="m9.5 9.5 5 5M14.5 9.5l-5 5"/>',
  ruler: '<path d="M3 16.5 16.5 3 21 7.5 7.5 21z"/><path d="m7 12.5 2 2M10 9.5l1.5 1.5M13 6.5l2 2"/>',
  triangle: '<path d="M4 20V4l16 16z"/><path d="M4 16h4v4M14.5 14.5a7 7 0 0 0-1.5 5.5"/>',
  wave: '<path d="M3 3v18h18"/><path d="M5.5 16c3 0 3-10 6-10s3 8 5.5 8c1.7 0 2.3-2 3.5-4"/>',
  dice: '<rect x="3" y="3" width="18" height="18" rx="4"/><path d="M8 8h.01M16 8h.01M12 12h.01M8 16h.01M16 16h.01" stroke-width="2.8"/>',
  magnet: '<path d="M5 3h4v9a3 3 0 0 0 6 0V3h4v9a7 7 0 0 1-14 0zM5 7.5h4M15 7.5h4"/><path d="M4 20l1.5 1.5M20 20l-1.5 1.5"/>',
  thermometer: '<path d="M14 14.5V5a2.5 2.5 0 0 0-5 0v9.5a4.5 4.5 0 1 0 5 0z"/><path d="M11.5 9v8M17.5 5H20M17.5 9H20"/>',
  hexagon: '<path d="M12 2.5 20.2 7.2v9.6L12 21.5l-8.2-4.7V7.2z"/><path d="M12 6.5 16.8 9.2M16.8 14.8 12 17.5M7.2 9.2v5.6"/>',
  heart: '<path d="M12 21C5 15.5 2.5 12.5 2.5 8.5A5 5 0 0 1 12 6.3a5 5 0 0 1 9.5 2.2c0 4-2.5 7-9.5 12.5z"/><path d="M5 12h3.5l1.5-3 2.5 5.5 1.5-2.5h4"/>',
  microscope: '<path d="M6 21h13M9 21a7 7 0 0 0 5-12M9.5 3.5l4-1 2.2 8-4 1zM7 16.5h6M5 21a4 4 0 0 1 2-4.5"/>',
  virus: '<circle cx="12" cy="12" r="5.5"/><path d="M12 6.5V3M12 21v-3.5M6.5 12H3M21 12h-3.5M8.1 8.1 5.6 5.6M18.4 18.4l-2.5-2.5M8.1 15.9l-2.5 2.5M18.4 5.6l-2.5 2.5M10.5 11h.01M13.5 13.5h.01M13.5 10h.01"/>',
  rocket: '<path d="M12 15.5 8.5 12c1-5 4.5-9 12-9.5-.5 7.5-4.5 11-9 13z"/><path d="M8.5 12H4.5l2.5-4h3.5M12 15.5v4l4-2.5v-3.5M5 16c-1.5 1-2 5-2 5s4-.5 5-2"/><circle cx="15" cy="8.5" r="1.5"/>',
  telescope: '<path d="m3 13.5 13-6.5 2 4.5-13.5 5zM16 7l3-1.5 2.5 5.2-3.5.8M12 14l-3.5 7.5M12 14l3.5 7.5M12 14v4"/>',
  planet: '<circle cx="12" cy="12" r="5.5"/><path d="M17 9.5c3-.4 4.7 0 5 .8.6 1.6-3.5 4.2-9 6S2.6 18.2 2 16.7c-.3-.9 1.2-2.3 3.8-3.7"/>',
  paw: '<path d="M12 12c-3 0-5.5 3.2-5.5 5.8 0 1.7 1.2 2.7 2.7 2.7 1 0 1.8-.5 2.8-.5s1.8.5 2.8.5c1.5 0 2.7-1 2.7-2.7C17.5 15.2 15 12 12 12z"/><circle cx="5" cy="11.5" r="1.8"/><circle cx="9" cy="6" r="2"/><circle cx="15" cy="6" r="2"/><circle cx="19" cy="11.5" r="1.8"/>',
  tree: '<path d="M12 22v-8M12 17l3-2.5M12 15.5 9.5 13.5"/><path d="M7.5 17a4.5 4.5 0 0 1-1.5-8.7 6 6 0 0 1 12 0A4.5 4.5 0 0 1 16.5 17H15"/>',
  cloud: '<path d="M7 16a4.5 4.5 0 0 1-.5-9A6 6 0 0 1 18 8a4 4 0 0 1-.5 8z"/><path d="M8.5 19.5 7.5 21.5M12.5 19.5l-1 2M16.5 19.5l-1 2"/>',
  recycle: '<path d="M9.5 5.5 12 2l3.5 5.5M15.5 7.5 11.5 8M18 11l2.7 4.5c.8 1.5-.2 3.5-2 3.5H14M16 16.5 13.5 19l2.5 2.5M10 19H5.3c-1.8 0-2.8-2-2-3.5L7 9M7.5 12.5 7 9l-3.5.7"/>',
  temple: '<path d="M3 21h18M5 21v-4h14v4M6.5 17v-4h11v4M8 13V9.5h8V13M10 9.5V6h4v3.5M12 6V3"/>',
  film: '<rect x="3" y="4" width="18" height="16" rx="2.5"/><path d="M8 4v16M16 4v16M3 9h5M3 15h5M16 9h5M16 15h5M8 12h8"/>',
  tv: '<rect x="2.5" y="7" width="19" height="13" rx="2.5"/><path d="m8 2.5 4 4.5 4-4.5M17.5 11.5h.01M17.5 15h.01M14.5 10.5v6"/>',
  headphones: '<path d="M4 16v-4a8 8 0 0 1 16 0v4"/><rect x="3" y="14" width="4.5" height="7" rx="2"/><rect x="16.5" y="14" width="4.5" height="7" rx="2"/>',
  car: '<path d="M3 17v-4.5L5.5 7A2.5 2.5 0 0 1 7.8 5.5h8.4A2.5 2.5 0 0 1 18.5 7l2.5 5.5V17a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1zM4 11.5h16M5.5 18v2M18.5 18v2M7 14.8h1.5M15.5 14.8H17"/>',
  key: '<circle cx="7.5" cy="15.5" r="4.5"/><path d="M10.8 12.2 20 3M16 7l3 3M13.5 9.5l2 2"/>',
  battery: '<rect x="2" y="7" width="17" height="10" rx="2.5"/><path d="M22 11v2M11 8.5 8 12.3h5l-3 3.7"/>',
  route: '<circle cx="6" cy="19" r="2.5"/><circle cx="18" cy="5" r="2.5"/><path d="M8.5 19H16a3.5 3.5 0 0 0 0-7H8a3.5 3.5 0 0 1 0-7h7.5"/>',
  wrench: '<path d="M17.5 3.2A5 5 0 1 0 20.8 6.5L18.3 9 15 5.7Z"/><path d="M11.6 10 4.2 17.4a1.7 1.7 0 0 0 2.4 2.4L14 12.4"/>',
  windmill: '<circle cx="12" cy="9" r="1.5"/><path d="M12 7.5V2c2.5 1 2.5 4 0 5.5M13.3 9.8l4.8 2.7c-2 1.7-4.6.2-4.8-2.7M10.7 9.8l-4.8 2.7c-.4-2.7 2.2-4.2 4.8-2.7M12 10.5V22M8.5 22h7"/>',
  phone: '<rect x="6.5" y="2" width="11" height="20" rx="2.5"/><path d="M10.5 5h3M12 18.5h.01"/>',
  briefcase: '<rect x="2.5" y="7" width="19" height="13" rx="2.5"/><path d="M8.5 7V5a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v2M2.5 12.5c6 2.5 13 2.5 19 0M12 13v2"/>',
  megaphone: '<path d="M4 10v4a1 1 0 0 0 1 1h3l10 5V4L8 9H5a1 1 0 0 0-1 1zM8 9v6M8 15l1.5 5.5h3L11.5 17M21 10v4"/>',
  wallet: '<path d="M18.5 7.5V5a1.5 1.5 0 0 0-1.5-1.5H5.5a2.5 2.5 0 0 0 0 5H19A1.5 1.5 0 0 1 20.5 10v8.5A1.5 1.5 0 0 1 19 20H5.5A2.5 2.5 0 0 1 3 17.5V6M20.5 12H17a2.2 2.2 0 0 0 0 4.4h3.5"/>',
  speech: '<path d="M14 3H5a2.5 2.5 0 0 0-2.5 2.5V12A2.5 2.5 0 0 0 5 14.5V18l3.5-3.5H9M12 9h7a2.5 2.5 0 0 1 2.5 2.5V16a2.5 2.5 0 0 1-2.5 2.5V22l-3.5-3.5H12A2.5 2.5 0 0 1 9.5 16v-4.5A2.5 2.5 0 0 1 12 9zM13 13.7h5"/>',
  pen: '<path d="M4 20l1-4.5L16.5 4a2.1 2.1 0 0 1 3 0l.5.5a2.1 2.1 0 0 1 0 3L8.5 19zM14.5 6l3.5 3.5M13 20h7"/>',
  puzzle: '<path d="M4 8h4.5a2.2 2.2 0 1 1 4 0H17v4.5a2.2 2.2 0 1 1 0 4V21H4v-4.5a2.2 2.2 0 1 0 0-4z"/>',
  shapes: '<path d="M12 3l4.5 7.5h-9z"/><rect x="3.5" y="14" width="7" height="7" rx="1.5"/><circle cx="17" cy="17.5" r="3.7"/>'
};

/** Враќа SVG елемент за иконата со даденото име. */
function icon(name, { size = 20, cls = '', stroke = 2 } = {}) {
  const span = document.createElement('span');
  span.className = 'ic' + (cls ? ' ' + cls : '');
  span.setAttribute('aria-hidden', 'true');
  span.innerHTML = '<svg xmlns="http://www.w3.org/2000/svg" width="' + size + '" height="' + size
    + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="' + stroke
    + '" stroke-linecap="round" stroke-linejoin="round">' + (ICONS[name] || ICONS.help) + '</svg>';
  return span;
}

/** Знакот на Знајко: стилизиран був во заоблен квадрат. */
function logoMark(size = 34) {
  const span = document.createElement('span');
  span.className = 'logo-mark';
  span.setAttribute('aria-hidden', 'true');
  span.innerHTML = '<svg width="' + size + '" height="' + size + '" viewBox="0 0 40 40" xmlns="http://www.w3.org/2000/svg">'
    + '<rect width="40" height="40" rx="11" fill="#5b4cf0"/>'
    + '<path d="M9 13.5 13 9l3.2 3.4A10 10 0 0 1 20 11.8c1.35 0 2.62.24 3.8.6L27 9l4 4.5v8.2C31 28 26.1 32 20 32S9 28 9 21.7z" fill="#fff"/>'
    + '<circle cx="15.6" cy="19.6" r="3.6" fill="#1b2559"/><circle cx="24.4" cy="19.6" r="3.6" fill="#1b2559"/>'
    + '<circle cx="16.6" cy="18.6" r="1.1" fill="#fff"/><circle cx="25.4" cy="18.6" r="1.1" fill="#fff"/>'
    + '<path d="M18.4 24h3.2L20 26.6z" fill="#f5a524"/></svg>';
  return span;
}
