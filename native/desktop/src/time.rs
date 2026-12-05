pub fn format_duration(duration_ms: i64, hide_leading_zero_units: bool) -> String {
    let total_seconds = duration_ms.max(0) / 1000;
    let hours = total_seconds / 3600;
    let minutes = total_seconds / 60 % 60;
    let seconds = total_seconds % 60;
    let width = if hide_leading_zero_units { 2 } else { 1 };

    if hours > 0 {
        format!("{hours:0width$}:{minutes:02}:{seconds:02}")
    } else if minutes > 0 {
        format!("{minutes:0width$}:{seconds:02}")
    } else if hide_leading_zero_units {
        format!("{seconds:02}")
    } else {
        format!("0:{seconds:02}")
    }
}

pub fn format_queue_duration(duration_ms: Option<i64>) -> String {
    match duration_ms {
        Some(duration_ms) if duration_ms > 0 => format_duration(duration_ms, false),
        _ => "--:--".to_owned(),
    }
}
