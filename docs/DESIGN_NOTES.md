# Design notes — from the three reference repos

Read-only inspiration, no code copied verbatim. Clones live in `.references/` (gitignored).

## 1. react-timeline-editor → timeline UI

Useful patterns:
- **Data model**: `TimelineRow` (track) → `TimelineAction` (clip with `start`/`end`). No keyframe model here.
- **Pure time↔pixel layer**: `parserTimeToPixel`, `parserPixelToTime`, `parserTimeToTransform`, `parserTransformToTime`. Rottie: `rust/rottie-core/src/timeline.rs`.
- **Clip gesture lifecycle**: `onDragStart → onDrag(veto via return false) → onDragEnd`, plus commit/rollback in `commit_action_change.ts`. Drag/scrub priority: never let a playhead drag feed back into the engine time.
- **Snap model**: grid step = `scaleWidth / scaleSplitCount`, adsorption distance, assist positions from other clip edges + playhead (`use_drag_line.ts`). Rottie: `snap_px`, `snap_to_assist`, `assist_positions`.
- **Component split**: `Timeline` / `TimeRuler` / `TrackLanes` / `ClipBlock` / `Playhead` / overlays. Compose mapping: orchestrator + `TimelineCard` + clip rows + playhead line.
- **Pitfall**: DOM-based `RowDnd` mixes imperative `style.left` with React state. In Compose keep a single state source and derive layout.

## 2. theatre → keyframes, easing, undo

Useful patterns:
- `BasicKeyframe { id, value, position, handles: [x1,y1,x2,y2], connectedRight, type: bezier|hold }`. Rottie: `Keyframe<T>` with `id`, `handles`, `connected_right`, `kind`.
- Easing is a **pure normalized time warp** (`UnitBezier.solveSimple`), value interpolation is per property type. Rottie: `Bezier::from_handles` + `lerp`, X clamped `[0,1]`, Y unbounded (overshoot allowed).
- Tracks use opaque IDs; property path → track ID mapping avoids renaming pain. Next step for `.ldproj`.
- Serialization: explicit `definitionVersion` + validator; keep runtime independent of the export format. Rottie: `.ldproj` (serde) vs `lottie::export`.
- Dope sheet: diamonds for bezier, squares for hold, connectors only when `connectedRight`; marquee selection; click-without-drag opens value editor.
- Undo/redo: `transaction` for discrete actions; `tempTransaction` recaptured on every drag move and committed once on release. Rottie: `history::History` + `history::Scrub`.
- State split: historic (undoable) / ahistoric (zoom, scroll, selection) / ephemeral (drag preview). Keep zoom/selection out of undo history.

## 3. fabric.js → shapes and transforms

Useful patterns:
- Store transforms as **scalars** (`left/top/scaleX/scaleY/skewX/skewY/angle/flipX/flipY/originX/originY`), derive and cache a 2×3 matrix — never serialize a raw matrix. Rottie: `shapes::Transform` + `compose_matrix`.
- Z-order = ordered child ID vector; `insertAt`, `bringToFront`, `sendToBack`, `moveObjectTo`. Rottie: `shapes::{bring_to_front, send_to_back, move_to}`.
- Selection: two coordinate sets — absolute object coords for hit tests, viewport coords for handles; handles in normalized slots `tl/tr/bl/br/ml/mr/mt/mb/mtr`; hit-test handles before object bodies.
- Round-trip: plain structs with `type` tag + `version`, recursive serialization, registry from `type` → constructor.
- Fabric core has **no undo/redo** — emit `before:transform` / `object:modified` events and snapshot into a command stack (Rottie uses `History`).

## Current Rottie mapping

| Reference concept | Rottie implementation |
|---|---|
| time↔px, grid snap, assist lines | `timeline.rs` |
| clips / tracks | `timeline::{Clip, Track}`, `demo_tracks()` |
| keyframes + handles + hold | `model::{Keyframe, KeyframeKind}` |
| bezier easing / overshoot | `easing::Bezier::from_handles` |
| undo/redo + drag scratch | `history::{History, Scrub}` |
| transforms + z-order | `shapes.rs` |
| dope-sheet UI | `MainActivity.TimelineCard` (clips, diamonds, playhead) |
| Lottie `ef` ty 29 Gaussian | `lottie.rs` |
