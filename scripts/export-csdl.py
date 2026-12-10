#!/usr/bin/env python3
"""Xuat CSDL Firestore cua FAST-RECHARGE ra docs/csdl.json de nop bai.

Input: thu muc .export/ chua mot trong hai dang:
  1. Firebase CLI:
       firebase firestore:export .export --project vku-laptrinhdidong-email-auth
     -> .export/all_namespaces_all_kinds.json
  2. Firebase Console: export tung collection -> .export/stations.json,
     .export/users.json, .export/reviews.json, ...

Cach dung:
    ./scripts/export-csdl.py
    ./scripts/export-csdl.py --no-mask
"""

import argparse
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_EXPORT = ROOT / ".export"
DEFAULT_OUT = ROOT / "docs" / "csdl.json"

VALUE_KEYS = (
    "stringValue", "integerValue", "doubleValue", "booleanValue", "nullValue",
    "timestampValue", "arrayValue", "mapValue", "referenceValue", "bytesValue",
)

# Cac truong ca nhan bi che khi nop cong khai.
PERSONAL_FIELDS = {"email", "displayName", "userName"}


def decode_value(value):
    if not isinstance(value, dict):
        return value
    if len(value) == 1:
        key = next(iter(value))
        if key in VALUE_KEYS:
            raw = value[key]
            if key == "integerValue":
                return int(raw)
            if key == "doubleValue":
                return float(raw)
            if key == "booleanValue":
                return bool(raw)
            if key == "nullValue":
                return None
            if key == "arrayValue":
                return [decode_value(item) for item in (raw.get("values") or [])]
            if key == "mapValue":
                return {k: decode_value(v) for k, v in (raw.get("fields") or {}).items()}
            return raw
    return {k: decode_value(v) for k, v in value.items()}


def parse_entities(raw):
    """Doc file export cua Firebase CLI: {"entities": [...]}."""
    result = {}
    for entity in raw.get("entities") or []:
        name = entity.get("name", "")
        if "/documents/" not in name:
            continue
        path = name.split("/documents/", 1)[1]
        parts = path.split("/")
        collection = parts[0]
        key = collection
        extra = {}
        if collection == "users" and len(parts) >= 4 and parts[2] in ("saved", "lists"):
            key = parts[2]
            extra["userId"] = parts[1]
        fields = {k: decode_value(v) for k, v in (entity.get("fields") or {}).items()}
        result.setdefault(key, []).append(
            {"id": parts[-1], **extra, **fields}
        )
    return result


def parse_console_files(directory):
    """Doc cac file <collection>.json do Firebase Console export."""
    result = {}
    for path in sorted(directory.glob("*.json")):
        if path.name == "all_namespaces_all_kinds.json":
            continue
        try:
            raw = json.loads(path.read_text(encoding="utf-8"))
        except Exception:
            continue
        if isinstance(raw, dict) and "entities" in raw:
            for key, docs in parse_entities(raw).items():
                result.setdefault(key, []).extend(docs)
            continue
        if not isinstance(raw, list):
            continue
        docs = []
        for item in raw:
            if not isinstance(item, dict):
                continue
            fields = item.get("fields", item)
            doc_id = item.get("id") or item.get("name", "").rsplit("/", 1)[-1]
            docs.append(
                {"id": doc_id, **{k: decode_value(v) for k, v in fields.items()}}
            )
        result.setdefault(path.stem, []).extend(docs)
    return result


def load_export(directory):
    data = {}
    big = directory / "all_namespaces_all_kinds.json"
    if big.exists():
        data = parse_entities(json.loads(big.read_text(encoding="utf-8")))
    for key, docs in parse_console_files(directory).items():
        data.setdefault(key, []).extend(docs)
    return data


def mask_docs(docs):
    for doc in docs:
        for field in PERSONAL_FIELDS:
            if doc.get(field):
                doc[field] = "***"
    return docs


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--export-dir", type=Path, default=DEFAULT_EXPORT)
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--no-mask", action="store_true")
    args = parser.parse_args()

    if not args.export_dir.exists():
        print(
            "Chua co .export/. Lam theo huong dan trong docs/CSDL.md:\n"
            "  firebase firestore:export .export --project vku-laptrinhdidong-email-auth\n"
            "hoac export tung collection tren Firebase Console.",
            file=sys.stderr,
        )
        return 1

    data = load_export(args.export_dir)
    if not data:
        print("Khong doc duoc document nao trong .export/.", file=sys.stderr)
        return 1

    if not args.no_mask:
        for docs in data.values():
            mask_docs(docs)

    output = {
        "_doc": (
            "CSDL FAST-RECHARGE (Firebase Cloud Firestore). "
            "stations goc nam trong app/src/main/assets/stations_seed.json; "
            "collection stations chi chua tram admin them/sua."
        ),
    }
    for key in ("stations", "users", "saved", "lists", "reviews", "reports", "contributions"):
        output[key] = data.get(key, [])

    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(output, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"==> Da xuat {args.out}")
    for key, docs in output.items():
        if key != "_doc":
            print(f"    {key}: {len(docs)} documents")
    return 0


if __name__ == "__main__":
    sys.exit(main())
