use std::io::{self, Seek, Write};
use std::time::Duration;

use directories::ProjectDirs;
use image::{ImageReader, RgbaImage};
use rustypipe::client::RustyPipe;
use rustypipe::error::{Error as MusicError, ExtractionError};
use rustypipe::model::{AlbumItem, AudioCodec, TrackItem};
use rustypipe::param::{Country, Language};

use crate::audio::{AudioResult, TrackAudio};

const MAX_TRACK_BYTES: u64 = 64 * 1024 * 1024;
const MAX_COVER_BYTES: usize = 768 * 1024;

#[derive(Clone)]
pub struct Music {
    service: RustyPipe,
    http: reqwest::Client,
}

impl Music {
    pub fn new() -> AudioResult<Self> {
        let dirs = ProjectDirs::from("app", "NatuneGroup", "natune-rust")
            .ok_or_else(|| io::Error::other("no directory for provider data"))?;
        let cache = dirs.cache_dir().join("youtube");
        std::fs::create_dir_all(&cache)?;
        let locale = sys_locale::get_locales()
            .find_map(|locale| {
                let locale = locale.replace('_', "-");
                let language = locale.parse::<Language>().ok()?;
                let country = locale
                    .split('-')
                    .skip(1)
                    .find_map(|part| part.to_ascii_uppercase().parse::<Country>().ok())
                    .unwrap_or(Country::Zz);
                Some((language, country))
            })
            .ok_or_else(|| io::Error::other("no supported system locale for YouTube Music"))?;
        Ok(Self {
            service: RustyPipe::builder()
                .storage_dir(cache)
                .timezone_local()
                .lang(locale.0)
                .country(locale.1)
                .build()?,
            http: reqwest::Client::builder()
                .https_only(true)
                .timeout(Duration::from_secs(45))
                .build()?,
        })
    }

    pub async fn new_releases(&self) -> AudioResult<Vec<AlbumItem>> {
        Ok(self.service.query().music_new_albums().await?)
    }

    pub async fn search(&self, query: &str) -> AudioResult<Vec<TrackItem>> {
        let result = self.service.query().music_search_tracks(query).await?;
        Ok(result.items.items)
    }

    pub async fn album(&self, id: &str) -> AudioResult<Vec<TrackItem>> {
        let album = self.service.query().music_album(id).await?;
        Ok(album.tracks)
    }

    pub async fn lyrics(&self, id: &str) -> AudioResult<Option<String>> {
        let query = self.service.query();
        let details = query.music_details(id).await?;
        let Some(id) = details.lyrics_id else {
            return Ok(None);
        };
        let body = query.music_lyrics(&id).await?.body;
        Ok((!body.trim().is_empty()).then_some(body))
    }

    pub async fn cover(&self, url: &str) -> AudioResult<RgbaImage> {
        let response = self
            .http
            .get(url)
            .timeout(Duration::from_secs(8))
            .send()
            .await?
            .error_for_status()?;
        let bytes = bounded_body(response, MAX_COVER_BYTES).await?;
        tokio::task::spawn_blocking(move || {
            let mut reader = ImageReader::new(io::Cursor::new(bytes)).with_guessed_format()?;
            let mut limits = image::Limits::default();
            limits.max_image_width = Some(1024);
            limits.max_image_height = Some(1024);
            limits.max_alloc = Some(16 * 1024 * 1024);
            reader.limits(limits);
            Ok(reader.decode()?.thumbnail(192, 192).into_rgba8())
        })
        .await?
    }

    pub async fn audio(&self, id: &str) -> AudioResult<TrackAudio> {
        let player = self
            .service
            .query()
            .player(id)
            .await
            .map_err(player_error)?;
        let stream = player
            .audio_streams
            .iter()
            .filter(|stream| {
                stream.drm_track_type.is_none()
                    && matches!(stream.codec, AudioCodec::Mp4a | AudioCodec::Opus)
                    && stream.size <= MAX_TRACK_BYTES
            })
            .max_by_key(|stream| stream.bitrate)
            .ok_or_else(|| io::Error::other("no supported audio stream"))?;
        let mut response = self
            .http
            .get(&stream.url)
            .send()
            .await
            .and_then(reqwest::Response::error_for_status)
            .map_err(reqwest::Error::without_url)?;
        let mut file = tempfile::tempfile()?;
        let mut size = 0;
        while let Some(chunk) = response
            .chunk()
            .await
            .map_err(reqwest::Error::without_url)?
        {
            size += chunk.len() as u64;
            if size > MAX_TRACK_BYTES {
                return Err(io::Error::other("audio exceeds the download limit").into());
            }
            file.write_all(&chunk)?;
        }
        if stream.size > 0 && size != stream.size {
            return Err(io::Error::other("incomplete audio stream").into());
        }
        file.rewind()?;
        tokio::task::spawn_blocking(move || TrackAudio::open(file, None, 1.0)).await?
    }
}

fn player_error(error: MusicError) -> io::Error {
    let reason = match error {
        MusicError::HttpStatus(status, _) => format!("HTTP {status}"),
        MusicError::Http(_) => "network request failed".into(),
        MusicError::Extraction(ExtractionError::Unavailable { reason, .. }) => reason.to_string(),
        MusicError::Extraction(ExtractionError::NotFound { .. }) => "track not found".into(),
        MusicError::Extraction(_) => "unsupported player response".into(),
        MusicError::Auth(_) => "sign-in required".into(),
        MusicError::Other(_) => "player request failed".into(),
    };
    io::Error::other(format!("YouTube player: {reason}"))
}

async fn bounded_body(mut response: reqwest::Response, limit: usize) -> AudioResult<Vec<u8>> {
    let mut bytes = Vec::new();
    while let Some(chunk) = response.chunk().await? {
        if chunk.len() > limit - bytes.len() {
            return Err(io::Error::other("response exceeds the download limit").into());
        }
        bytes.extend_from_slice(&chunk);
    }
    Ok(bytes)
}
