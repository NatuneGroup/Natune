use std::collections::HashMap;
use std::fs::File;
use std::future::Future;
use std::path::PathBuf;
use std::sync::atomic::Ordering;
use std::sync::mpsc::{self, Receiver};
use std::time::Duration;

use eframe::egui::{self, Context, Ui};
use image::RgbaImage;
use rustypipe::model::{AlbumItem, TrackItem};
use tokio::runtime::Runtime;
use tokio::task::JoinHandle;

use crate::audio::{AudioResult, Output, TrackAudio};
use crate::music::Music;
use crate::queue::{Previous, RepeatMode, next_index, previous};
use crate::strings::Strings;
use crate::time::{format_duration, format_queue_duration};

pub fn launch(files: Vec<PathBuf>) -> AudioResult<()> {
    let strings = Strings::for_system();
    let runtime = tokio::runtime::Builder::new_multi_thread()
        .worker_threads(2)
        .enable_all()
        .build()?;
    let music = Music::new();
    let options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_inner_size([1080.0, 720.0])
            .with_min_inner_size([600.0, 410.0]),
        ..Default::default()
    };
    eframe::run_native(
        strings.get("app_name"),
        options,
        Box::new(move |cc| {
            Ok(Box::new(Desktop::new(
                &cc.egui_ctx,
                strings,
                runtime,
                music,
                files,
            )))
        }),
    )
    .map_err(|error| std::io::Error::other(error.to_string()).into())
}

#[derive(Clone)]
enum Source {
    File(PathBuf),
    YouTube(String),
}

#[derive(Clone)]
struct Track {
    title: String,
    artist: String,
    duration_ms: Option<i64>,
    source: Source,
}

impl From<TrackItem> for Track {
    fn from(item: TrackItem) -> Self {
        Self {
            title: item.name,
            artist: item
                .artists
                .into_iter()
                .map(|artist| artist.name)
                .collect::<Vec<_>>()
                .join(", "),
            duration_ms: item.duration.map(|seconds| i64::from(seconds) * 1000),
            source: Source::YouTube(item.id),
        }
    }
}

struct Request<T> {
    task: JoinHandle<()>,
    receiver: Receiver<AudioResult<T>>,
}

impl<T> Request<T>
where
    T: Send + 'static,
{
    fn start(
        runtime: &Runtime,
        context: &Context,
        work: impl Future<Output = AudioResult<T>> + Send + 'static,
    ) -> Self {
        let (sender, receiver) = mpsc::sync_channel(1);
        let context = context.clone();
        let task = runtime.spawn(async move {
            if sender.send(work.await).is_ok() {
                context.request_repaint();
            }
        });
        Self { task, receiver }
    }

    fn take(request: &mut Option<Self>) -> Option<AudioResult<T>> {
        let response = request.as_ref()?.response()?;
        *request = None;
        Some(response)
    }

    fn response(&self) -> Option<AudioResult<T>> {
        match self.receiver.try_recv() {
            Ok(result) => Some(result),
            Err(mpsc::TryRecvError::Empty) => None,
            Err(mpsc::TryRecvError::Disconnected) => Some(Err(std::io::Error::other(
                "request ended without a result",
            )
            .into())),
        }
    }
}

impl<T> Drop for Request<T> {
    fn drop(&mut self) {
        self.task.abort();
    }
}

enum Page {
    Home,
    Search(String),
    Album { id: String, title: String },
    Queue,
}

struct Desktop {
    strings: Strings,
    runtime: Runtime,
    music: Option<Music>,
    page: Page,
    query: String,
    home: Option<AudioResult<Vec<AlbumItem>>>,
    home_request: Option<Request<Vec<AlbumItem>>>,
    covers: HashMap<String, Option<egui::TextureHandle>>,
    cover_requests: HashMap<String, Request<RgbaImage>>,
    results: Option<AudioResult<Vec<Track>>>,
    results_request: Option<Request<Vec<Track>>>,
    queue: Vec<Track>,
    current: Option<usize>,
    repeat: RepeatMode,
    pending: Option<Request<TrackAudio>>,
    output: Option<Output>,
    volume: f32,
    playback_failed: bool,
    seek_preview: Option<f64>,
    lyrics_open: bool,
    lyrics: Option<AudioResult<Option<String>>>,
    lyrics_request: Option<Request<Option<String>>>,
}

impl Desktop {
    fn new(
        ctx: &Context,
        strings: Strings,
        runtime: Runtime,
        music: AudioResult<Music>,
        files: Vec<PathBuf>,
    ) -> Self {
        configure_style(ctx);
        let mut desktop = Self {
            strings,
            runtime,
            music: music.ok(),
            page: Page::Home,
            query: String::new(),
            home: None,
            home_request: None,
            covers: HashMap::new(),
            cover_requests: HashMap::new(),
            results: None,
            results_request: None,
            queue: Vec::new(),
            current: None,
            repeat: RepeatMode::Off,
            pending: None,
            output: None,
            volume: 1.0,
            playback_failed: false,
            seek_preview: None,
            lyrics_open: false,
            lyrics: None,
            lyrics_request: None,
        };
        if files.is_empty() {
            desktop.load_home(ctx);
        } else {
            desktop.queue = files
                .into_iter()
                .map(|path| Track {
                    title: path
                        .file_name()
                        .unwrap_or(path.as_os_str())
                        .to_string_lossy()
                        .into(),
                    artist: String::new(),
                    duration_ms: None,
                    source: Source::File(path),
                })
                .collect();
            desktop.page = Page::Queue;
            desktop.play(ctx, 0);
        }
        desktop
    }

    fn load_home(&mut self, ctx: &Context) {
        self.home = None;
        self.covers.clear();
        self.cover_requests.clear();
        let music = self.music.clone();
        self.home_request = Some(Request::start(&self.runtime, ctx, async move {
            music.ok_or_else(provider_error)?.new_releases().await
        }));
    }

    fn load_results(&mut self, ctx: &Context) {
        let music = self.music.clone();
        let request = match &self.page {
            Page::Search(query) => (query.clone(), false),
            Page::Album { id, .. } => (id.clone(), true),
            _ => return,
        };
        self.results = None;
        self.results_request = Some(Request::start(&self.runtime, ctx, async move {
            let music = music.ok_or_else(provider_error)?;
            let (query, album) = request;
            let items = if album {
                music.album(&query).await?
            } else {
                music.search(&query).await?
            };
            Ok(items.into_iter().map(Track::from).collect())
        }));
    }

    fn play(&mut self, ctx: &Context, index: usize) {
        let Some(track) = self.queue.get(index) else {
            return;
        };
        let source = track.source.clone();
        let music = self.music.clone();
        self.current = Some(index);
        self.output = None;
        self.playback_failed = false;
        self.seek_preview = None;
        self.pending = Some(Request::start(&self.runtime, ctx, async move {
            match source {
                Source::File(path) => {
                    tokio::task::spawn_blocking(move || {
                        let extension = path.extension().and_then(|extension| extension.to_str());
                        TrackAudio::open(File::open(&path)?, extension, 1.0)
                    })
                    .await?
                }
                Source::YouTube(id) => music.ok_or_else(provider_error)?.audio(&id).await,
            }
        }));
        if self.lyrics_open {
            self.load_lyrics(ctx);
        }
    }

    fn load_lyrics(&mut self, ctx: &Context) {
        self.lyrics_request = None;
        let Some(Source::YouTube(id)) = self
            .current
            .and_then(|index| self.queue.get(index))
            .map(|track| &track.source)
        else {
            self.lyrics = Some(Ok(None));
            return;
        };
        self.lyrics = None;
        let (music, id) = (self.music.clone(), id.clone());
        self.lyrics_request = Some(Request::start(&self.runtime, ctx, async move {
            music.ok_or_else(provider_error)?.lyrics(&id).await
        }));
    }

    fn receive(&mut self, ctx: &Context) {
        if let Some(home) = Request::take(&mut self.home_request) {
            self.home = Some(home);
        }
        if let Some(results) = Request::take(&mut self.results_request) {
            self.results = Some(results);
        }
        if let Some(lyrics) = Request::take(&mut self.lyrics_request) {
            self.lyrics = Some(lyrics);
        }
        self.cover_requests.retain(|id, request| {
            let Some(cover) = request.response() else {
                return true;
            };
            let texture = cover.ok().map(|cover| {
                let color = egui::ColorImage::from_rgba_unmultiplied(
                    [cover.width() as usize, cover.height() as usize],
                    cover.as_raw(),
                );
                ctx.load_texture(id, color, egui::TextureOptions::LINEAR)
            });
            self.covers.insert(id.clone(), texture);
            false
        });
        if let Some(loaded) = Request::take(&mut self.pending) {
            match loaded.and_then(|source| Output::play(source, self.volume)) {
                Ok(output) => {
                    if let Some(track) = self.current.and_then(|index| self.queue.get_mut(index)) {
                        track.duration_ms = output
                            .duration
                            .and_then(|duration| i64::try_from(duration.as_millis()).ok())
                            .or(track.duration_ms);
                    }
                    self.output = Some(output);
                }
                Err(error) => {
                    eprintln!("natune-desktop: {error}");
                    self.playback_failed = true;
                }
            }
        }
        let Some(output) = &self.output else {
            return;
        };
        if output.failed.load(Ordering::Acquire) {
            self.playback_failed = true;
            self.output = None;
        } else if output.player.empty() {
            self.output = None;
            if let Some(next) = self
                .current
                .and_then(|index| next_index(index, self.queue.len(), self.repeat, true))
            {
                self.play(ctx, next);
            }
        } else if !output.player.is_paused() {
            ctx.request_repaint_after(Duration::from_millis(200));
        }
    }

    fn navigation(&mut self, ui: &mut Ui) {
        let ctx = ui.ctx().clone();
        if rail_button(
            ui,
            self.strings.get("home"),
            matches!(self.page, Page::Home),
        ) {
            self.page = Page::Home;
            self.results_request = None;
            if self.home.is_none() && self.home_request.is_none() {
                self.load_home(&ctx);
            }
        }
        if rail_button(
            ui,
            self.strings.get("queue"),
            matches!(self.page, Page::Queue),
        ) {
            self.page = Page::Queue;
            self.results_request = None;
        }
    }

    fn search_bar(&mut self, ui: &mut Ui) {
        let ctx = ui.ctx().clone();
        ui.horizontal_centered(|ui| {
            let search_id = ui.make_persistent_id("search");
            if ui.input_mut(|input| input.consume_key(egui::Modifiers::COMMAND, egui::Key::K)) {
                ui.memory_mut(|memory| memory.request_focus(search_id));
            }
            let search = ui.add(
                egui::TextEdit::singleline(&mut self.query)
                    .id(search_id)
                    .desired_width(ui.available_width().min(360.0))
                    .hint_text(self.strings.get("search_music")),
            );
            let enter =
                search.lost_focus() && ui.input(|input| input.key_pressed(egui::Key::Enter));
            let query = self.query.trim();
            let search_button = ui.add_enabled(
                !query.is_empty(),
                egui::Button::new(self.strings.get("search")),
            );
            if !query.is_empty() && (search_button.clicked() || enter) {
                self.page = Page::Search(query.to_owned());
                self.load_results(&ctx);
            }
        });
    }

    fn content(&mut self, ui: &mut Ui) {
        let ctx = ui.ctx().clone();
        match &self.page {
            Page::Home => {
                ui.heading(self.strings.get("new_releases"));
                match &self.home {
                    Some(Ok(albums)) if albums.is_empty() => {
                        ui.label(self.strings.get("search_no_results"));
                    }
                    Some(Ok(albums)) => {
                        if let Some(page) = self.release_cards(ui, albums) {
                            self.page = page;
                            self.load_results(&ctx);
                        }
                    }
                    Some(Err(_)) => {
                        ui.label(self.strings.get("error_occurred"));
                        if ui.button(self.strings.get("retry")).clicked() {
                            self.load_home(&ctx);
                        }
                    }
                    None => {
                        ui.label(self.strings.get("loading"));
                    }
                }
            }
            Page::Queue => {
                ui.heading(self.strings.get("queue"));
                if self.queue.is_empty() {
                    ui.label(self.strings.get("top_playlist_empty"));
                }
                if let Some(index) = track_list(ui, &self.queue, self.current) {
                    self.play(&ctx, index);
                }
            }
            Page::Search(title) | Page::Album { title, .. } => {
                ui.heading(title);
                match &self.results {
                    Some(Ok(tracks)) if tracks.is_empty() => {
                        ui.label(self.strings.get("search_no_results"));
                    }
                    Some(Ok(tracks)) => {
                        if let Some(index) = track_list(ui, tracks, None) {
                            self.queue.clone_from(tracks);
                            self.play(&ctx, index);
                        }
                    }
                    Some(Err(_)) => {
                        ui.label(self.strings.get("error_occurred"));
                        if ui.button(self.strings.get("retry")).clicked() {
                            self.load_results(&ctx);
                        }
                    }
                    None => {
                        ui.label(self.strings.get("loading"));
                    }
                }
            }
        }
    }

    fn release_cards(&self, ui: &mut Ui, albums: &[AlbumItem]) -> Option<Page> {
        egui::ScrollArea::horizontal()
            .show(ui, |ui| {
                ui.horizontal_top(|ui| {
                    for album in albums {
                        let title = ui
                            .vertical(|ui| {
                                ui.set_width(152.0);
                                let texture = self.covers.get(&album.id).and_then(Option::as_ref);
                                if let Some(texture) = texture {
                                    ui.add(
                                        egui::Image::new((texture.id(), egui::vec2(152.0, 152.0)))
                                            .corner_radius(10.0),
                                    );
                                } else {
                                    ui.allocate_space(egui::vec2(152.0, 152.0));
                                }
                                ui.add(
                                    egui::Button::new(egui::RichText::new(&album.name).strong())
                                        .truncate()
                                        .frame(false),
                                )
                                .on_hover_text(&album.name)
                            })
                            .inner;
                        if title.clicked() {
                            return Some(Page::Album {
                                id: album.id.clone(),
                                title: album.name.clone(),
                            });
                        }
                    }
                    None
                })
                .inner
            })
            .inner
    }

    fn request_covers(&mut self, ctx: &Context) {
        let (Some(Ok(albums)), Some(music), Page::Home) = (&self.home, &self.music, &self.page)
        else {
            return;
        };
        for album in albums.iter().take(20) {
            if self.cover_requests.len() >= 4 {
                break;
            }
            if self.covers.contains_key(&album.id) || self.cover_requests.contains_key(&album.id) {
                continue;
            }
            let Some(cover) = album
                .cover
                .iter()
                .min_by_key(|cover| cover.width.abs_diff(192))
            else {
                continue;
            };
            let (music, url) = (music.clone(), cover.url.clone());
            self.cover_requests.insert(
                album.id.clone(),
                Request::start(&self.runtime, ctx, async move { music.cover(&url).await }),
            );
        }
    }

    fn transport(&mut self, ui: &mut Ui) {
        let Some(index) = self.current else {
            return;
        };
        let ctx = ui.ctx().clone();
        let track = &self.queue[index];
        ui.label(egui::RichText::new(&track.title).strong());
        if !track.artist.is_empty() {
            ui.label(&track.artist);
        }
        if self.pending.is_some() {
            ui.label(self.strings.get("loading"));
        } else if self.playback_failed {
            ui.label(self.strings.get("playback_unable_to_play_queued_track"));
        }
        ui.horizontal_wrapped(|ui| {
            if ui.button(self.strings.get("previous")).clicked() {
                let position = self
                    .output
                    .as_ref()
                    .map_or(Duration::ZERO, |output| output.player.get_pos());
                match previous(index, self.queue.len(), self.repeat, position) {
                    Previous::Select(index) => self.play(&ctx, index),
                    Previous::Restart => {
                        if let Some(output) = &self.output {
                            self.playback_failed = output.player.try_seek(Duration::ZERO).is_err();
                        } else {
                            self.play(&ctx, index);
                        }
                    }
                }
            }
            let paused = self
                .output
                .as_ref()
                .is_none_or(|output| output.player.is_paused());
            let action = self.strings.get(if paused { "play" } else { "pause" });
            if ui
                .add_enabled(self.pending.is_none(), egui::Button::new(action))
                .clicked()
            {
                if let Some(output) = &self.output {
                    if paused {
                        output.player.play();
                    } else {
                        output.player.pause();
                    }
                } else {
                    self.play(&ctx, index);
                }
            }
            let next = next_index(index, self.queue.len(), self.repeat, false);
            if ui
                .add_enabled(next.is_some(), egui::Button::new(self.strings.get("next")))
                .clicked()
                && let Some(next) = next
            {
                self.play(&ctx, next);
            }
            let repeat_label = self.strings.get(match self.repeat {
                RepeatMode::Off => "repeat_mode_off",
                RepeatMode::All => "repeat_mode_all",
                RepeatMode::One => "repeat_mode_one",
            });
            if ui
                .selectable_label(self.repeat != RepeatMode::Off, repeat_label)
                .clicked()
            {
                self.repeat = self.repeat.cycle();
            }
            if ui
                .add(
                    egui::Slider::new(&mut self.volume, 0.0..=1.0)
                        .text(self.strings.get("volume"))
                        .show_value(false),
                )
                .changed()
                && let Some(output) = &self.output
            {
                output.player.set_volume(self.volume);
            }
            if ui
                .selectable_label(self.lyrics_open, self.strings.get("lyrics"))
                .clicked()
            {
                self.lyrics_open = !self.lyrics_open;
                if self.lyrics_open {
                    self.load_lyrics(&ctx);
                } else {
                    self.lyrics_request = None;
                }
            }
        });
        if let Some(output) = &self.output
            && let Some(duration) = output.duration.filter(|duration| !duration.is_zero())
        {
            let mut position = self
                .seek_preview
                .unwrap_or_else(|| output.player.get_pos().as_secs_f64())
                .min(duration.as_secs_f64());
            let seek = ui
                .horizontal(|ui| {
                    ui.label(format_duration((position * 1000.0) as i64, false));
                    let seek = ui.add(
                        egui::Slider::new(&mut position, 0.0..=duration.as_secs_f64())
                            .text(self.strings.get("cd_playback_position"))
                            .show_value(false),
                    );
                    ui.label(format_duration(
                        i64::try_from(duration.as_millis()).unwrap_or(i64::MAX),
                        false,
                    ));
                    seek
                })
                .inner;
            if seek.dragged() {
                self.seek_preview = Some(position);
            } else if seek.drag_stopped() || seek.changed() {
                self.seek_preview = None;
                if output
                    .player
                    .try_seek(Duration::from_secs_f64(position))
                    .is_err()
                {
                    self.playback_failed = true;
                }
            }
        }
    }

    fn show_lyrics(&mut self, ui: &mut Ui) {
        ui.heading(self.strings.get("lyrics"));
        match &self.lyrics {
            Some(Ok(Some(text))) => {
                ui.label(text);
            }
            Some(Ok(None)) => {
                ui.label(self.strings.get("no_lyrics_for_this_track"));
            }
            Some(Err(_)) => {
                ui.label(self.strings.get("error_occurred"));
                if ui.button(self.strings.get("retry")).clicked() {
                    self.load_lyrics(&ui.ctx().clone());
                }
            }
            None => {
                ui.label(self.strings.get("lyrics_providers_loading"));
            }
        }
    }
}

impl eframe::App for Desktop {
    fn update(&mut self, ctx: &Context, _frame: &mut eframe::Frame) {
        self.receive(ctx);
        self.request_covers(ctx);
        egui::TopBottomPanel::top("search")
            .exact_height(54.0)
            .show(ctx, |ui| self.search_bar(ui));
        if self.current.is_some() {
            egui::TopBottomPanel::bottom("transport").show(ctx, |ui| self.transport(ui));
        }
        egui::SidePanel::left("navigation")
            .exact_width(104.0)
            .resizable(false)
            .show(ctx, |ui| self.navigation(ui));
        if self.lyrics_open {
            egui::SidePanel::right("lyrics")
                .exact_width(256.0)
                .resizable(false)
                .show(ctx, |ui| {
                    egui::ScrollArea::vertical().show(ui, |ui| self.show_lyrics(ui))
                });
        }
        egui::CentralPanel::default()
            .frame(
                egui::Frame::central_panel(&ctx.style())
                    .inner_margin(16.0)
                    .corner_radius(egui::CornerRadius::same(12)),
            )
            .show(ctx, |ui| {
                egui::ScrollArea::vertical().show(ui, |ui| self.content(ui));
            });
    }
}

fn track_list(ui: &mut Ui, tracks: &[Track], current: Option<usize>) -> Option<usize> {
    for (index, track) in tracks.iter().enumerate() {
        let label = if track.artist.is_empty() {
            track.title.clone()
        } else {
            format!("{} · {}", track.title, track.artist)
        };
        let button = egui::Button::selectable(current == Some(index), label)
            .right_text(format_queue_duration(track.duration_ms))
            .truncate()
            .min_size(egui::vec2(ui.available_width(), 44.0));
        let response = ui.add(button).on_hover_text(&track.title);
        if response.clicked() {
            return Some(index);
        }
    }
    None
}

fn rail_button(ui: &mut Ui, name: &str, active: bool) -> bool {
    let button = egui::Button::selectable(active, name)
        .truncate()
        .corner_radius(14.0)
        .min_size(egui::vec2(ui.available_width(), 44.0));
    ui.add(button).on_hover_text(name).clicked()
}

fn configure_style(ctx: &Context) {
    ctx.options_mut(|options| options.fallback_theme = egui::Theme::Light);
    let mut fonts = egui::FontDefinitions::default();
    fonts.font_data.insert(
        "Poppins".into(),
        egui::FontData::from_static(include_bytes!(
            "../../../shared/src/commonMain/composeResources/font/natune_poppins.ttf"
        ))
        .into(),
    );
    fonts
        .families
        .entry(egui::FontFamily::Proportional)
        .or_default()
        .insert(0, "Poppins".into());
    add_system_font_fallback(&mut fonts);
    ctx.set_fonts(fonts);
    ctx.all_styles_mut(|style| {
        let dark = style.visuals.dark_mode;
        style.visuals.panel_fill = if dark {
            egui::Color32::from_rgb(19, 24, 20)
        } else {
            egui::Color32::from_rgb(243, 248, 240)
        };
        style.visuals.selection.bg_fill = if dark {
            egui::Color32::from_rgb(49, 79, 57)
        } else {
            egui::Color32::from_rgb(204, 230, 205)
        };
        style.visuals.selection.stroke.color = if dark {
            egui::Color32::WHITE
        } else {
            egui::Color32::from_rgb(25, 54, 34)
        };
        style.spacing.item_spacing = egui::vec2(10.0, 8.0);
        style.spacing.interact_size.y = 36.0;
        style
            .text_styles
            .insert(egui::TextStyle::Heading, egui::FontId::proportional(23.0));
    });
}

fn add_system_font_fallback(fonts: &mut egui::FontDefinitions) {
    use fontdb::Family::Name;

    let mut system = fontdb::Database::new();
    system.load_system_fonts();
    let families = [
        Name("Noto Sans CJK SC"),
        Name("Noto Sans CJK JP"),
        Name("PingFang SC"),
        Name("Microsoft YaHei"),
        Name("Yu Gothic"),
    ];
    let Some(face) = system.query(&fontdb::Query {
        families: &families,
        ..Default::default()
    }) else {
        return;
    };
    let Some(data) = system.with_face_data(face, |bytes, index| {
        let mut data = egui::FontData::from_owned(bytes.to_vec());
        data.index = index;
        data
    }) else {
        return;
    };
    let fallback = "system-cjk".to_owned();
    fonts.font_data.insert(fallback.clone(), data.into());
    fonts
        .families
        .entry(egui::FontFamily::Proportional)
        .or_default()
        .push(fallback);
}

fn provider_error() -> std::io::Error {
    std::io::Error::other("music provider is unavailable")
}
