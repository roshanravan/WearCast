"""Isolated Fashion-MNIST garment thumbnail baseline. No Android or production dependencies."""

import argparse
import gzip
import hashlib
import json
import platform
import struct
from pathlib import Path
from time import perf_counter_ns

import numpy as np

KNOWN = {0: "T-shirt/top", 1: "Trouser", 2: "Pullover", 4: "Coat", 6: "Shirt",
         7: "Sneaker", 8: "Bag", 9: "Ankle boot"}
UNKNOWN = {3: "Dress (held out)", 5: "Sandal (held out)"}


def read_idx(path, magic, dims):
    data = gzip.decompress(path.read_bytes())
    magic_number, *shape = struct.unpack_from(">" + "I" * (dims + 1), data)
    if magic != magic_number:
        raise ValueError(f"Unexpected IDX format: {path}")
    return np.frombuffer(data, dtype=np.uint8, offset=4 * (dims + 1)).reshape(shape)


def feature(image, size=14):
    # 2x2 average pooling retains broad garment shape, then normalize intensity energy.
    vector = image.reshape(size, 2, size, 2).mean(axis=(1, 3), dtype=np.float32).reshape(-1)
    norm = np.linalg.norm(vector)
    return vector / norm if norm else vector


def scores(images, prototypes):
    vectors = np.stack([feature(image) for image in images])
    values = vectors @ prototypes.T
    indices = np.argsort(values, axis=1)[:, -2:]
    return indices[:, -1], values[np.arange(len(values)), indices[:, -1]], (
        values[np.arange(len(values)), indices[:, -1]] - values[np.arange(len(values)), indices[:, -2]])


def evaluate(images, labels):
    rng = np.random.default_rng(150)
    indices = {int(label): rng.permutation(np.flatnonzero(labels == label)) for label in np.unique(labels)}
    names = np.array(list(KNOWN))
    train = {k: indices[k][:240] for k in KNOWN}
    cal = np.concatenate([indices[k][240:360] for k in KNOWN] + [indices[k][:120] for k in UNKNOWN])
    test = np.concatenate([indices[k][360:560] for k in KNOWN] + [indices[k][120:320] for k in UNKNOWN])
    assert not (set(cal) & set(test))
    assert not ({int(i) for rows in train.values() for i in rows} & (set(cal) | set(test)))
    prototypes = np.stack([np.stack([feature(images[i]) for i in train[k]]).mean(axis=0) for k in KNOWN])
    prototypes /= np.linalg.norm(prototypes, axis=1, keepdims=True)
    indexes, confidence, margin = scores(images[cal], prototypes)
    known_cal = np.isin(labels[cal], names)
    correct_cal = names[indexes] == labels[cal]
    # Threshold selection uses calibration only. Similarities are scores, not probabilities.
    choices = []
    for lower in np.arange(.73, .99, .01):
        for gap in np.arange(0, .13, .01):
            accepted = (confidence >= lower) & (margin >= gap)
            value = (np.mean(accepted[known_cal] & correct_cal[known_cal]) + np.mean(~accepted[~known_cal])) / 2
            choices.append((float(value), -float(lower), -float(gap)))
    _, lower, gap = max(choices)
    lower, gap = -lower, -gap
    pred_idx, confidence, margin = scores(images[test], prototypes)
    accepted = (confidence >= lower) & (margin >= gap)
    pred = names[pred_idx]
    actual = labels[test]
    known = np.isin(actual, names)
    right = known & (pred == actual)
    latency = []
    for i in test:
        start = perf_counter_ns()
        score = prototypes @ feature(images[i])
        order = np.argsort(score)
        _ = score[order[-1]] >= lower and score[order[-1]] - score[order[-2]] >= gap
        latency.append((perf_counter_ns() - start) / 1e6)
    classes = {}
    for label, name in (KNOWN | UNKNOWN).items():
        selected = actual == label
        wrong = selected & accepted & (pred != actual)
        confusion = {KNOWN[int(k)]: int(v) for k, v in zip(*np.unique(pred[wrong], return_counts=True))}
        classes[name] = {"n": int(np.count_nonzero(selected)), "accepted": int(np.count_nonzero(selected & accepted)),
                         "correct_accepted": int(np.count_nonzero(selected & accepted & right)),
                         "wrong_accepted_as": confusion}
    return {
        "fixture": "Fashion-MNIST test-file thumbnails with disjoint local template, calibration and evaluation subsets",
        "templates": sum(len(rows) for rows in train.values()),
        "calibration": len(cal),
        "test_known": int(known.sum()),
        "test_held_out": int((~known).sum()),
        "closed_set_top1_known": float(np.mean(right[known])),
        "known_accepted": float(np.mean(accepted[known])),
        "accuracy_among_accepted_known": float(np.mean(right[known & accepted])),
        "held_out_rejected": float(np.mean(~accepted[~known])),
        "wrong_labels_accepted_known": int(np.count_nonzero(known & accepted & ~right)),
        "thresholds": {"similarity": round(lower, 4), "margin": round(gap, 4)},
        "prototype_weight_bytes": prototypes.nbytes,
        "feature_bytes": int(prototypes[0].nbytes),
        "desktop_inference_ms_p50": float(np.percentile(latency, 50)),
        "desktop_inference_ms_p95": float(np.percentile(latency, 95)),
        "environment": {"os": platform.system(), "machine": platform.machine(), "python": platform.python_version(),
                        "numpy": np.__version__},
        "per_class": classes,
    }


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("images", type=Path)
    cli.add_argument("labels", type=Path)
    args = cli.parse_args()
    images = read_idx(args.images, 2051, 3)
    labels = read_idx(args.labels, 2049, 1)
    if images.shape != (10000, 28, 28) or labels.shape != (10000,):
        raise ValueError("Expected the 10,000 Fashion-MNIST test images and labels")
    result = evaluate(images, labels)
    result["images_sha256"] = hashlib.sha256(args.images.read_bytes()).hexdigest()
    result["labels_sha256"] = hashlib.sha256(args.labels.read_bytes()).hexdigest()
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()
