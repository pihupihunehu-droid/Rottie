//! Lottie JSON exporter. Only the supported subset is written;
//! unsupported effects are reported so the UI can offer raster baking.

use crate::model::{LayerKind, Project};
use serde_json::{json, Value};

impl LayerKind {
    pub fn lottie_ty(self) -> u8 {
        match self {
            Self::Precomp => 0,
            Self::Solid => 1,
            Self::Image => 2,
            Self::Null => 3,
            Self::Shape => 4,
            Self::Text => 5,
        }
    }
}

fn opacity_json(_project: &Project, layer: &crate::model::Layer) -> Value {
    use crate::model::KeyframeKind;

    let kfs = &layer.opacity.keyframes;
    if kfs.len() <= 1 {
        return json!({ "a": 0, "k": kfs.first().map(|k| k.s).unwrap_or(100.0) });
    }

    let mut out = Vec::with_capacity(kfs.len());
    for (i, k) in kfs.iter().enumerate() {
        let mut obj = json!({ "t": k.t, "s": [k.s] });
        if i + 1 < kfs.len() {
            // Lottie's ease between A and B = A.o + B.i.
            let next = &kfs[i + 1];
            obj["o"] = json!({ "x": [k.handles[0]], "y": [k.handles[1]] });
            obj["i"] = json!({ "x": [next.handles[2]], "y": [next.handles[3]] });
            if k.kind == KeyframeKind::Hold || !k.connected_right {
                obj["h"] = json!(1);
            }
        }
        out.push(obj);
    }
    json!({ "a": 1, "k": out })
}

fn gaussian_blur_effect(radius: f32) -> Value {
    json!([{
        "ty": 29,
        "nm": "Gaussian Blur",
        "mn": "ADBE Gaussian Blur 2",
        "en": 1,
        "np": 3,
        "ef": [
            { "ty": 0, "nm": "Blurriness", "v": { "a": 0, "k": radius } },
            { "ty": 7, "nm": "Blur Dimensions", "v": { "a": 0, "k": 1 } },
            { "ty": 7, "nm": "Repeat Edge Pixels", "v": { "a": 0, "k": 0 } }
        ]
    }])
}

pub fn export(project: &Project) -> Value {
    let layers: Vec<Value> = project
        .layers
        .iter()
        .map(|l| {
            let mut layer = json!({
                "ddd": 0,
                "ind": l.id,
                "ty": l.kind.lottie_ty(),
                "nm": l.name,
                "sr": 1,
                "ks": {
                    "o": opacity_json(project, l),
                    "r": { "a": 0, "k": 0 },
                    "p": { "a": 0, "k": [0, 0, 0] },
                    "a": { "a": 0, "k": [0, 0, 0] },
                    "s": { "a": 0, "k": [100, 100, 100] }
                },
                "ao": 0,
                "ip": 0,
                "op": project.frames,
                "st": 0,
                "bm": 0
            });

            if let Some(blur) = &l.blur {
                if blur.lottie_compatible() {
                    layer["ef"] = gaussian_blur_effect(blur.radius);
                }
            }
            layer
        })
        .collect();

    json!({
        "v": "5.9.6",
        "fr": project.fps,
        "ip": 0,
        "op": project.frames,
        "w": project.width,
        "h": project.height,
        "nm": project.name,
        "ddd": 0,
        "assets": [],
        "layers": layers,
        "markers": []
    })
}

pub fn export_string(project: &Project) -> String {
    serde_json::to_string_pretty(&export(project)).unwrap_or_else(|e| format!("{{\"error\":\"{e}\"}}"))
}

/// Messages for the export compatibility panel.
pub fn compatibility_report(project: &Project) -> Vec<String> {
    let mut out = vec![
        "Gaussian blur -> Lottie ef ty 29 (renderer-dependent look)".to_string(),
    ];
    for layer in &project.layers {
        if let Some(blur) = &layer.blur {
            if !blur.lottie_compatible() {
                out.push(format!(
                    "{}: {:?} blur has no portable Lottie effect — bake to raster or use MP4/GIF",
                    layer.name, blur.kind
                ));
            }
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn demo_exports_valid_structure() {
        let p = Project::demo();
        let doc = export(&p);
        assert_eq!(doc["fr"], 30);
        assert_eq!(doc["layers"].as_array().unwrap().len(), 2);
        let first = &doc["layers"][0];
        assert_eq!(first["ty"], 4);
        assert_eq!(first["ef"][0]["ty"], 29);
        assert_eq!(first["ks"]["o"]["k"][0]["s"][0], 0.0);
    }
}
