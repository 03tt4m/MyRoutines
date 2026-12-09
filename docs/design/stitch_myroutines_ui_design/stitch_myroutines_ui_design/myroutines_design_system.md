---
name: "MyRoutines — Cruscotto"
description: "Sobrio, denso e privo di ombre: un sistema tonale a sfondo quasi nero con accento Menta per la produttività personale quotidiana su Windows e Android."
---

## Overview

MyRoutines adotta un'estetica **Minimalista e Tecnica** pensata per la produttività personale quotidiana: grafica sobria, densa e priva di distrazioni decorative. Niente emoji, niente illustrazioni, niente ombre portate: la gerarchia nasce dal contrasto netto tra sfondi neutri stratificati e un solo colore principale scelto dall'utente.

Su Windows ("Cruscotto") l'interfaccia supporta sia il **tema chiaro** (`#F3F5F8` con schede bianche) sia il **tema scuro AMOLED** (sfondo della pagina nero puro `#000000` con schede grigie a contrasto), titoli geometrici e una griglia a due colonne per leggere la giornata a colpo d'occhio.

## Colors

La tavolozza separa in modo rigoroso i **neutri di superficie**, l'**unico colore principale** (Menta di serie su Windows, per azione primaria, voce attiva del menu, interruttori e link — mai su titoli o cifre) e i **colori di significato** (positivo, negativo/in ritardo, informativo, avviso), che restano invariati rispetto al tema scelto.

- **Negativo su Windows:** usa l'arancio (`#FFAA6B` su scuro) per distinguere i ritardi dal rosso riservato agli errori veri.
- **Etichette e grafici:** usano una tavolozza fissa condivisa tra elenchi, tag, progetti e grafici.

```yaml
colors:
  label-blue: "#3B82F6"
  label-emerald: "#10B981"
  label-amber: "#F59E0B"
  label-coral: "#EF4444"
  label-pink: "#EC4899"
  label-cyan: "#06B6D4"
  label-teal: "#14B8A6"
  label-slate: "#64748B"
  light:
    primary: "#006C49"
    on-primary: "#FFFFFF"
    primary-container: "#D2F7E5"
    on-primary-container: "#003824"
    background: "#F3F5F8"
    on-background: "#121417"
    surface: "#F3F5F8"
    surface-container-low: "#FFFFFF"
    surface-container: "#F8F9FB"
    surface-container-high: "#EDEFF3"
    surface-container-highest: "#E6E9EE"
    on-surface: "#121417"
    on-surface-variant: "#4A5260"
    outline: "#7A828E"
    outline-variant: "#D5D9DF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    positive: "#127A55"
    negative: "#B4441B"
    info: "#4F6B8F"
    warning: "#8A5E00"
  dark:
    primary: "#7BE0B0"
    on-primary: "#003824"
    primary-container: "#16382B"
    on-primary-container: "#7BE0B0"
    background: "#000000"
    on-background: "#E8EAED"
    surface: "#000000"
    surface-container-low: "#171B22"
    surface-container: "#1C222B"
    surface-container-high: "#222832"
    surface-container-highest: "#252C36"
    on-surface: "#E8EAED"
    on-surface-variant: "#9AA3AE"
    outline: "#707B88"
    outline-variant: "#2A313C"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    positive: "#7BE0B0"
    negative: "#FFAA6B"
    info: "#9AB0CC"
    warning: "#FFD36B"
```

## Typography

I titoli di pagina e le cifre in evidenza usano **Space Grotesk** in grassetto con spaziatura leggermente stretta per dare carattere tecnico al Cruscotto. Il testo funzionale, le righe di elenco e i controlli usano **Commissioner** per garantire leggibilità immediata anche a densità compatta. Scorciatoie da tastiera e codici usano **Space Mono**. Tutte le cifre (orari, contatori, durate) usano `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Space Grotesk"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Space Grotesk"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.3px
  headline-lg:
    fontFamily: "Space Grotesk"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.3px
  headline-md:
    fontFamily: "Space Grotesk"
    fontSize: 22px
    fontWeight: 700
    lineHeight: 28px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Space Grotesk"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Commissioner"
    fontSize: 15px
    fontWeight: 600
    lineHeight: 21px
    letterSpacing: 0px
  title-sm:
    fontFamily: "Commissioner"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  body-lg:
    fontFamily: "Commissioner"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Commissioner"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Commissioner"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Commissioner"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0px
  label-md:
    fontFamily: "Commissioner"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Commissioner"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-sm:
    fontFamily: "Space Mono"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Su Windows (da 1000px in su) il Cruscotto affianca alla barra laterale fissa (`232px` larga, `72px` compatta sotto i `1200px`) un'area principale a due colonne: colonna sinistra fino a `720px` per il flusso primario (Inbox, Attività) e colonna destra fino a `460px` per i blocchi contestuali (Eventi, Routine, Obiettivi). Sotto i `1000px` tutto confluisce in una colonna singola. Margini laterali `28px` su desktop, `16px` su mobile; spazio tra schede `12px`, tra sezioni `24px`, padding interno delle schede `16px`.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 28px
```

## Elevation & Depth

**Nessuna ombra.** La profondità è espressa esclusivamente tramite **strati tonali** (`surface` → `surface-container-low` per le schede → `surface-container` per barra laterale e pannelli secondari → `surface-container-high` per hover e selezione) e divisori sottili da `1px` in `outline-variant`.

## Shapes

Angoli arrotondati calibrati per ruolo: `6px` per chip e piccoli badge, `10px` per campi di testo e pulsanti, `14px` per le schede di primo livello, `18px` per riquadri grandi e fogli, `28px` per i dialog modali. Le voci della barra laterale hanno spigoli vivi o arrotondamento minimo per distinguersi dai pulsanti d'azione.

```yaml
rounded:
  xs: 6px
  sm: 10px
  DEFAULT: 14px
  md: 14px
  lg: 18px
  xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Le transizioni sono rapide e asciutte: il cambio di stato su righe e pulsanti avviene in `100ms`, l'apertura o chiusura della barra laterale compatta in `250ms`. Con movimento ridotto attivo, gli elementi saltano direttamente alla posizione finale senza animazioni.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 250ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tono di voce:** diretto, concreto, rassicurante e privo di fronzoli ("Tutto sincronizzato", "Nessun appunto", "N in ritardo").
- **Maiuscole all'italiana:** solo la prima parola di titoli, pulsanti ed etichette è maiuscola ("Annota al volo", "Sposta a oggi", "Nuova attività", "Da fare oggi").
- **Un solo pulsante pieno per pagina:** l'azione principale della barra o della vista usa il riempimento pieno; le azioni secondarie sono contornate o solo testo.
- **Stati vuoti:** una sola frase in colore secondario, senza illustrazioni né icone decorative.
- **Numeri e orari:** formato 24 ore (`15:00`), date brevi italiane (`15/12` o `oggi`, `domani`), cifre tabellari.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **List** → `@components/list.html` — `list-single`, `list-two-line`, `list-leading-icon`, `list-trailing-action`, `list-interactive`, `list-interactive-2`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
