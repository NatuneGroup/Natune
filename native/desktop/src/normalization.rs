pub fn normalization_boost_pcm16(sample: i16, gain: f32) -> i16 {
    if gain <= 1.0 {
        return sample;
    }

    let boosted = f64::from(sample) / 32768.0 * f64::from(gain);
    let magnitude = boosted.abs();
    let limited = if magnitude <= 0.9 {
        boosted
    } else {
        boosted.signum() * (0.9 + 0.1 * ((magnitude - 0.9) / 0.1).tanh())
    };
    (limited * 32768.0) as i16
}
