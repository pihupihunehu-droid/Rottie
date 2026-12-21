//! Pure timeline math + clip/track model.
//! Inspired by react-timeline-editor's `utils/deal_data.ts` and `RowDnd`
//! (time<->pixel, grid snap, assist positions), ported to a Rust core.

use crate::model::Project;
use serde::{Deserialize, Serialize};
use serde_json::json;

#[derive(Clone, Copy, Debug, Serialize, Deserialize)]
pub struct TimelineLayout {
    /// Time units represented by one major tick (frames when scale = 1).
    pub scale: f32,
    /// Pixels per major tick.
    pub scale_width: f32,
    /// Minor subdivisions inside a major tick.
    pub split_count: u32,
    /// Pixel offset of time zero.
    pub start_left: f32,
}

impl Default for TimelineLayout {
    fn default() -> Self {
        Self { scale: 1.0, scale_width: 80.0, split_count: 5, start_left: 0.0 }
    }
}

impl TimelineLayout {
    pub fn grid_step_px(&self) -> f32 {
        self.scale_width / self.split_count.max(1) as f32
    }

    pub fn grid_step_time(&self) -> f32 {
        self.grid_step_px() / self.scale_width * self.scale
    }
}

pub fn time_to_px(time: f32, layout: &TimelineLayout) -> f32 {
    layout.start_left + (time / layout.scale) * layout.scale_width
}

pub fn px_to_time(px: f32, layout: &TimelineLayout) -> f32 {
    (px - layout.start_left) / layout.scale_width * layout.scale
}

pub fn range_to_rect(start: f32, end: f32, layout: &TimelineLayout) -> (f32, f32) {
    let left = time_to_px(start, layout);
    let right = time_to_px(end, layout);
    (left, (right - left).max(0.0))
}

pub fn rect_to_range(left: f32, width: f32, layout: &TimelineLayout) -> (f32, f32) {
    (px_to_time(left, layout), px_to_time(left + width, layout))
}

/// Snap a pixel position to the nearest subdivision grid line.
pub fn snap_px(px: f32, layout: &TimelineLayout) -> f32 {
    let step = layout.grid_step_px();
    let origin = layout.start_left;
    origin + ((px - origin) / step).round() * step
}

/// Snap to one of the assist positions (other clips / playhead) when close enough.
pub fn snap_to_assist(px: f32, assists: &[f32], threshold_px: f32) -> Option<f32> {
    assists
        .iter()
        .copied()
        .filter_map(|a| {
            let d = (a - px).abs();
            (d <= threshold_px).then_some((d, a))
        })
        .min_by(|x, y| x.0.partial_cmp(&y.0).unwrap_or(std::cmp::Ordering::Equal))
        .map(|(_, a)| a)
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct Clip {
    pub id: u32,
    pub layer_id: u32,
    pub start: f32,
    pub end: f32,
    pub label: String,
    #[serde(default)]
    pub locked: bool,
}

impl Clip {
    pub fn duration(&self) -> f32 {
        (self.end - self.start).max(0.0)
    }
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct Track {
    pub id: u32,
    pub name: String,
    pub clips: Vec<Clip>,
    #[serde(default = "default_track_height")]
    pub height: f32,
}

fn default_track_height() -> f32 {
    48.0
}

/// Pixel positions of all clip edges + playhead, used as snap assists.
pub fn assist_positions(tracks: &[Track], playhead: f32, layout: &TimelineLayout) -> Vec<f32> {
    let mut out: Vec<f32> = tracks
        .iter()
        .flat_map(|t| t.clips.iter())
        .flat_map(|c| [time_to_px(c.start, layout), time_to_px(c.end, layout)])
        .collect();
    out.push(time_to_px(playhead, layout));
    out.sort_by(|a, b| a.partial_cmp(b).unwrap_or(std::cmp::Ordering::Equal));
    out.dedup_by(|a, b| (*a - *b).abs() < 0.5);
    out
}

/// Demo tracks for the dope-sheet UI (one row per layer).
pub fn demo_tracks(project: &Project) -> Vec<Track> {
    project
        .layers
        .iter()
        .map(|l| Track {
            id: l.id,
            name: l.name.clone(),
            height: 48.0,
            clips: vec![Clip {
                id: l.id,
                layer_id: l.id,
                start: 0.0,
                end: project.frames as f32,
                label: format!("{} track", l.kind.name()),
                locked: false,
            }],
        })
        .collect()
}

impl crate::model::LayerKind {
    pub fn name(self) -> &'static str {
        match self {
            Self::Shape => "shape",
            Self::Solid => "solid",
            Self::Image => "image",
            Self::Text => "text",
            Self::Null => "null",
            Self::Precomp => "precomp",
        }
    }
}

/// Full dope-sheet payload for Kotlin: layout, tracks, snap assists,
/// keyframe points (diamonds/squares) and current playhead.
pub fn timeline_json(project: &Project, playhead: f32, layout: &TimelineLayout) -> serde_json::Value {
    let tracks = demo_tracks(project);
    let keyframes: Vec<_> = project
        .layers
        .iter()
        .map(|l| {
            let points: Vec<_> = l
                .opacity
                .keyframes
                .iter()
                .map(|k| {
                    json!({
                        "id": k.id,
                        "t": k.t,
                        "v": k.s,
                        "kind": format!("{:?}", k.kind),
                        "connected": k.connected_right
                    })
                })
                .collect();
            json!({ "layer": l.id, "name": l.name, "points": points })
        })
        .collect();

    json!({
        "layout": layout,
        "playhead": playhead,
        "tracks": tracks,
        "assists": assist_positions(&tracks, playhead, layout),
        "keyframes": keyframes
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn time_px_round_trip() {
        let l = TimelineLayout::default();
        for t in [0.0, 1.0, 12.5, 90.0] {
            assert!((px_to_time(time_to_px(t, &l), &l) - t).abs() < 1e-5);
        }
    }

    #[test]
    fn range_rect_round_trip() {
        let l = TimelineLayout::default();
        let (left, width) = range_to_rect(10.0, 25.0, &l);
        let (start, end) = rect_to_range(left, width, &l);
        assert!((start - 10.0).abs() < 1e-5);
        assert!((end - 25.0).abs() < 1e-5);
    }

    #[test]
    fn grid_snap_lands_on_subdivision() {
        let l = TimelineLayout::default(); // step = 16px = 0.2 time units
        let snapped = snap_px(23.0, &l);
        let steps = (snapped - l.start_left) / l.grid_step_px();
        assert!((steps - steps.round()).abs() < 1e-5);
        assert!((snapped - 16.0).abs() < 1e-5);
    }

    #[test]
    fn assist_snap_prefers_closest_edge() {
        let assists = [100.0, 132.0];
        assert_eq!(snap_to_assist(129.0, &assists, 8.0), Some(132.0));
        assert_eq!(snap_to_assist(120.0, &assists, 8.0), None);
    }

    #[test]
    fn assists_include_clip_edges_and_playhead() {
        let l = TimelineLayout::default();
        let tracks = vec![Track {
            id: 1,
            name: "Circle".into(),
            height: 48.0,
            clips: vec![Clip {
                id: 1,
                layer_id: 1,
                start: 0.0,
                end: 30.0,
                label: "fade".into(),
                locked: false,
            }],
        }];
        let a = assist_positions(&tracks, 15.0, &l);
        assert!(a.contains(&0.0));      // clip start
        assert!(a.contains(&2400.0));   // clip end (30 * 80px)
        assert!(a.contains(&1200.0));   // playhead (15 * 80px)
    }
}
