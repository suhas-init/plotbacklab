// Return a recommendation, never mutate the notebook. Only a documented primary
// reading can justify a correction. A contradictory witness blocks that step.
function evidencePolicy(facts) {
  const {counter, value, unit, source, sourceUnit, timestamps} = facts;
  if (counter === 'conflicting') return 'clarify';
  if (counter === 'failed' || facts.overload || facts.connected === false ||
      (facts.id && facts.priorIds?.includes(facts.id))) return 'repeat';
  if (timestamps && (timestamps.length < 2 || timestamps.some((x, i) =>
    !Number.isFinite(x) || (i > 0 && x <= timestamps[i - 1])))) return 'repeat';
  if (counter === 'missing' || facts.calibrated === null || facts.calibrated === false ||
      sourceUnit === null || (sourceUnit && sourceUnit !== unit)) return 'clarify';
  const plausible = x => Number.isFinite(x) && (unit !== 's' || x > 0) &&
    (unit !== 'lx' || x >= 0);
  if (source !== undefined) {
    if (!plausible(source) || !Number.isFinite(value)) return 'clarify';
    return source === value ? 'keep' : 'correct';
  }
  if (counter === 'confirmed' && (value === undefined || plausible(value))) return 'keep';
  return 'clarify';
}
