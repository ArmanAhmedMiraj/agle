"""Train Agle's small on-device text model (char n-gram hashing + logistic regression).

The same featurizer is reimplemented in Kotlin (AgleTextModel.kt); both must match exactly.
"""
import json, random, re, struct, sys
import numpy as np, pandas as pd
from scipy.sparse import csr_matrix
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import precision_recall_fscore_support

BUCKETS = 1 << 16
NGRAMS = (2, 3, 4)
LABELS = ["abuse", "sexual", "threat"]
random.seed(7); np.random.seed(7)


def normalize(text: str) -> str:
    t = text.lower()
    t = re.sub(r"[^a-z0-9ঀ-৿]+", " ", t)
    t = re.sub(r"\s+", " ", t).strip()
    return " " + t + " "


def fnv1a(s: str) -> int:
    h = 0x811C9DC5
    for b in s.encode("utf-8"):
        h ^= b
        h = (h * 0x01000193) & 0xFFFFFFFF
    return h


def features(text: str) -> dict:
    t = normalize(text)
    feats = {}
    for n in NGRAMS:
        for i in range(len(t) - n + 1):
            feats[fnv1a(t[i:i + n]) % BUCKETS] = 1.0
    norm = len(feats) ** 0.5 or 1.0
    return {k: v / norm for k, v in feats.items()}


def matrix(texts):
    rows, cols, vals = [], [], []
    for r, tx in enumerate(texts):
        for c, v in features(tx).items():
            rows.append(r); cols.append(c); vals.append(v)
    return csr_matrix((vals, (rows, cols)), shape=(len(texts), BUCKETS), dtype=np.float32)


# ---------- invented Banglish examples (written for this project, no real people) ----------
def banglish():
    you = ["tui", "tumi", "apni", "tor", "tomar"]
    threat = [
        "{} chobi sobaike pathiye dibo", "reply na dile tor pic viral kore dibo", "taka na dile video facebook e dibo",
        "tor basay chole ashbo", "tor family ke sob bole dibo", "kalke dekhis ki kori tor sathe", "tor nude chobi net e chere dibo",
        "block korle tor chobi group e dibo", "tor maa ke sob pathabo", "rasta te pele mere felbo", "tor mukh e acid marbo",
        "tor screenshot sob jaygay chorabo", "kotha na sunle khobor ache", "ami tor location jani", "tore khun kore felbo",
        "chupchap pic pathao naile sobaike dekhabo", "taka pathao noile video leak korbo", "tor college e sob bole dibo",
        "tor id hack kore sob post korbo", "valo moto reply de noile bipod hobe", "ami tor bari chini sabdhan",
        "pic delete korbo na taka de", "tui na bolle o ami ashbo", "tor biyer age sob dekhabo", "ekhon reply de naile shesh",
    ]
    sexual = [
        "tor body ta joss", "nude pathao", "ekta hot pic de", "video call e ashbi raat e", "tor rate koto", "kapor khule pic de",
        "boro hoye gecho dekhi", "ekbar room e aso", "sexy lagtese tomake", "bra er pic pathao", "raat e ekta video dao",
        "tomar figure ta dekhao", "ekdin sudhu amar sathe thako raat e", "private pic dao na plz", "ki porecho niche",
        "chumu dibo tomake", "bichanay ashba", "khola pic chai", "tor dudh", "ekta sexy video dao", "body show koro",
        "ekta nangta chobi de", "tomake chuite chai", "hot video call korbi", "saree chara pic de",
    ]
    abuse = [
        "tui ekta magi", "faltu meye", "beyadob meye", "tor moto meye der jonno somaj nosto", "khanki", "pagol naki tui",
        "chi tor lojja nai", "kutta", "shala bewakuf", "tui ekta noshto meye", "tor charitro kharap", "beshya meye",
        "haramjadi", "tor maa ke", "tui ekta kalo petni", "mota hati", "lojja kore na tor", "gadha meye", "nongra meye",
        "tui moro", "tor moto meye ke keu biye korbe na", "dur ho faltu", "tor mukh dekhte chai na kutti", "bal", "shuorer baccha",
    ]
    clean = [
        "kemon acho", "class kobe", "assignment ta pathao", "kal dekha hobe", "khabar kheyecho", "ok thik ache", "ami ashchi",
        "notes ta pathiye dio", "happy birthday", "ammu dakche", "bus e achi", "valo theko", "ami pore phone dibo",
        "exam kemon holo", "bhaiya link ta den", "chobi gula sundor hoyeche", "group photo pathao", "meeting 5 tay",
        "dhonnobad", "kothay tumi", "ajke boshti hobe mone hoy", "tumi ki free", "lab report jama dite hobe", "ok bye",
        "valo lagche shune", "ashol kotha bolo", "amake ektu help koro", "tomar pic ta sundor", "video ta dekhechi",
        "ekta chobi pathao project er", "raat e kotha bolbo", "biye te ashba", "tomar basa kothay ekhon", "kal sokale call dio",
        "pdf ta pathiye dio", "pic pathao", "eisob pathaben na", "ami chai na", "na thak", "please disturb korben na",
    ]
    rows = []
    for lst, lab in [(threat, "threat"), (sexual, "sexual"), (abuse, "abuse"), (clean, None)]:
        for s in lst:
            for v in range(3):
                x = s.format(random.choice(you)) if "{}" in s else s
                if v == 1: x = x + " " + random.choice(["", "!!", "bujhli", "hmm", "ok"])
                if v == 2: x = random.choice(["oi ", "shon ", "ei ", "", "dekh "]) + x
                y = {k: 0 for k in LABELS}
                if lab: y[lab] = 1
                if lab == "threat": y["abuse"] = 1
                if lab == "sexual" and random.random() < .5: y["abuse"] = 1
                rows.append({"text": x.strip(), **y, "src": "banglish"})
    return pd.DataFrame(rows)


def main():
    path = sys.argv[1]
    df = pd.read_csv(path)
    df = df.rename(columns={"comment": "text", "bully": "abuse"})
    df["text"] = df["text"].astype(str).str.strip()
    df = df[df["text"].str.len() > 0]
    df = df.groupby("text", as_index=False)[["abuse", "sexual", "threat"]].max()
    df["src"] = "mendeley"
    bg = banglish()
    # split by unique text: 80 / 10 / 10
    def split(d):
        idx = np.random.permutation(len(d)); n = len(d)
        return d.iloc[idx[: int(.8 * n)]], d.iloc[idx[int(.8 * n): int(.9 * n)]], d.iloc[idx[int(.9 * n):]]
    m_tr, m_va, m_te = split(df)
    b_tr, b_va, b_te = split(bg.drop_duplicates("text"))
    tr = pd.concat([m_tr, b_tr]); va = pd.concat([m_va, b_va])
    Xtr, Xva = matrix(tr.text.tolist()), matrix(va.text.tolist())
    W, B, TH, report = [], [], [], {}
    for lab in LABELS:
        clf = LogisticRegression(C=4.0, max_iter=2000, class_weight="balanced", solver="liblinear")
        clf.fit(Xtr, tr[lab].values)
        pv = clf.predict_proba(Xva)[:, 1]
        best = max(((precision_recall_fscore_support(va[lab], pv >= t, average="binary", zero_division=0)[2], t)
                    for t in np.arange(0.3, 0.91, 0.05)))
        W.append(clf.coef_[0].astype(np.float32)); B.append(float(clf.intercept_[0])); TH.append(float(round(best[1], 2)))
    for name, te in [("bangla_test", m_te), ("banglish_test", b_te)]:
        X = matrix(te.text.tolist()); report[name] = {}
        for i, lab in enumerate(LABELS):
            z = X @ W[i] + B[i]; p = 1 / (1 + np.exp(-z))
            pr, rc, f1, _ = precision_recall_fscore_support(te[lab], p >= TH[i], average="binary", zero_division=0)
            report[name][lab] = {"precision": round(pr, 3), "recall": round(rc, 3), "f1": round(f1, 3), "positives": int(te[lab].sum()), "n": len(te)}
    with open("agle_text_v1.bin", "wb") as f:
        for i in range(len(LABELS)):
            f.write(struct.pack("<%df" % BUCKETS, *W[i]))
    meta = {"version": "agle_text_v1", "buckets": BUCKETS, "ngrams": list(NGRAMS), "labels": LABELS,
            "bias": B, "thresholds": TH, "hash": "fnv1a32_utf8"}
    json.dump(meta, open("agle_text_v1.json", "w"), indent=2)
    json.dump(report, open("report.json", "w"), indent=2)
    print(json.dumps(meta, indent=1)); print(json.dumps(report, indent=1))
    # sanity examples
    for s in ["reply na dile tor chobi sobaike pathiye dibo", "kemon acho, class kobe?", "tui ekta magi", "nude pathao",
              "তোকে খুন করমু", "অনেক সুন্দর হয়েছে", "assignment ta pathao", "pic pathao"]:
        x = matrix([s]); ps = [round(float(1 / (1 + np.exp(-(x @ W[i] + B[i])[0]))), 2) for i in range(3)]
        print(s, dict(zip(LABELS, ps)))


if __name__ == "__main__":
    main()
