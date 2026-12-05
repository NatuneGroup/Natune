use std::time::Duration;

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum RepeatMode {
    Off,
    All,
    One,
}

impl RepeatMode {
    pub fn cycle(self) -> Self {
        match self {
            Self::Off => Self::All,
            Self::All => Self::One,
            Self::One => Self::Off,
        }
    }
}

pub enum Previous {
    Select(usize),
    Restart,
}

// Finite queue actions from PlaybackQueuePolicy.kt and PlayerState.kt on dev.
pub fn next_index(current: usize, len: usize, repeat: RepeatMode, ended: bool) -> Option<usize> {
    if ended && repeat == RepeatMode::One {
        Some(current)
    } else if current + 1 < len {
        Some(current + 1)
    } else if repeat == RepeatMode::All {
        Some(0)
    } else {
        None
    }
}

pub fn previous(current: usize, len: usize, repeat: RepeatMode, position: Duration) -> Previous {
    if position.as_millis() > 3_000 {
        return Previous::Restart;
    }
    if let Some(index) = current.checked_sub(1) {
        Previous::Select(index)
    } else if len > 1 && repeat == RepeatMode::All {
        Previous::Select(len - 1)
    } else {
        Previous::Restart
    }
}
