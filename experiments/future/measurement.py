"""Offline design experiment. No sensor or OCR access."""
from math import isfinite
from statistics import median


def tilt(reference, measured, *, max_spread):
    """Return raw, reference offset and corrected degrees for a level fixture."""
    reference = tuple(reference)
    if len(reference) < 3 or not all(map(isfinite, (*reference, measured, max_spread))):
        raise ValueError("Need three finite reference samples and finite inputs")
    if max_spread < 0 or max(reference) - min(reference) > max_spread:
        raise ValueError("Repeat the reference")
    offset = median(reference)
    return measured, offset, measured - offset


def display_preview(frames):
    """Input is a sequence of (literal decimal string, unit) OCR candidates."""
    import re
    recent = frames[-3:]
    if len(recent) != 3 or any(row != recent[0] for row in recent):
        return None
    value, unit = recent[0]
    if unit != "g" or not re.fullmatch(r"[0-9]+(?:[.][0-9]+)?", value):
        return None
    return f"Confirm {value} grams"
