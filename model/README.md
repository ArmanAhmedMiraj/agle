# agle_text_v1

Small on-device text model for Agle (abuse, sexual harassment, threat) in Bangla and Banglish.

- Features: character 2, 3 and 4-grams, FNV-1a hashed into 65,536 buckets, L2-normalised
- Model: one logistic regression per label (scikit-learn), thresholds tuned on a validation split
- Size: 768 KB (`app/src/main/assets/agle_text_v1.bin`), runs fully on the phone
- Data: Bangla Multilabel Cyberbully, Sexual Harassment, Threat and Spam Detection Dataset (Mendeley Data, CC BY 4.0), deduplicated, plus a small set of invented Banglish examples written for this project
- Test results: see `report.json` (Bangla test set of 1,021 comments; the Banglish test set is tiny and templated, so treat it as a smoke test only)

Retrain: `python train_agle.py "path/to/Multilablel Cyberbully Data.csv"`
