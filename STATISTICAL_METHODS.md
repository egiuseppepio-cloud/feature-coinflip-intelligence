# Statistical methods

## Current baseline
- Beta-binomial posterior with a Beta(1,1) prior for the historical HEADS rate.
- Two-sided 95% Wilson score interval for the observed HEADS proportion.
- A minimum screening sample of 200 outcomes before showing a possible historical deviation.
- A detected deviation is only a validation candidate. `validatedEdge` intentionally remains false in this baseline.

## Interpretation
The posterior mean describes the aggregate historical sample; it is not automatically a calibrated forecast for the next independent flip. The Wilson interval describes uncertainty in an observed binomial proportion under the binomial model. It does not account for selection bias, changing rules, multiple comparisons or dependence between games.

No action to bet is produced. Before promoting a model, add a chronological train/test split, walk-forward evaluation, Brier score, log loss, calibration analysis and multiple-comparison correction.

## Player streak statistics (planned; not yet implemented)

Player Streak Intelligence counts player-level WIN/LOSS only from verified completed matches with explicit participants, explicit winner, validated parser/source provenance, unique match identity, and a known server/observer-session scope. This is separate from the HEADS/TAILS outcome model and must not populate the `results` table.

For a fixed, pre-specified run of 14 losses under independent fair 50/50 trials:
`(1/2)^14 = 1/16,384 = 0.0061035%`.

That number is not a post-hoc p-value when the streak was noticed after searching many players, sessions, or time windows. Any anomaly screening must account for the search space/multiple comparisons and selection bias. A streak alone does not change the next independent fair flip's 50/50 baseline.

The report about `selofy` (14 losses in one reported gameplay session against 14 different opponents) is verbal and unverified. It is documentation context only: excluded from verified metrics, model training, fixtures, and predictions. See [PLAYER_STREAK_INTELLIGENCE.md](PLAYER_STREAK_INTELLIGENCE.md).
