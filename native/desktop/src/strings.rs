type Catalog = &'static [(&'static str, &'static str)];

static CATALOGS: &[(&str, Catalog)] = include!(concat!(env!("OUT_DIR"), "/strings.rs"));

pub struct Strings {
    localized: Vec<Catalog>,
}

impl Strings {
    pub fn for_system() -> Self {
        let localized = sys_locale::get_locales()
            .flat_map(|locale| {
                let mut locale = locale.to_ascii_lowercase().replace('_', "-");
                let mut candidates = vec![locale.clone()];
                while let Some(separator) = locale.rfind('-') {
                    locale.truncate(separator);
                    candidates.push(locale.clone());
                }
                candidates
            })
            .filter_map(|locale| find_catalog(&locale))
            .chain(find_catalog(""))
            .collect();
        Self { localized }
    }

    pub fn get(&self, key: &str) -> &'static str {
        self.localized
            .iter()
            .find_map(|catalog| {
                let index = catalog.binary_search_by_key(&key, |(name, _)| *name).ok()?;
                Some(catalog[index].1)
            })
            .unwrap_or_else(|| panic!("unregistered string resource: {key}"))
    }
}

fn find_catalog(locale: &str) -> Option<Catalog> {
    let index = CATALOGS
        .binary_search_by_key(&locale, |(tag, _)| *tag)
        .ok()?;
    Some(CATALOGS[index].1)
}
