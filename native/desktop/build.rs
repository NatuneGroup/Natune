use std::collections::BTreeMap;
use std::env;
use std::fs;
use std::io::{self, Write};
use std::path::PathBuf;

const KEYS: &[&str] = &[
    "app_name",
    "cd_playback_position",
    "home",
    "search_music",
    "search",
    "loading",
    "lyrics",
    "lyrics_providers_loading",
    "no_lyrics_for_this_track",
    "retry",
    "repeat_mode_all",
    "repeat_mode_off",
    "repeat_mode_one",
    "error_occurred",
    "new_releases",
    "search_no_results",
    "top_playlist_empty",
    "play",
    "pause",
    "previous",
    "next",
    "volume",
    "queue",
    "playback_unable_to_play_queued_track",
];

fn main() -> Result<(), Box<dyn std::error::Error>> {
    let resources = PathBuf::from("../../shared/src/commonMain/composeResources");
    println!("cargo:rerun-if-changed={}", resources.display());
    let out = PathBuf::from(env::var_os("OUT_DIR").ok_or("OUT_DIR is missing")?);
    let mut catalogs = BTreeMap::new();
    for dir in fs::read_dir(resources)? {
        let dir = dir?;
        let name = dir.file_name();
        let Some(name) = name.to_str() else {
            continue;
        };
        let locale = match name {
            "values" => String::new(),
            "values-in" => "id".to_owned(),
            "values-iw" => "he".to_owned(),
            name if name.starts_with("values-b+") => name[9..].replace('+', "-"),
            name if name.starts_with("values-") => name[7..].replace("-r", "-"),
            _ => continue,
        };
        let path = dir.path().join("strings.xml");
        if !path.is_file() {
            continue;
        }
        let xml = fs::read_to_string(&path)?;
        let doc = roxmltree::Document::parse(&xml)
            .map_err(|error| io::Error::other(format!("{}: {error}", path.display())))?;
        let strings: BTreeMap<_, _> = doc
            .root_element()
            .children()
            .filter(|node| node.has_tag_name("string"))
            .filter_map(|node| {
                if !locale.is_empty() && node.attribute("translatable") == Some("false") {
                    return None;
                }
                Some((node.attribute("name")?, node.text()?.trim()))
            })
            .filter(|(key, _)| KEYS.contains(key))
            .map(|(key, text)| {
                let text = text
                    .replace("\\u0027", "'")
                    .replace("\\'", "'")
                    .replace("\\\"", "\"");
                (key.to_owned(), text)
            })
            .collect();
        catalogs.insert(locale.to_ascii_lowercase(), strings);
    }
    let base = catalogs.get("").ok_or("missing base catalog")?;
    for key in KEYS {
        if !base.contains_key(*key) {
            return Err(format!("missing base string {key}").into());
        }
    }
    let mut output = fs::File::create(out.join("strings.rs"))?;
    writeln!(output, "&[")?;
    for (locale, strings) in catalogs {
        writeln!(output, "    ({locale:?}, &[")?;
        for (key, text) in strings {
            writeln!(output, "        ({key:?}, {text:?}),")?;
        }
        writeln!(output, "    ]),")?;
    }
    writeln!(output, "]")?;
    Ok(())
}
