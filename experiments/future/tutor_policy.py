"""Decision table only. No model, inference or performance detection."""
from enum import Enum


class Route(Enum):
    LOCKED = "locked"
    ABSTAIN = "no supporting source"
    CALCULATE = "deterministic calculation"
    READ = "read passage"
    EXPLAIN = "request grounded explanation"


def route(*, locked, question, has_source, requested, model_state):
    if locked:
        return Route.LOCKED
    if question == "measurement":
        return Route.CALCULATE
    if question != "concept" or not has_source:
        return Route.ABSTAIN
    if requested and model_state == "available":
        return Route.EXPLAIN
    return Route.READ
