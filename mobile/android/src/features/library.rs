use std::ops::{Deref, DerefMut};

const STORAGE_KEY: &str = "stream-tube-mobile";

#[derive(Clone, Debug, Default)]
pub struct Library(pub ytrust_mobile_core::library::Library);

impl Deref for Library {
    type Target = ytrust_mobile_core::library::Library;

    fn deref(&self) -> &Self::Target {
        &self.0
    }
}

impl DerefMut for Library {
    fn deref_mut(&mut self) -> &mut Self::Target {
        &mut self.0
    }
}

impl Library {
    pub fn load() -> rustferry::Result<Self> {
        Ok(Self(rustferry::storage::get(STORAGE_KEY)?.unwrap_or_default()))
    }

    pub fn write(&self) -> rustferry::Result<()> {
        rustferry::storage::set(STORAGE_KEY, &self.0)
    }
}
