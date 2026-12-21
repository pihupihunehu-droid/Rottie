//! Undo/redo stack + temporary drag transactions.
//! Pattern inspired by Theatre's `transaction` / `tempTransaction` (recapture on move).

#[derive(Clone, Debug)]
pub struct History<T> {
    past: Vec<(T, T)>,   // (before, after)
    future: Vec<(T, T)>, // (before, after) for redo
    current: T,
    limit: usize,
}

impl<T: Clone> History<T> {
    pub fn new(current: T, limit: usize) -> Self {
        Self { past: Vec::new(), future: Vec::new(), current, limit }
    }

    pub fn current(&self) -> &T {
        &self.current
    }

    pub fn commit(&mut self, next: T) {
        self.past.push((self.current.clone(), next.clone()));
        if self.past.len() > self.limit {
            self.past.remove(0);
        }
        self.future.clear(); // new edit drops the redo tail
        self.current = next;
    }

    pub fn undo(&mut self) -> bool {
        if let Some((before, after)) = self.past.pop() {
            self.future.push((before.clone(), after));
            self.current = before;
            true
        } else {
            false
        }
    }

    pub fn redo(&mut self) -> bool {
        if let Some((before, after)) = self.future.pop() {
            self.past.push((before, after.clone()));
            self.current = after;
            true
        } else {
            false
        }
    }

    pub fn can_undo(&self) -> bool {
        !self.past.is_empty()
    }

    pub fn can_redo(&self) -> bool {
        !self.future.is_empty()
    }
}

/// Scratch state for a drag: recapture every move, commit only once on release.
pub struct Scrub<T> {
    original: T,
    working: T,
}

impl<T: Clone> Scrub<T> {
    pub fn new(base: T) -> Self {
        Self { original: base.clone(), working: base }
    }

    pub fn update(&mut self, next: T) {
        self.working = next;
    }

    pub fn working(&self) -> &T {
        &self.working
    }

    pub fn original(&self) -> &T {
        &self.original
    }

    pub fn commit(self, history: &mut History<T>) {
        history.commit(self.working);
    }

    pub fn discard(self) {
        // Nothing to restore: history was never touched.
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn undo_redo_round_trip() {
        let mut h = History::new(0, 10);
        h.commit(1);
        h.commit(2);
        assert_eq!(*h.current(), 2);
        assert!(h.undo());
        assert_eq!(*h.current(), 1);
        assert!(h.undo());
        assert_eq!(*h.current(), 0);
        assert!(h.redo());
        assert_eq!(*h.current(), 1);
    }

    #[test]
    fn new_edit_drops_redo_tail() {
        let mut h = History::new(0, 10);
        h.commit(1);
        h.undo();
        assert!(h.can_redo());
        h.commit(9);
        assert!(!h.can_redo());
        assert_eq!(*h.current(), 9);
    }

    #[test]
    fn scrub_commits_once_and_discard_is_noop() {
        let mut h = History::new(0, 10);
        let mut s = Scrub::new(0);
        s.update(5);
        s.update(6);
        assert_eq!(*h.current(), 0); // still untouched
        s.commit(&mut h);
        assert_eq!(*h.current(), 6);
        assert!(h.undo());
        assert_eq!(*h.current(), 0);

        Scrub::new(0).discard();
        assert_eq!(*h.current(), 0);
    }
}
