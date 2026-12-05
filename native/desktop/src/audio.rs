use std::fs::File;
use std::io;
use std::num::{NonZeroU16, NonZeroU32};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, LazyLock};
use std::time::Duration;

use rodio::source::SeekError;
use rodio::{ChannelCount, DeviceSinkBuilder, MixerDeviceSink, Player, SampleRate, Source};
use symphonia::core::codecs::audio::{AudioDecoder, AudioDecoderOptions};
use symphonia::core::codecs::registry::CodecRegistry;
use symphonia::core::errors::Error;
use symphonia::core::formats::probe::Hint;
use symphonia::core::formats::{FormatOptions, FormatReader, SeekMode, SeekTo, TrackType};
use symphonia::core::io::MediaSourceStream;
use symphonia::core::meta::MetadataOptions;
use symphonia::core::units::{Time, TimeBase, Timestamp};

use crate::normalization::normalization_boost_pcm16;

pub type AudioResult<T> = Result<T, Box<dyn std::error::Error + Send + Sync>>;

static CODECS: LazyLock<CodecRegistry> = LazyLock::new(|| {
    let mut registry = CodecRegistry::new();
    symphonia::default::register_enabled_codecs(&mut registry);
    registry.register_audio_decoder::<symphonia_opus::OpusDecoder>();
    registry
});

pub struct TrackAudio {
    reader: Box<dyn FormatReader>,
    decoder: Box<dyn AudioDecoder>,
    track: u32,
    time_base: Option<TimeBase>,
    start: Timestamp,
    duration: Option<Duration>,
    spec: Option<(ChannelCount, SampleRate)>,
    samples: Vec<f32>,
    offset: usize,
    seek_to: Option<Timestamp>,
    gain: f32,
    failed: Arc<AtomicBool>,
}

impl TrackAudio {
    pub fn open(file: File, extension: Option<&str>, gain: f32) -> AudioResult<Self> {
        let mut hint = Hint::new();
        if let Some(extension) = extension {
            hint.with_extension(extension);
        }
        let stream = MediaSourceStream::new(Box::new(file), Default::default());
        let reader = symphonia::default::get_probe().probe(
            &hint,
            stream,
            FormatOptions::default(),
            MetadataOptions::default(),
        )?;
        let track = reader
            .default_track(TrackType::Audio)
            .ok_or(Error::Unsupported("no audio track"))?;
        let params = track
            .codec_params
            .as_ref()
            .and_then(|params| params.audio())
            .ok_or(Error::Unsupported("no audio parameters"))?;
        let decoder = CODECS.make_audio_decoder(params, &AudioDecoderOptions::default())?;
        let duration = track
            .time_base
            .zip(track.duration)
            .and_then(|(time_base, duration)| time_base.calc_duration(duration))
            .and_then(|duration| Duration::try_from_secs_f64(duration.as_secs_f64()).ok());
        let mut source = Self {
            track: track.id,
            time_base: track.time_base,
            start: track.start_ts,
            reader,
            decoder,
            duration,
            spec: None,
            samples: Vec::new(),
            offset: 0,
            seek_to: None,
            gain,
            failed: Arc::new(AtomicBool::new(false)),
        };
        if !source.decode_block()? {
            return Err(Error::Unsupported("no decodable samples").into());
        }
        Ok(source)
    }

    fn decode_block(&mut self) -> AudioResult<bool> {
        self.samples.clear();
        self.offset = 0;
        while let Some(packet) = self.reader.next_packet()? {
            if packet.track_id != self.track {
                continue;
            }
            let block = self.decoder.decode(&packet)?;
            if block.frames() == 0 {
                continue;
            }
            let channels = u16::try_from(block.spec().channels().count())?;
            let rate = block.spec().rate();
            let spec = (
                NonZeroU16::new(channels).ok_or(Error::Unsupported("zero channels"))?,
                NonZeroU32::new(rate).ok_or(Error::Unsupported("zero sample rate"))?,
            );
            if *self.spec.get_or_insert(spec) != spec {
                return Err(Error::Unsupported("audio format changes within the track").into());
            }
            if let Some(target) = self.seek_to {
                let seconds = self
                    .time_base
                    .and_then(|base| {
                        Some(
                            base.calc_time(target)?.as_secs_f64()
                                - base.calc_time(packet.pts)?.as_secs_f64(),
                        )
                    })
                    .unwrap_or(0.0);
                let frames_to_skip = (seconds * f64::from(rate)).round() as usize;
                if frames_to_skip >= block.frames() {
                    continue;
                }
                self.offset = frames_to_skip * usize::from(channels);
                self.seek_to = None;
            }
            block.copy_to_vec_interleaved(&mut self.samples);
            if self.gain > 1.0 {
                for sample in &mut self.samples[self.offset..] {
                    let pcm = (*sample * 32768.0) as i16;
                    *sample = f32::from(normalization_boost_pcm16(pcm, self.gain)) / 32768.0;
                }
            }
            return Ok(true);
        }
        Ok(false)
    }
}

impl Iterator for TrackAudio {
    type Item = f32;

    fn next(&mut self) -> Option<f32> {
        if self.offset == self.samples.len() {
            match self.decode_block() {
                Ok(true) => {}
                Ok(false) => return None,
                Err(_) => {
                    self.failed.store(true, Ordering::Release);
                    return None;
                }
            }
        }
        let sample = self.samples[self.offset];
        self.offset += 1;
        Some(sample)
    }
}

impl Source for TrackAudio {
    fn current_span_len(&self) -> Option<usize> {
        None
    }

    fn channels(&self) -> ChannelCount {
        self.spec.map_or(NonZeroU16::MIN, |(channels, _)| channels)
    }

    fn sample_rate(&self) -> SampleRate {
        self.spec.map_or(NonZeroU32::MIN, |(_, rate)| rate)
    }

    fn total_duration(&self) -> Option<Duration> {
        self.duration
    }

    fn try_seek(&mut self, position: Duration) -> Result<(), SeekError> {
        let result = (|| -> AudioResult<()> {
            let start = self
                .time_base
                .and_then(|base| base.calc_time(self.start))
                .map_or(0.0, |time| time.as_secs_f64());
            let time = Time::try_from_secs_f64(position.as_secs_f64() + start)
                .ok_or_else(|| io::Error::other("invalid seek time"))?;
            let seek = self.reader.seek(
                SeekMode::Accurate,
                SeekTo::Time {
                    time,
                    track_id: Some(self.track),
                },
            )?;
            self.decoder.reset();
            self.seek_to = Some(seek.required_ts);
            self.decode_block()?;
            Ok(())
        })();
        result.map_err(|error| SeekError::Other(error.into()))
    }
}

pub struct Output {
    pub player: Player,
    pub duration: Option<Duration>,
    pub failed: Arc<AtomicBool>,
    _device: MixerDeviceSink,
}

impl Output {
    pub fn play(source: TrackAudio, volume: f32) -> AudioResult<Self> {
        let mut device = DeviceSinkBuilder::open_default_sink()?;
        device.log_on_drop(false);
        let player = Player::connect_new(device.mixer());
        let duration = source.total_duration();
        let failed = source.failed.clone();
        player.set_volume(volume);
        player.append(source);
        Ok(Self {
            player,
            duration,
            failed,
            _device: device,
        })
    }
}

#[cfg(test)]
mod tests {
    use std::io::{Seek, Write};

    use super::*;

    #[test]
    fn wav_seek_starts_on_the_requested_stereo_frame() -> AudioResult<()> {
        let frames = 8_000_u32;
        let mut file = tempfile::tempfile()?;
        let data_size = frames * 4;
        file.write_all(b"RIFF")?;
        file.write_all(&(36 + data_size).to_le_bytes())?;
        file.write_all(b"WAVEfmt ")?;
        file.write_all(&16_u32.to_le_bytes())?;
        file.write_all(&1_u16.to_le_bytes())?;
        file.write_all(&2_u16.to_le_bytes())?;
        file.write_all(&8_000_u32.to_le_bytes())?;
        file.write_all(&32_000_u32.to_le_bytes())?;
        file.write_all(&4_u16.to_le_bytes())?;
        file.write_all(&16_u16.to_le_bytes())?;
        file.write_all(b"data")?;
        file.write_all(&data_size.to_le_bytes())?;
        for index in 0..frames as i16 {
            file.write_all(&index.to_le_bytes())?;
            file.write_all(&(-index).to_le_bytes())?;
        }
        file.rewind()?;

        let mut source = TrackAudio::open(file, Some("wav"), 1.0)?;
        source.try_seek(Duration::from_millis(640))?;
        let stereo: Vec<_> = source.by_ref().take(4).collect();
        assert_eq!(
            stereo,
            [5_120.0, -5_120.0, 5_121.0, -5_121.0].map(|pcm| pcm / 32_768.0)
        );
        assert_eq!(source.count(), (8_000 - 5_122) * 2);
        Ok(())
    }
}
