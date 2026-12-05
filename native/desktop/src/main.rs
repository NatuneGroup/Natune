mod audio;
mod desktop;
mod music;
mod normalization;
mod queue;
mod strings;
mod time;

use std::env;
use std::fs::File;
use std::io;
use std::path::{Path, PathBuf};
use std::process::ExitCode;
use std::sync::atomic::Ordering;

use audio::{AudioResult, Output, TrackAudio};

fn main() -> ExitCode {
    match run() {
        Ok(()) => ExitCode::SUCCESS,
        Err(error) => {
            eprintln!("natune-desktop: {error}");
            ExitCode::FAILURE
        }
    }
}

fn run() -> AudioResult<()> {
    let mut args = env::args_os().skip(1);
    match args.next() {
        Some(command) if command == "--check-playback" => {
            let (Some(path), None) = (args.next(), args.next()) else {
                return Err(io::Error::other("usage: natune-desktop --check-playback FILE").into());
            };
            check_playback(Path::new(&path))
        }
        first => desktop::launch(first.into_iter().chain(args).map(PathBuf::from).collect()),
    }
}

fn check_playback(path: &Path) -> AudioResult<()> {
    let file = File::open(path)?;
    let extension = path.extension().and_then(|extension| extension.to_str());
    let source = TrackAudio::open(file, extension, 1.0)?;
    let output = Output::play(source, 1.0)?;
    output.player.sleep_until_end();
    if output.failed.load(Ordering::Acquire) {
        return Err(io::Error::other("could not decode the rest of the audio track").into());
    }
    Ok(())
}
