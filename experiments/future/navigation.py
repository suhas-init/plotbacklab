"""Single-session receiver policy for synthetic events, without Bluetooth."""
from dataclasses import dataclass


@dataclass
class Receiver:
    session: str
    last_step: int
    step: int = 0
    sequence: int = 0
    active: bool = True

    def receive(self, session, sequence, action):
        if not self.active or not self.session or session != self.session:
            return "closed"
        if action not in ("next", "back") or type(sequence) is not int or sequence < 1:
            return "invalid"
        if sequence <= self.sequence:
            return "duplicate"
        if sequence != self.sequence + 1:
            return "gap"
        target = self.step + (1 if action == "next" else -1)
        self.sequence = sequence
        if not 0 <= target <= self.last_step:
            return "boundary"
        self.step = target
        return "moved"
