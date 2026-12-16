# Instructions for AI coding agents

- Read `README.md`, `TODO.md`, and relevant Gradle/app source before changing behavior.
- Preserve launcher behavior and existing design decisions unless the task explicitly changes them.
- Use the existing Android UI toolkit and patterns; do not add dependencies without justification.
- Follow `AI_DESIGN_DIRECTOR.md` for every user-interface task.
## Repository-specific design direction: LΞA

- Product: minimalist Android home-screen launcher; apps live on pages, with a separate widget page and no app drawer.
- Stack: inspect Gradle and app source first; follow the existing Android UI toolkit and architecture.
- Design goal: premium, fluid, restrained iOS-inspired clarity with LΞA's own identity. Liquid Glass is a material treatment, not an excuse to blur every surface.
- Preserve the existing home-screen model, 4×6 grid, dock, widget placement, folders, edit mode, icon packs, localization, and accessibility behavior.
- Prioritize glanceability, wallpaper legibility, icon consistency, touch target sizes, drag/drop feedback, smooth page transitions, and battery/GPU performance.
- Use glass selectively where depth and context benefit; provide readable fallbacks when blur/transparency is unavailable.
- Check light/dark wallpapers, dynamic colors, different screen sizes/densities, gesture conflicts, and animation/reduced-motion behavior.
- Do not copy Apple's UI or assets pixel-for-pixel; use platform conventions and references as inspiration.
