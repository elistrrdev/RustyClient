use std::collections::HashSet;
use std::path::{Path, PathBuf};
use std::sync::Arc;
use std::sync::atomic::{AtomicU64, AtomicUsize, Ordering};
use std::time::Duration;

use futures_util::StreamExt;
use serde_json::{Value, json};
use sha1::{Digest, Sha1};
use tokio::io::AsyncWriteExt;

use crate::client;
use crate::config::{Settings, write_atomic};
use crate::content::{self, VersionEntry};
use crate::paths;
use crate::state::{BROWSER_AGENT, Core};
use crate::win;

const JAVA_RUNTIMES: &str =
    "https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json";
const RESOURCES: &str = "https://resources.download.minecraft.net";
const FABRIC_META: &str = "https://meta.fabricmc.net/v2";
const MODRINTH: &str = "https://api.modrinth.com/v2";
struct ManagedMod {
    key: &'static str,
    project: &'static str,
    id: &'static str,
}

const FABRIC_MODS: &[ManagedMod] = &[
    ManagedMod { key: "fabricApi", project: "P7dR8mSH", id: "fabric-api" },
    ManagedMod { key: "sodium", project: "AANobbMI", id: "sodium" },
    ManagedMod { key: "lithium", project: "gvQqBUqZ", id: "lithium" },
    ManagedMod { key: "ferritecore", project: "uXXizFIs", id: "ferritecore" },
    ManagedMod { key: "immediatelyfast", project: "5ZwdcRci", id: "immediatelyfast" },
    ManagedMod { key: "entityculling", project: "NNAgCjsB", id: "entityculling" },
];

const FORGE_1_8_9_MODS: &[ManagedMod] = &[
    ManagedMod { key: "entityculling", project: "NNAgCjsB", id: "entityculling" },
    ManagedMod { key: "ksyxis", project: "2ecVyZ49", id: "ksyxis" },
];

const FORGE_1_7_10_MODS: &[ManagedMod] = &[
    ManagedMod { key: "unimixins", project: "ghjoiQAl", id: "unimixins" },
    ManagedMod { key: "gtnhlib", project: "vTvnv7qp", id: "gtnhlib" },
    ManagedMod { key: "archaicfix", project: "xTJanN3v", id: "archaicfix" },
    ManagedMod { key: "hodgepodge", project: "6QQe8Ldy", id: "hodgepodge" },
    ManagedMod { key: "bugtorch", project: "6su8A6OH", id: "bugtorch" },
    ManagedMod { key: "entityculling", project: "NNAgCjsB", id: "entityculling" },
];

fn optifine_filename(major: &str) -> Option<&'static str> {
    match major {
        "1.8.9" => Some("OptiFine_1.8.9_HD_U_M5.jar"),
        "1.7.10" => Some("OptiFine_1.7.10_HD_U_E7.jar"),
        _ => None,
    }
}

fn forge_version(game: &str) -> Option<&'static str> {
    match game {
        "1.7.10" => Some("10.13.4.1614"),
        "1.8.9" => Some("11.15.1.2318"),
        _ => None,
    }
}

const RUNTIME_MARKER: &str = "v2";

#[derive(Clone, Debug)]
pub struct Download {
    pub url: String,
    pub path: PathBuf,
    pub sha1: Option<String>,
    pub size: u64,
}

pub struct Prepared {
    pub version: Value,
    pub fabric: Option<Value>,
    pub forge: Option<Value>,
    pub legacy: bool,
    pub classpath: Vec<PathBuf>,
    pub java: PathBuf,
    pub natives_dir: PathBuf,
    pub game_dir: PathBuf,
    pub logging_arg: Option<String>,
    pub client_mod: PathBuf,
}

#[derive(Default)]
pub struct Features {
    pub custom_resolution: bool,
}

pub fn rules_allow(rules: &Value, features: &Features) -> bool {
    let Some(rules) = rules.as_array() else {
        return true;
    };
    let mut allowed = false;
    for rule in rules {
        if os_matches(&rule["os"]) && features_match(&rule["features"], features) {
            allowed = rule["action"].as_str() == Some("allow");
        }
    }
    allowed
}

fn os_matches(os: &Value) -> bool {
    if os.is_null() {
        return true;
    }
    if let Some(name) = os["name"].as_str() {
        if name != "windows" {
            return false;
        }
    }
    if let Some(arch) = os["arch"].as_str() {
        if arch != "x86_64" && arch != "x64" && arch != "amd64" {
            return false;
        }
    }
    let (major, minor, build) = win::os_version();
    let current = [major as u64, minor as u64, build as u64];
    if let Some(min) = os["versionRange"]["min"].as_str() {
        if compare_versions(&current, min) == std::cmp::Ordering::Less {
            return false;
        }
    }
    if let Some(max) = os["versionRange"]["max"].as_str() {
        if compare_versions(&current, max) != std::cmp::Ordering::Less {
            return false;
        }
    }
    true
}

fn compare_versions(current: &[u64], other: &str) -> std::cmp::Ordering {
    let other: Vec<u64> = other.split('.').map(|p| p.parse().unwrap_or(0)).collect();
    for i in 0..current.len().max(other.len()) {
        let a = current.get(i).copied().unwrap_or(0);
        let b = other.get(i).copied().unwrap_or(0);
        match a.cmp(&b) {
            std::cmp::Ordering::Equal => continue,
            ordering => return ordering,
        }
    }
    std::cmp::Ordering::Equal
}

fn features_match(required: &Value, features: &Features) -> bool {
    let Some(required) = required.as_object() else {
        return true;
    };
    required.iter().all(|(key, value)| {
        let ours = match key.as_str() {
            "has_custom_resolution" => features.custom_resolution,
            _ => false,
        };
        value.as_bool() == Some(ours)
    })
}

fn maven_path(name: &str) -> Option<String> {
    let (coords, extension) = match name.split_once('@') {
        Some((coords, ext)) => (coords, ext),
        None => (name, "jar"),
    };
    let parts: Vec<&str> = coords.split(':').collect();
    if parts.len() < 3 {
        return None;
    }
    let group = parts[0].replace('.', "/");
    let artifact = parts[1];
    let version = parts[2];
    let file = match parts.get(3) {
        Some(classifier) => format!("{artifact}-{version}-{classifier}.{extension}"),
        None => format!("{artifact}-{version}.{extension}"),
    };
    Some(format!("{group}/{artifact}/{version}/{file}"))
}

fn library_key(name: &str) -> String {
    let parts: Vec<&str> = name.split('@').next().unwrap_or(name).split(':').collect();
    match parts.len() {
        0..=2 => name.to_string(),
        3 => format!("{}:{}", parts[0], parts[1]),
        _ => format!("{}:{}:{}", parts[0], parts[1], parts[3]),
    }
}

fn foreign_native(name: &str) -> bool {
    let lower = name.to_ascii_lowercase();
    lower.contains("arm64") || lower.contains("aarch_64") || lower.ends_with("-x86") || lower.ends_with(":natives-windows-x86")
}

async fn fetch_json(core: &Core, url: &str) -> Result<Value, String> {
    let response = core
        .http
        .get(url)
        .send()
        .await
        .map_err(|_| "Could not reach the download servers. Check your internet connection.".to_string())?;
    if !response.status().is_success() {
        return Err(format!("Download server answered with {}", response.status().as_u16()));
    }
    response
        .json()
        .await
        .map_err(|_| "Received broken metadata from the download server.".to_string())
}

async fn read_json(path: &Path) -> Option<Value> {
    let bytes = tokio::fs::read(path).await.ok()?;
    serde_json::from_slice(&bytes).ok()
}

fn sha1_hex(bytes: &[u8]) -> String {
    hex::encode(Sha1::digest(bytes))
}

async fn file_matches(path: &Path, sha1: Option<&str>, size: u64, deep: bool) -> bool {
    let Ok(meta) = tokio::fs::metadata(path).await else {
        return false;
    };
    if size > 0 && meta.len() != size {
        return false;
    }
    if !deep {
        return true;
    }
    match sha1 {
        Some(expected) => match tokio::fs::read(path).await {
            Ok(bytes) => sha1_hex(&bytes).eq_ignore_ascii_case(expected),
            Err(_) => false,
        },
        None => true,
    }
}

async fn json_file(core: &Core, url: &str, path: &Path, sha1: Option<&str>) -> Result<Value, String> {
    if let Some(expected) = sha1 {
        if let Ok(bytes) = tokio::fs::read(path).await {
            if sha1_hex(&bytes).eq_ignore_ascii_case(expected) {
                if let Ok(value) = serde_json::from_slice(&bytes) {
                    return Ok(value);
                }
            }
        }
    }
    match fetch_json(core, url).await {
        Ok(value) => {
            if let Ok(bytes) = serde_json::to_vec(&value) {
                let _ = write_atomic(path, &bytes);
            }
            Ok(value)
        }
        Err(error) => read_json(path).await.ok_or(error),
    }
}

pub async fn prepare(core: &Arc<Core>, entry: &VersionEntry, major: &str, settings: &Settings) -> Result<Prepared, String> {
    core.set_task("Preparing", format!("Loading Minecraft {}", entry.id), 0.0);

    let version_dir = paths::versions().join(&entry.id);
    let marker = version_dir.join(".rusty-verified");
    let verified = marker.exists();
    let version = json_file(
        core,
        &entry.url,
        &version_dir.join(format!("{}.json", entry.id)),
        Some(entry.sha1.as_str()).filter(|s| !s.is_empty()),
    )
    .await?;

    let features = Features {
        custom_resolution: settings.custom_resolution,
    };
    let legacy = content::is_legacy(major);
    let mut downloads: Vec<Download> = Vec::new();
    let mut classpath: Vec<PathBuf> = Vec::new();
    let mut seen: HashSet<String> = HashSet::new();
    let mut extracts: Vec<(PathBuf, Vec<String>)> = Vec::new();

    let (fabric, forge) = if legacy {
        core.set_task("Preparing", "Resolving Forge", 0.02);
        (None, forge_profile(core, &entry.id).await)
    } else {
        core.set_task("Preparing", "Resolving Fabric", 0.02);
        (fabric_profile(core, &entry.id).await, None)
    };

    let default_loader_repo = if legacy {
        "https://libraries.minecraft.net/"
    } else {
        "https://maven.fabricmc.net/"
    };
    if let Some(profile) = fabric.as_ref().or(forge.as_ref()) {
        for lib in profile["libraries"].as_array().into_iter().flatten() {
            let Some(name) = lib["name"].as_str() else {
                continue;
            };
            if !rules_allow(&lib["rules"], &features) || foreign_native(name) {
                continue;
            }
            if !seen.insert(library_key(name)) {
                continue;
            }
            let Some(path) = maven_path(name) else {
                continue;
            };
            let base = lib["url"].as_str().unwrap_or(default_loader_repo);
            let base = if base.ends_with('/') { base.to_string() } else { format!("{base}/") };
            let target = paths::libraries().join(&path);
            downloads.push(Download {
                url: format!("{base}{path}"),
                path: target.clone(),
                sha1: lib["sha1"].as_str().map(str::to_string),
                size: lib["size"].as_u64().unwrap_or(0),
            });
            classpath.push(target);
        }
    }

    if legacy && entry.id == "1.8.9" && seen.insert("org.spongepowered:mixin".into()) {
        if let Some(path) = maven_path("org.spongepowered:mixin:0.8.5") {
            let target = paths::libraries().join(&path);
            downloads.push(Download {
                url: format!("https://repo.spongepowered.org/repository/maven-public/{path}"),
                path: target.clone(),
                sha1: Some("9d1c0c3a304ae6697ecd477218fa61b850bf57fc".into()),
                size: 1_089_277,
            });
            classpath.push(target);
        }
    }

    for lib in version["libraries"].as_array().into_iter().flatten() {
        let Some(name) = lib["name"].as_str() else {
            continue;
        };
        if !rules_allow(&lib["rules"], &features) || foreign_native(name) {
            continue;
        }
        if let Some(native_pattern) = lib["natives"]["windows"].as_str() {
            let classifier = native_pattern.replace("${arch}", "64");
            let native_art = &lib["downloads"]["classifiers"][&classifier];
            if native_art.is_object() {
                let path = native_art["path"]
                    .as_str()
                    .map(str::to_string)
                    .or_else(|| maven_path(&format!("{name}:{classifier}")))
                    .unwrap_or_default();
                let url = native_art["url"].as_str().unwrap_or_default().to_string();
                if !path.is_empty() && !url.is_empty() {
                    let target = paths::libraries().join(&path);
                    downloads.push(Download {
                        url,
                        path: target.clone(),
                        sha1: native_art["sha1"].as_str().map(str::to_string),
                        size: native_art["size"].as_u64().unwrap_or(0),
                    });
                    let excludes: Vec<String> = lib["extract"]["exclude"]
                        .as_array()
                        .map(|arr| arr.iter().filter_map(Value::as_str).map(str::to_string).collect())
                        .unwrap_or_else(|| vec!["META-INF/".to_string()]);
                    extracts.push((target, excludes));
                }
            }
            if !lib["downloads"]["artifact"].is_object() {
                continue;
            }
        }
        if !seen.insert(library_key(name)) {
            continue;
        }
        let artifact = &lib["downloads"]["artifact"];
        let (url, path, sha1, size) = if artifact.is_object() {
            (
                artifact["url"].as_str().unwrap_or_default().to_string(),
                artifact["path"].as_str().map(str::to_string).or_else(|| maven_path(name)).unwrap_or_default(),
                artifact["sha1"].as_str().map(str::to_string),
                artifact["size"].as_u64().unwrap_or(0),
            )
        } else {
            let Some(path) = maven_path(name) else {
                continue;
            };
            let base = lib["url"].as_str().unwrap_or("https://libraries.minecraft.net/");
            (format!("{base}{path}"), path, None, 0)
        };
        if path.is_empty() {
            continue;
        }
        let target = paths::libraries().join(&path);
        if !url.is_empty() {
            downloads.push(Download {
                url,
                path: target.clone(),
                sha1,
                size,
            });
        }
        classpath.push(target);
    }

    let client = &version["downloads"]["client"];
    let client_jar = version_dir.join(format!("{}.jar", entry.id));
    downloads.push(Download {
        url: client["url"].as_str().unwrap_or_default().to_string(),
        path: client_jar.clone(),
        sha1: client["sha1"].as_str().map(str::to_string),
        size: client["size"].as_u64().unwrap_or(0),
    });
    classpath.push(client_jar);

    core.set_task("Preparing", "Loading asset index", 0.04);
    let index_info = &version["assetIndex"];
    let index_id = index_info["id"].as_str().unwrap_or("legacy").to_string();
    let index = json_file(
        core,
        index_info["url"].as_str().unwrap_or_default(),
        &paths::assets().join("indexes").join(format!("{index_id}.json")),
        index_info["sha1"].as_str(),
    )
    .await?;
    let mut seen_objects = HashSet::new();
    for object in index["objects"].as_object().into_iter().flat_map(|o| o.values()) {
        let Some(hash) = object["hash"].as_str() else {
            continue;
        };
        if hash.len() < 2 || !seen_objects.insert(hash.to_string()) {
            continue;
        }
        let prefix = &hash[..2];
        downloads.push(Download {
            url: format!("{RESOURCES}/{prefix}/{hash}"),
            path: paths::assets().join("objects").join(prefix).join(hash),
            sha1: Some(hash.to_string()),
            size: object["size"].as_u64().unwrap_or(0),
        });
    }

    let mut logging_arg = None;
    let logging = &version["logging"]["client"];
    if let (Some(id), Some(url)) = (logging["file"]["id"].as_str(), logging["file"]["url"].as_str()) {
        let target = paths::assets().join("log_configs").join(id);
        downloads.push(Download {
            url: url.to_string(),
            path: target.clone(),
            sha1: logging["file"]["sha1"].as_str().map(str::to_string),
            size: logging["file"]["size"].as_u64().unwrap_or(0),
        });
        if let Some(argument) = logging["argument"].as_str() {
            logging_arg = Some(argument.replace("${path}", &target.to_string_lossy()));
        }
    }

    core.set_task("Preparing", "Checking Java runtime", 0.06);
    let component = version["javaVersion"]["component"].as_str().unwrap_or("java-runtime-epsilon").to_string();
    let (files, java, java_marker) = java_runtime(core, &component).await?;
    let runtime_deep = !verified || java_marker.is_some();
    let mut checks: Vec<(Download, bool)> = downloads.into_iter().map(|d| (d, !verified)).collect();
    checks.extend(files.into_iter().map(|d| (d, runtime_deep)));

    core.set_task("Checking files", "Verifying game files", 0.08);
    let checked = Arc::new(AtomicUsize::new(0));
    let total_checks = checks.len().max(1);
    let missing: Vec<Download> = futures_util::stream::iter(checks.into_iter().map(|(download, deep)| {
        let checked = checked.clone();
        let core = core.clone();
        async move {
            let ok = !download.url.is_empty()
                && file_matches(&download.path, download.sha1.as_deref(), download.size, deep).await;
            let done = checked.fetch_add(1, Ordering::Relaxed) + 1;
            if done % 200 == 0 {
                core.set_progress("Verifying game files", 0.08 + 0.07 * (done as f64 / total_checks as f64));
            }
            if ok || download.url.is_empty() { None } else { Some(download) }
        }
    }))
    .buffer_unordered(64)
    .filter_map(|d| async move { d })
    .collect()
    .await;

    if !missing.is_empty() {
        download_all(core, missing).await?;
    }

    if let Some((marker_path, marker_value)) = java_marker {
        let _ = write_atomic(&marker_path, marker_value.as_bytes());
    }
    let _ = write_atomic(&marker, b"ok");

    if !java.is_file() {
        return Err("Java could not be found. Try launching again.".into());
    }

    let natives_dir = version_dir.join("natives");
    for sub in ["java", "jna", "lwjgl", "netty"] {
        let _ = tokio::fs::create_dir_all(natives_dir.join(sub)).await;
    }
    if !extracts.is_empty() {
        let natives_clone = natives_dir.clone();
        tokio::task::spawn_blocking(move || extract_natives(&natives_clone, &extracts))
            .await
            .map_err(|_| "Could not extract the game natives.".to_string())??;
    }

    let game_dir = paths::instance(major);
    let _ = tokio::fs::create_dir_all(game_dir.join("mods")).await;

    if legacy && forge.is_none() {
        return Err("Forge could not be loaded for this version. Check your internet connection and try again.".into());
    }
    if !legacy && fabric.is_none() {
        return Err("Fabric could not be loaded for this version. Check your internet connection and try again.".into());
    }
    core.set_task("Preparing", "Updating mods", 0.98);
    sync_managed_mods(core, &entry.id, major).await;
    remove_stray_client_jars(major).await;
    let major_owned = major.to_string();
    let client_mod = tokio::task::spawn_blocking(move || client::install(&major_owned))
        .await
        .map_err(|_| "Could not prepare the Rusty Client mod.".to_string())??;

    Ok(Prepared {
        version,
        fabric,
        forge,
        legacy,
        classpath,
        java,
        natives_dir,
        game_dir,
        logging_arg,
        client_mod,
    })
}

async fn java_runtime(core: &Core, component: &str) -> Result<(Vec<Download>, PathBuf, Option<(PathBuf, String)>), String> {
    let root = paths::runtimes().join(component);
    let java = root.join("bin").join("java.exe");
    let marker = root.join(".rusty-runtime");
    let manifest_cache = paths::meta().join(format!("runtime-{component}.json"));

    let runtimes = match fetch_json(core, JAVA_RUNTIMES).await {
        Ok(value) => value,
        Err(error) => {
            if java.is_file() {
                return Ok((Vec::new(), java, None));
            }
            return Err(error);
        }
    };
    let Some(info) = runtimes["windows-x64"][component].as_array().and_then(|a| a.first()).cloned() else {
        if java.is_file() {
            return Ok((Vec::new(), java, None));
        }
        return Err(format!("Mojang does not offer the {component} Java runtime for this system."));
    };
    let manifest_sha = info["manifest"]["sha1"].as_str().unwrap_or_default().to_string();
    let marker_value = format!("{RUNTIME_MARKER}:{manifest_sha}");
    let installed = tokio::fs::read_to_string(&marker).await.unwrap_or_default();
    let current = installed.trim() == marker_value && java.is_file();
    let manifest = json_file(
        core,
        info["manifest"]["url"].as_str().unwrap_or_default(),
        &manifest_cache,
        Some(manifest_sha.as_str()),
    )
    .await?;
    let mut downloads = Vec::new();
    for (relative, file) in manifest["files"].as_object().into_iter().flatten() {
        let target = root.join(relative);
        match file["type"].as_str() {
            Some("directory") => {
                let _ = tokio::fs::create_dir_all(&target).await;
            }
            Some("file") => {
                let raw = &file["downloads"]["raw"];
                if let Some(url) = raw["url"].as_str() {
                    downloads.push(Download {
                        url: url.to_string(),
                        path: target,
                        sha1: raw["sha1"].as_str().map(str::to_string),
                        size: raw["size"].as_u64().unwrap_or(0),
                    });
                }
            }
            _ => {}
        }
    }
    let pending = (!current).then_some((marker, marker_value));
    Ok((downloads, java, pending))
}

async fn fabric_profile(core: &Core, game: &str) -> Option<Value> {
    let cache = paths::meta().join("fabric").join(format!("{game}.json"));
    let fresh = async {
        let loaders = fetch_json(core, &format!("{FABRIC_META}/versions/loader/{game}")).await.ok()?;
        let list = loaders.as_array()?;
        let chosen = list
            .iter()
            .find(|l| l["loader"]["stable"].as_bool() == Some(true))
            .or_else(|| list.first())?;
        let loader = chosen["loader"]["version"].as_str()?;
        fetch_json(core, &format!("{FABRIC_META}/versions/loader/{game}/{loader}/profile/json"))
            .await
            .ok()
    }
    .await;
    match fresh {
        Some(profile) if profile["mainClass"].is_string() => {
            if let Ok(bytes) = serde_json::to_vec(&profile) {
                let _ = write_atomic(&cache, &bytes);
            }
            Some(profile)
        }
        _ => read_json(&cache).await,
    }
}

async fn forge_profile(core: &Core, game: &str) -> Option<Value> {
    let forge = forge_version(game)?;
    let cache = paths::meta().join("forge").join(format!("{game}.json"));
    let url = format!("https://meta.prismlauncher.org/v1/net.minecraftforge/{forge}.json");
    match fetch_json(core, &url).await {
        Ok(profile) if profile["mainClass"].is_string() && profile["libraries"].is_array() => {
            if let Ok(bytes) = serde_json::to_vec(&profile) {
                let _ = write_atomic(&cache, &bytes);
            }
            Some(profile)
        }
        _ => read_json(&cache).await,
    }
}

fn extract_natives(dir: &Path, archives: &[(PathBuf, Vec<String>)]) -> Result<(), String> {
    for (archive_path, excludes) in archives {
        let Ok(file) = std::fs::File::open(archive_path) else {
            continue;
        };
        let Ok(mut archive) = zip::ZipArchive::new(file) else {
            continue;
        };
        for index in 0..archive.len() {
            let Ok(mut entry) = archive.by_index(index) else {
                continue;
            };
            if entry.is_dir() {
                continue;
            }
            let Ok(raw) = entry.name() else {
                continue;
            };
            let raw_name = raw.replace('\\', "/");
            if excludes.iter().any(|prefix| raw_name.starts_with(prefix.as_str())) {
                continue;
            }
            let Some(enclosed) = entry.enclosed_name().map(PathBuf::from) else {
                continue;
            };
            let target = dir.join(enclosed);
            if let Ok(meta) = std::fs::metadata(&target) {
                if meta.len() == entry.size() {
                    continue;
                }
            }
            if let Some(parent) = target.parent() {
                let _ = std::fs::create_dir_all(parent);
            }
            let mut bytes = Vec::with_capacity(entry.size() as usize);
            if std::io::Read::read_to_end(&mut entry, &mut bytes).is_err() {
                return Err(format!("Could not extract native library {}", target.display()));
            }
            let _ = std::fs::write(&target, &bytes);
        }
    }
    Ok(())
}

async fn download_all(core: &Arc<Core>, items: Vec<Download>) -> Result<(), String> {
    let total_bytes: u64 = items.iter().map(|d| d.size.max(1)).sum();
    let total_files = items.len();
    let done_bytes = Arc::new(AtomicU64::new(0));
    let done_files = Arc::new(AtomicUsize::new(0));
    core.set_task("Downloading", format!("0 of {total_files} files"), 0.15);

    let ticker = {
        let core = core.clone();
        let done_bytes = done_bytes.clone();
        let done_files = done_files.clone();
        tokio::spawn(async move {
            loop {
                tokio::time::sleep(Duration::from_millis(120)).await;
                let bytes = done_bytes.load(Ordering::Relaxed);
                let files = done_files.load(Ordering::Relaxed);
                let fraction = (bytes as f64 / total_bytes as f64).min(1.0);
                core.set_progress(
                    format!("{} of {} - {files} of {total_files} files", human_size(bytes), human_size(total_bytes)),
                    0.15 + 0.8 * fraction,
                );
            }
        })
    };

    let results: Vec<Result<(), String>> = futures_util::stream::iter(items.into_iter().map(|item| {
        let done_bytes = done_bytes.clone();
        let done_files = done_files.clone();
        let core = core.clone();
        async move {
            let result = download_one(&core, &item, &done_bytes).await;
            done_files.fetch_add(1, Ordering::Relaxed);
            result
        }
    }))
    .buffer_unordered(24)
    .collect()
    .await;
    ticker.abort();

    let failures: Vec<String> = results.into_iter().filter_map(Result::err).collect();
    if let Some(first) = failures.first() {
        return Err(if failures.len() == 1 {
            first.clone()
        } else {
            format!("{} files failed to download. {first}", failures.len())
        });
    }
    Ok(())
}

async fn download_one(core: &Core, item: &Download, progress: &AtomicU64) -> Result<(), String> {
    let name = item
        .path
        .file_name()
        .map(|n| n.to_string_lossy().to_string())
        .unwrap_or_default();
    let mut last_error = String::new();
    for attempt in 0..4 {
        if attempt > 0 {
            tokio::time::sleep(Duration::from_millis(400 * attempt)).await;
        }
        let mut counted = 0u64;
        match try_download(core, item, progress, &mut counted).await {
            Ok(()) => {
                if item.size > counted {
                    progress.fetch_add(item.size - counted, Ordering::Relaxed);
                }
                return Ok(());
            }
            Err(error) => {
                progress.fetch_sub(counted.min(progress.load(Ordering::Relaxed)), Ordering::Relaxed);
                last_error = error;
            }
        }
    }
    Err(format!("Could not download {name}: {last_error}"))
}

async fn try_download(core: &Core, item: &Download, progress: &AtomicU64, counted: &mut u64) -> Result<(), String> {
    if let Some(parent) = item.path.parent() {
        tokio::fs::create_dir_all(parent).await.map_err(|e| e.to_string())?;
    }
    let response = core
        .http
        .get(&item.url)
        .send()
        .await
        .map_err(|_| "connection failed".to_string())?;
    if !response.status().is_success() {
        return Err(format!("server answered {}", response.status().as_u16()));
    }
    let mut partial_name = item.path.file_name().unwrap_or_default().to_os_string();
    partial_name.push(".rusty-part");
    let partial = item.path.with_file_name(partial_name);
    let mut file = tokio::fs::File::create(&partial).await.map_err(|e| e.to_string())?;
    let mut hasher = Sha1::new();
    let mut stream = response.bytes_stream();
    while let Some(chunk) = stream.next().await {
        let chunk = chunk.map_err(|_| "connection interrupted".to_string())?;
        hasher.update(&chunk);
        file.write_all(&chunk).await.map_err(|e| e.to_string())?;
        let len = chunk.len() as u64;
        if *counted + len <= item.size.max(1) {
            progress.fetch_add(len, Ordering::Relaxed);
            *counted += len;
        }
    }
    file.flush().await.map_err(|e| e.to_string())?;
    drop(file);
    if let Some(expected) = &item.sha1 {
        let actual = hex::encode(hasher.finalize());
        if !actual.eq_ignore_ascii_case(expected) {
            let _ = tokio::fs::remove_file(&partial).await;
            return Err("checksum mismatch".into());
        }
    }
    let _ = tokio::fs::remove_file(&item.path).await;
    tokio::fs::rename(&partial, &item.path).await.map_err(|e| e.to_string())
}

pub fn human_size(bytes: u64) -> String {
    let b = bytes as f64;
    if b >= 1024.0 * 1024.0 * 1024.0 {
        format!("{:.1} GB", b / (1024.0 * 1024.0 * 1024.0))
    } else if b >= 1024.0 * 1024.0 {
        format!("{:.1} MB", b / (1024.0 * 1024.0))
    } else if b >= 1024.0 {
        format!("{:.0} KB", b / 1024.0)
    } else {
        format!("{bytes} B")
    }
}

fn managed_file(major: &str) -> PathBuf {
    paths::instance(major).join(".rustyclient").join("managed.json")
}

fn remove_duplicates(mods: &Path, kept: &[(&'static str, String)]) {
    let Ok(entries) = std::fs::read_dir(mods) else {
        return;
    };
    for entry in entries.flatten() {
        let name = entry.file_name().to_string_lossy().to_string();
        let lower = name.to_ascii_lowercase();
        if !(lower.ends_with(".jar") || lower.ends_with(".jar.disabled")) {
            continue;
        }
        let base = name.strip_suffix(".disabled").unwrap_or(&name);
        if kept.iter().any(|(_, file)| file == base) {
            continue;
        }
        let Some(id) = crate::mods::mod_id(&entry.path()) else {
            continue;
        };
        if kept.iter().any(|(kept_id, _)| *kept_id == id) {
            let _ = std::fs::remove_file(entry.path());
        }
    }
}

async fn retire_removed_managed(major: &str, mods: &Path, record: &mut Value, active_keys: &[&str]) {
    let Some(map) = record.as_object_mut() else {
        return;
    };
    let stale: Vec<String> = map
        .keys()
        .filter(|key| !active_keys.contains(&key.as_str()))
        .cloned()
        .collect();
    for key in stale {
        if let Some(entry) = map.remove(&key) {
            if let Some(file) = entry["file"].as_str() {
                if crate::mods::safe_file_name(file) {
                    let _ = tokio::fs::remove_file(mods.join(file)).await;
                    let _ = tokio::fs::remove_file(mods.join(format!("{file}.disabled"))).await;
                }
            }
        }
        if key == "patcher" {
            let _ = tokio::fs::remove_dir_all(paths::instance(major).join("OneConfig")).await;
            let _ = tokio::fs::remove_dir_all(mods.join("OneConfig")).await;
        }
    }
}

async fn sync_managed_mods(core: &Core, game: &str, major: &str) {
    let mods = paths::mods(major);
    let record_path = managed_file(major);
    let mut record = read_json(&record_path).await.unwrap_or_else(|| json!({}));
    let (loader, list) = match major {
        "1.8.9" => ("forge", FORGE_1_8_9_MODS),
        "1.7.10" => ("forge", FORGE_1_7_10_MODS),
        _ => ("fabric", FABRIC_MODS),
    };
    let of_file = optifine_filename(major);
    let mut active_keys: Vec<&'static str> = list.iter().map(|m| m.key).collect();
    if of_file.is_some() {
        active_keys.push("optifine");
    }
    retire_removed_managed(major, &mods, &mut record, &active_keys).await;

    let mut kept: Vec<(&'static str, String)> = Vec::new();
    for managed in list {
        if let Some(file) = sync_managed(core, game, loader, &mods, &mut record, managed).await {
            kept.push((managed.id, file));
        }
    }
    if let Some(filename) = of_file {
        if let Some(file) = sync_optifine(core, game, &mods, &mut record, filename).await {
            kept.push(("optifine", file));
        }
    }
    if let Ok(bytes) = serde_json::to_vec_pretty(&record) {
        let _ = write_atomic(&record_path, &bytes);
    }
    let _ = tokio::task::spawn_blocking(move || remove_duplicates(&mods, &kept)).await;
}

fn valid_optifine_jar(bytes: &[u8]) -> bool {
    if bytes.len() < 100_000 || &bytes[..2] != b"PK" {
        return false;
    }
    let cursor = std::io::Cursor::new(bytes);
    let Ok(mut archive) = zip::ZipArchive::new(cursor) else {
        return false;
    };
    archive.by_name("optifine/OptiFineForgeTweaker.class").is_ok()
}

async fn sync_optifine(core: &Core, game: &str, mods: &Path, record: &mut Value, filename: &str) -> Option<String> {
    let current_file = record["optifine"]["file"].as_str().map(str::to_string);
    let current_game = record["optifine"]["game"].as_str().map(str::to_string);

    if let Some(file) = &current_file {
        let disabled = mods.join(format!("{file}.disabled"));
        if disabled.exists() {
            let _ = tokio::fs::rename(&disabled, mods.join(file)).await;
        }
    }
    let keep_current = || current_file.clone().filter(|file| mods.join(file).exists());

    let target = mods.join(filename);
    if current_file.as_deref() == Some(filename) && current_game.as_deref() == Some(game) && target.exists() {
        return Some(filename.to_string());
    }

    let adload_url = format!("https://optifine.net/adloadx?f={filename}");
    let Ok(page) = core
        .http
        .get(&adload_url)
        .header("User-Agent", BROWSER_AGENT)
        .send()
        .await
    else {
        return keep_current();
    };
    if !page.status().is_success() {
        return keep_current();
    }
    let cookies: String = page
        .headers()
        .get_all(reqwest::header::SET_COOKIE)
        .iter()
        .filter_map(|v| v.to_str().ok())
        .filter_map(|v| v.split(';').next())
        .collect::<Vec<_>>()
        .join("; ");
    let Ok(html) = page.text().await else {
        return keep_current();
    };
    let Some(start) = html.find("downloadx?") else {
        return keep_current();
    };
    let rest = &html[start..];
    let Some(end) = rest.find(['\'', '"', '<', ' ']) else {
        return keep_current();
    };
    let href = rest[..end].replace("&amp;", "&");
    let download_url = format!("https://optifine.net/{href}");
    let mut request = core
        .http
        .get(&download_url)
        .header("User-Agent", BROWSER_AGENT)
        .header("Referer", &adload_url);
    if !cookies.is_empty() {
        request = request.header("Cookie", &cookies);
    }
    let Ok(response) = request.send().await else {
        return keep_current();
    };
    if !response.status().is_success() {
        return keep_current();
    }
    let Ok(bytes) = response.bytes().await else {
        return keep_current();
    };
    let bytes = bytes.to_vec();
    let verified = tokio::task::spawn_blocking(move || {
        if valid_optifine_jar(&bytes) {
            Some(bytes)
        } else {
            None
        }
    })
    .await
    .ok()
    .flatten();
    let Some(bytes) = verified else {
        return keep_current();
    };
    if write_atomic(&target, &bytes).is_err() {
        return keep_current();
    }
    if let Some(old) = &current_file {
        if old != filename {
            let _ = tokio::fs::remove_file(mods.join(old)).await;
        }
    }
    record["optifine"] = json!({ "file": filename, "game": game });
    Some(filename.to_string())
}

async fn sync_managed(core: &Core, game: &str, loader: &str, mods: &Path, record: &mut Value, managed: &ManagedMod) -> Option<String> {
    let current_file = record[managed.key]["file"].as_str().map(str::to_string);
    let current_game = record[managed.key]["game"].as_str().map(str::to_string);

    if let Some(file) = &current_file {
        let disabled = mods.join(format!("{file}.disabled"));
        if disabled.exists() {
            let _ = tokio::fs::rename(&disabled, mods.join(file)).await;
        }
    }
    let keep_current = || current_file.clone().filter(|file| mods.join(file).exists());

    let query = format!(
        "{MODRINTH}/project/{}/version?loaders={}&game_versions={}",
        managed.project,
        urlencode(&format!("[\"{loader}\"]")),
        urlencode(&format!("[\"{game}\"]"))
    );
    let Ok(versions) = fetch_json(core, &query).await else {
        return keep_current();
    };
    let Some(list) = versions.as_array() else {
        return keep_current();
    };
    let Some(chosen) = list
        .iter()
        .find(|v| v["version_type"].as_str() == Some("release"))
        .or_else(|| list.first())
    else {
        return keep_current();
    };
    let files = chosen["files"].as_array()?;
    let file = files
        .iter()
        .find(|f| f["primary"].as_bool() == Some(true))
        .or_else(|| files.first())?;
    let filename = file["filename"].as_str()?.to_string();
    let url = file["url"].as_str()?.to_string();
    if !crate::mods::safe_file_name(&filename) {
        return keep_current();
    }

    let target = mods.join(&filename);
    let up_to_date = current_file.as_deref() == Some(filename.as_str())
        && current_game.as_deref() == Some(game)
        && target.exists();
    if !up_to_date {
        let download = Download {
            url,
            path: target,
            sha1: file["hashes"]["sha1"].as_str().map(str::to_string),
            size: file["size"].as_u64().unwrap_or(0),
        };
        let counter = AtomicU64::new(0);
        if download_one(core, &download, &counter).await.is_err() {
            return keep_current();
        }
        if let Some(old) = &current_file {
            if *old != filename {
                let _ = tokio::fs::remove_file(mods.join(old)).await;
            }
        }
    }
    record[managed.key] = json!({ "file": filename, "game": game });
    Some(filename)
}

async fn remove_stray_client_jars(major: &str) {
    let Ok(mut entries) = tokio::fs::read_dir(paths::mods(major)).await else {
        return;
    };
    while let Ok(Some(entry)) = entries.next_entry().await {
        let name = entry.file_name().to_string_lossy().to_ascii_lowercase();
        let jar = name.ends_with(".jar") || name.ends_with(".jar.disabled");
        if jar && name.starts_with("rustyclient-") {
            let _ = tokio::fs::remove_file(entry.path()).await;
        }
    }
}

fn urlencode(value: &str) -> String {
    url::form_urlencoded::byte_serialize(value.as_bytes()).collect()
}

pub fn resolve_entry(id: &str) -> Option<(VersionEntry, String)> {
    let entry = content::version_entry(id)?;
    let major = content::major_of(id)?;
    Some((entry, major))
}
