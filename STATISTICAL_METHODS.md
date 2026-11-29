# Statistical methods

## Current baseline
- Beta-binomial posterior with a Beta(1,1) prior for the historical HEADS rate.
- Two-sided 95% Wilson score interval for the observed HEADS proportion.
- A minimum screening sample of 200 outcomes before showing a possible historical deviation.
- A detected deviation is only a validation candidate. `validatedEdge` intentionally remains false in this baseline.

## Interpretation
The posterior mean describes the aggregate historical sample; it is not automatically a calibrated forecast for the next independent flip. The Wilson interval describes uncertainty in an observed binomial proportion under the binomial model. It does not account for selection bias, changing rules, multiple comparisons or dependence between games.

No action to bet is produced. Before promoting a model, add a chronological train/test split, walk-forward evaluation, Brier score, log loss, calibration analysis and multiple-comparison correction.
