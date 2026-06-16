from flask import Flask, jsonify, request
import base64
import ddddocr
import cv2
import numpy as np


app = Flask(__name__)
ocr = ddddocr.DdddOcr(show_ad=False)


def _variants(image_bytes: bytes):
    variants = [image_bytes]
    arr = np.frombuffer(image_bytes, dtype=np.uint8)
    img = cv2.imdecode(arr, cv2.IMREAD_COLOR)
    if img is None:
        return variants

    h, w = img.shape[:2]
    up = cv2.resize(img, (w * 2, h * 2), interpolation=cv2.INTER_CUBIC)
    gray = cv2.cvtColor(up, cv2.COLOR_BGR2GRAY)
    _, th1 = cv2.threshold(gray, 190, 255, cv2.THRESH_BINARY)
    _, th2 = cv2.threshold(gray, 160, 255, cv2.THRESH_BINARY)
    for item in (up, th1, th2):
        ok, enc = cv2.imencode(".png", item)
        if ok:
            variants.append(enc.tobytes())
    return variants


def _expand_confusions(code: str):
    if not code:
        return []
    confusion = {
        "I": ["1", "L"],
        "L": ["I", "1"],
        "1": ["I", "L"],
        "O": ["0"],
        "0": ["O"],
        "B": ["8"],
        "8": ["B"],
    }
    result = {code}
    chars = list(code)
    for i, ch in enumerate(chars):
        for alt in confusion.get(ch, []):
            tmp = chars.copy()
            tmp[i] = alt
            result.add("".join(tmp))
    return list(result)


def _pad_to_four(codes):
    result = []
    for code in codes:
        if len(code) == 4:
            result.append(code)
            continue
        if len(code) == 3:
            # Captcha is expected to be 4 chars; thin I/L/1 is often dropped.
            result.extend([
                code[:2] + "I" + code[2:],
                code[:2] + "1" + code[2:],
                code[:2] + "L" + code[2:],
                code[0] + "I" + code[1:],
                code + "I",
            ])
    return result


def _captcha_score(code: str):
    score = 0
    if len(code) == 4:
        score += 20
    if len(code) > 0 and code[0].isalpha():
        score += 5
    if len(code) > 1 and code[1].isdigit():
        score += 5
    if len(code) > 2 and code[2].isalpha():
        score += 4
    if len(code) > 3 and code[3].isalpha():
        score += 4
    if len(code) == 4 and code[0].isalpha() and code[1].isdigit() and code[2].isalpha() and code[3].isalpha():
        score += 6  # like J7IP
    if len(code) == 4 and code[0].isalpha() and code[1].isalpha() and code[2].isalpha() and code[3].isdigit():
        score += 6  # like RBI6
    # Prefer I over L/1 in ambiguous middle positions.
    if len(code) > 2 and code[2] == "I":
        score += 3
    if len(code) > 2 and code[2] == "L":
        score += 1
    if len(code) > 2 and code[2] == "1":
        score -= 2
    return score


@app.post("/ocr")
def recognize():
    payload = request.get_json(silent=True) or {}
    image_base64 = payload.get("imageBase64")
    if not image_base64:
        return jsonify({"message": "imageBase64 is required"}), 400

    if "," in image_base64:
        image_base64 = image_base64.split(",", 1)[1]

    try:
        image_bytes = base64.b64decode(image_base64)
        candidate_items = []
        for variant_index, img in enumerate(_variants(image_bytes)):
            raw = ocr.classification(img)
            raw = "".join(ch for ch in raw if ch.isalnum()).upper()
            if raw:
                candidate_items.append((raw, variant_index * 10))

        expanded = []
        for code, priority in candidate_items:
            expanded.append((code, priority))
            for item in _expand_confusions(code):
                expanded.append((item, priority + 1))
        for item, priority in list(expanded):
            for padded in _pad_to_four([item]):
                expanded.append((padded, priority + 2))

        best_by_code = {}
        for code, priority in expanded:
            normalized = "".join(ch for ch in code if ch.isalnum()).upper()
            if not normalized:
                continue
            current = best_by_code.get(normalized)
            if current is None or priority < current:
                best_by_code[normalized] = priority

        uniq = list(best_by_code.keys())
        uniq.sort(key=lambda s: (-_captcha_score(s), best_by_code[s], abs(len(s) - 4), s))
        if not uniq:
            return jsonify({"message": "OCR returned empty result"}), 500

        return jsonify({"data": {"text": uniq[0], "candidates": uniq[:4]}})
    except Exception as exc:
        return jsonify({"message": str(exc)}), 500


@app.get("/health")
def health():
    return jsonify({"status": "ok"})


if __name__ == "__main__":
    app.run(host="127.0.0.1", port=9898)
