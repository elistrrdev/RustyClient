use std::io::Read;
use std::path::{Path, PathBuf};

use serde::Serialize;
use serde_json::Value;

use crate::paths;

#[derive(Clone, Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct ModInfo {
    pub file: String,
    pub name: String,
    pub version: String,
    pub description: String,
    pub enabled: bool,
    pub size: u64,
    pub icon: bool,
    pub managed: bool,
}

fn base_name(file: &str) -> &str {
    file.strip_suffix(".disabled").unwrap_or(file)
}

fn valid_file(file: &str) -> bool {
    !file.is_empty()
        && !file.contains(['/', '\\', ':'])
        && !file.contains("..")
        && base_name(file).to_ascii_lowercase().ends_with(".jar")
}

pub fn safe_file_name(file: &str) -> bool {
    valid_file(file)
}

struct ModMetadata {
    id: Option<String>,
    name: Option<String>,
    version: Option<String>,
    description: Option<String>,
    icon: Option<String>,
}

pub fn mod_id(path: &Path) -> Option<String> {
    read_metadata(path)?.id
}

fn read_json_entry(archive: &mut zip::ZipArchive<std::fs::File>, name: &str) -> Option<Value> {
    let mut entry = archive.by_name(name).ok()?;
    let mut text = String::new();
    entry.read_to_string(&mut text).ok()?;
    let cleaned: String = text.chars().map(|c| if c == '\n' || c == '\r' || c == '\t' { ' ' } else { c }).collect();
    serde_json::from_str(&cleaned).ok()
}

fn non_empty(value: &Value) -> Option<String> {
    value
        .as_str()
        .map(str::trim)
        .filter(|s| !s.is_empty())
        .map(str::to_string)
}

fn read_metadata(path: &Path) -> Option<ModMetadata> {
    let file = std::fs::File::open(path).ok()?;
    let mut archive = zip::ZipArchive::new(file).ok()?;
    if let Some(meta) = read_json_entry(&mut archive, "fabric.mod.json") {
        let icon = match &meta["icon"] {
            Value::String(path) => (!path.trim().is_empty()).then(|| path.clone()),
            Value::Object(sizes) => sizes
                .iter()
                .max_by_key(|(size, _)| size.parse::<u32>().unwrap_or(0))
                .and_then(|(_, path)| non_empty(path)),
            _ => None,
        };
        return Some(ModMetadata {
            id: non_empty(&meta["id"]),
            name: non_empty(&meta["name"]),
            version: non_empty(&meta["version"]),
            description: non_empty(&meta["description"]),
            icon,
        });
    }
    let Some(info) = read_json_entry(&mut archive, "mcmod.info") else {
        if archive.by_name("optifine/OptiFineForgeTweaker.class").is_ok() {
            let line = archive
                .by_name("changelog.txt")
                .ok()
                .and_then(|mut entry| {
                    let mut text = String::new();
                    entry.read_to_string(&mut text).ok()?;
                    text.lines().next().map(str::trim).map(str::to_string)
                })
                .unwrap_or_default();
            let version = line
                .strip_prefix("OptiFine ")
                .and_then(|rest| rest.split_once('_').map(|(_, ed)| ed).or(Some(rest)))
                .map(|v| v.replace('_', " "))
                .filter(|v| !v.is_empty());
            return Some(ModMetadata {
                id: Some("optifine".into()),
                name: Some("OptiFine".into()),
                version,
                description: Some("Performance, shaders, and visual customization.".into()),
                icon: None,
            });
        }
        return None;
    };
    let list = info
        .as_array()
        .or_else(|| info["modList"].as_array())?;
    let entry = list
        .iter()
        .find(|item| item["parent"].as_str().map(str::trim).unwrap_or_default().is_empty())
        .or_else(|| list.first())?;
    Some(ModMetadata {
        id: non_empty(&entry["modid"]).or_else(|| non_empty(&entry["modId"])),
        name: non_empty(&entry["name"]),
        version: non_empty(&entry["version"]),
        description: non_empty(&entry["description"]),
        icon: non_empty(&entry["logoFile"]),
    })
}

fn managed_files(major: &str) -> Vec<String> {
    let record = std::fs::read(paths::instance(major).join(".rustyclient").join("managed.json"))
        .ok()
        .and_then(|bytes| serde_json::from_slice::<Value>(&bytes).ok())
        .unwrap_or(Value::Null);
    record
        .as_object()
        .map(|map| map.values().filter_map(|entry| entry["file"].as_str().map(str::to_string)).collect())
        .unwrap_or_default()
}

pub fn list(major: &str) -> Vec<ModInfo> {
    let dir = paths::mods(major);
    let managed = managed_files(major);
    let Ok(entries) = std::fs::read_dir(&dir) else {
        return Vec::new();
    };
    let mut mods: Vec<ModInfo> = entries
        .filter_map(Result::ok)
        .filter_map(|entry| {
            let file = entry.file_name().to_string_lossy().to_string();
            if !valid_file(&file) || !entry.path().is_file() {
                return None;
            }
            let meta = read_metadata(&entry.path());
            let fallback = base_name(&file).trim_end_matches(".jar").to_string();
            let name = meta.as_ref().and_then(|m| m.name.clone()).unwrap_or(fallback);
            Some(ModInfo {
                enabled: !file.ends_with(".disabled"),
                managed: managed.iter().any(|m| m == base_name(&file)),
                name,
                version: meta.as_ref().and_then(|m| m.version.clone()).unwrap_or_default(),
                description: meta
                    .as_ref()
                    .and_then(|m| m.description.clone())
                    .unwrap_or_default()
                    .chars()
                    .take(160)
                    .collect(),
                icon: meta.as_ref().and_then(|m| m.icon.as_ref()).is_some(),
                size: entry.metadata().map(|m| m.len()).unwrap_or(0),
                file,
            })
        })
        .collect();
    mods.sort_by_key(|m| m.name.to_lowercase());
    mods
}

fn mod_path(major: &str, file: &str) -> Option<PathBuf> {
    valid_file(file).then(|| paths::mods(major).join(file))
}

pub fn icon(major: &str, file: &str) -> Option<Vec<u8>> {
    let path = mod_path(major, file)?;
    let meta = read_metadata(&path)?;
    let icon = meta.icon?;
    let reader = std::fs::File::open(&path).ok()?;
    let mut archive = zip::ZipArchive::new(reader).ok()?;
    let mut entry = archive.by_name(icon.trim_start_matches('/')).ok()?;
    let mut bytes = Vec::new();
    entry.read_to_end(&mut bytes).ok()?;
    Some(bytes)
}

pub fn set_enabled(major: &str, file: &str, enabled: bool) -> Result<(), String> {
    let path = mod_path(major, file).ok_or("Invalid mod file.")?;
    let base = base_name(file);
    let target = if enabled {
        paths::mods(major).join(base)
    } else {
        paths::mods(major).join(format!("{base}.disabled"))
    };
    if path == target || !path.exists() {
        return Ok(());
    }
    std::fs::rename(&path, &target).map_err(|e| format!("Could not change the mod: {e}"))
}

pub fn delete(major: &str, file: &str) -> Result<(), String> {
    let path = mod_path(major, file).ok_or("Invalid mod file.")?;
    match std::fs::remove_file(path) {
        Err(e) if e.kind() != std::io::ErrorKind::NotFound => Err(format!("Could not remove the mod: {e}")),
        _ => Ok(()),
    }
}

pub fn add(major: &str, name: &str, bytes: &[u8]) -> Result<(), String> {
    let name: String = name
        .chars()
        .filter(|c| !matches!(c, '/' | '\\' | ':' | '*' | '?' | '"' | '<' | '>' | '|'))
        .collect();
    if !name.to_ascii_lowercase().ends_with(".jar") || name.contains("..") {
        return Err("Only .jar mod files can be added.".into());
    }
    if bytes.len() < 4 || &bytes[..2] != b"PK" {
        return Err(format!("{name} is not a valid mod file."));
    }
    let dir = paths::mods(major);
    std::fs::create_dir_all(&dir).map_err(|e| e.to_string())?;
    std::fs::write(dir.join(&name), bytes).map_err(|e| format!("Could not save {name}: {e}"))
}
