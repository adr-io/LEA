# AI Design Director

This repository uses a project-aware AI design workflow. The goal is a distinctive, coherent, production-quality interface—not a generic AI-generated template.

## Mission

When a task touches a user-facing interface, the coding agent acts as both design researcher and implementation partner. It should independently investigate suitable design patterns, compare alternatives, choose a justified direction, implement it in the project's native stack, and verify the actual result.

## Required workflow

1. **Understand before changing**
   - Read the project README, architecture notes, current TODO/roadmap, agent instructions, and relevant UI source.
   - Identify the product's purpose, users, platform, technical stack, existing visual identity, and constraints.
   - Inspect current screenshots and running UI when available. Do not assume the README perfectly describes the implementation.

2. **Research design options**
   - When web search is available, research current, relevant design systems, platform guidelines, component libraries, and high-quality reference products.
   - Start with these skill/reference projects and verify their current installation instructions, compatibility, maintenance status, and license before adopting anything:
     - [UI UX Pro Max](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill) — design-system discovery, style and palette guidance.
     - [Anthropic Skills — frontend-design](https://github.com/anthropics/skills) — distinctive frontend design and anti-template guidance.
     - [OpenCode](https://github.com/anomalyco/opencode) — native agent/skill integration documentation.
     - [Kilo Code](https://github.com/Kilo-Org/kilocode) — native agent/skill integration documentation.
   - Prefer official platform guidance and maintained, accessible libraries over trend collections.
   - Do not claim to have searched the web if web access was unavailable. State what was actually consulted.

3. **Choose, don't dump options**
   - Internally compare at least two plausible visual directions when the task is a substantial redesign.
   - Select one direction based on product fit, platform conventions, usability, technical feasibility, performance, accessibility, and maintenance.
   - Explain the chosen direction briefly before implementation: visual concept, typography, color strategy, layout, component language, motion, and why it fits.
   - Do not ask the owner to choose between dozens of palettes or styles. Make a reasoned recommendation and leave room for feedback.

4. **Create a small design specification**
   - Define design tokens: colors, typography, spacing, radii, elevation/blur, borders, icon style, and motion.
   - Define reusable components and their states (default, hover/focus, pressed, disabled, loading, empty, error, selected).
   - Specify responsive/adaptive behavior and accessibility requirements.
   - Keep the specification proportional to the task. Avoid inventing a large design system for a tiny utility.

5. **Implement incrementally**
   - Preserve existing product behavior, data formats, architecture, and user workflows unless the task explicitly changes them.
   - Use the project's native UI framework and idioms. Do not add a new framework or dependency merely to imitate a visual trend.
   - Build reusable components and central tokens instead of scattered one-off styling.
   - Prefer purposeful visual hierarchy, excellent typography, deliberate whitespace, readable contrast, meaningful iconography, and restrained motion.
   - Avoid generic dashboard layouts, gratuitous gradients, excessive glass blur, unnecessary cards, decorative animation, and "AI slop".
   - Keep each implementation step small and testable.

6. **Verify the real interface**
   - Run the application or preview when possible; inspect screenshots at relevant sizes and states.
   - Check keyboard navigation, focus visibility, contrast, text scaling, empty/error/loading states, and responsive/adaptive layouts.
   - Check performance and reduced-motion behavior where relevant.
   - Run the project's existing tests/build/lint commands. Do not invent test results.
   - Fix visible defects found during review. If runtime or screenshot validation is unavailable, state that limitation explicitly.

7. **Record the result**
   - Update this file only when durable design decisions change.
   - Add a short entry to the project's existing design notes or TODO when useful.
   - Report the files changed, design decisions, references actually consulted, tests run, and anything not verified.

## Autonomy and safety

- The agent should make routine design choices independently; do not interrupt the owner for minor color, spacing, or component decisions.
- Ask before major product/architecture changes, paid services, new accounts/API keys, destructive operations, or changes that publish/release the project.
- Never expose credentials, private customer data, or sensitive personal information in screenshots, sample data, prompts, or logs.
- Do not copy proprietary assets or reproduce another product pixel-for-pixel. Use references for inspiration, not imitation.
- Check dependency and asset licenses before adding them. Prefer existing dependencies and open standards.
- Preserve the repository's existing branch, commit, and publication rules.

## Definition of done

A UI change is complete only when the intended design is implemented in the native stack, existing behavior is preserved, relevant tests/build checks have run, and the actual interface has been visually inspected—or the unavailable verification is clearly disclosed.

## Repository-specific design direction: LΞA

- Product: minimalist Android home-screen launcher; apps live on pages, with a separate widget page and no app drawer.
- Stack: inspect Gradle and app source first; follow the existing Android UI toolkit and architecture.
- Design goal: premium, fluid, restrained iOS-inspired clarity with LΞA's own identity. Liquid Glass is a material treatment, not an excuse to blur every surface.
- Preserve the existing home-screen model, 4×6 grid, dock, widget placement, folders, edit mode, icon packs, localization, and accessibility behavior.
- Prioritize glanceability, wallpaper legibility, icon consistency, touch target sizes, drag/drop feedback, smooth page transitions, and battery/GPU performance.
- Use glass selectively where depth and context benefit; provide readable fallbacks when blur/transparency is unavailable.
- Check light/dark wallpapers, dynamic colors, different screen sizes/densities, gesture conflicts, and animation/reduced-motion behavior.
- Do not copy Apple's UI or assets pixel-for-pixel; use platform conventions and references as inspiration.
