#!/usr/bin/env python3
"""Сжатие модели голоса GigaEdge TTS примерно вдвое (227 → 107 МБ в gzip, 280 → 150 МБ на диске).

    python compact-tts.py <исходная модель> <куда положить>

Нужны пакеты onnx и numpy (версии — в models.sh, он же запускает скрипт). Исходник не меняется, результат детерминирован.

- Таблица слов bert (97 МБ) — int8, масштаб свой у каждой строки. Строки читаются до перевода в float: если развернуть
  всю таблицу при загрузке, память процесса вырастает с 250 до 550 МБ.
- Остальные веса — fp16 с Cast в float при загрузке графа.
- Имена входов, выходов и файлов прежние, движок и конфигурация не меняются.
"""

import shutil
import sys
from pathlib import Path

import numpy as np
import onnx
from onnx import TensorProto, helper, numpy_helper

# Модель → файл её весов: имена, под которыми их ждёт движок.
MODELS = {
    "models/bert.onnx": "bert.onnx.data",
    "models/flow.onnx": "flow.onnx.data",
    "models/text_qf0.onnx": "text_qf0.onnx.data",
    "models/full_text.onnx": "full_text.onnx.data",
    "models/decoder.onnx": "decoder.onnx.data",
    "models/pause_predictor.onnx": "pause_predictor.onnx.data",
    "text/ru/homographs.onnx": "homographs.data",
}
WORDS = "embeddings.word_embeddings.weight"
MARKER = "compact.version"
VERSION = "1"
MIN_SIZE = 1024
FP16_MAX = np.finfo(np.float16).max
NOTICE = """
Changed for this application (tools/gigaedge/compact-tts.py): the weights of models/*.onnx and text/ru/homographs.onnx
are stored as float16, the table of word embeddings of models/bert.onnx as int8 with a scale for each row.
"""


def quantize_rows(tensor):
    values = numpy_helper.to_array(tensor)
    scale = np.abs(values).max(axis=1, keepdims=True) / 127
    scale[scale == 0] = 1
    codes = np.clip(np.rint(values / scale), -127, 127).astype(np.int8)
    return [
        numpy_helper.from_array(codes, WORDS + "_codes"),
        numpy_helper.from_array(scale.astype(np.float32), WORDS + "_scale"),
    ]


def lookup(node):
    rows, out = node.input[1], node.output[0]
    return [
        helper.make_node("Gather", [WORDS + "_codes", rows], [out + "_codes"]),
        helper.make_node("Cast", [out + "_codes"], [out + "_float"], to=TensorProto.FLOAT),
        helper.make_node("Gather", [WORDS + "_scale", rows], [out + "_scale"]),
        helper.make_node("Mul", [out + "_float", out + "_scale"], [out]),
    ]


def compact(graph):
    weights, casts, nodes, lookups = [], [], [], 0
    for tensor in graph.initializer:
        if tensor.name == WORDS:
            weights += quantize_rows(tensor)
        elif tensor.data_type == TensorProto.FLOAT and np.prod(tensor.dims) >= MIN_SIZE:
            values = numpy_helper.to_array(tensor)
            if np.abs(values).max() > FP16_MAX:
                sys.exit(f"{tensor.name}: значения не помещаются в fp16")
            weights.append(numpy_helper.from_array(values.astype(np.float16), tensor.name + "_half"))
            casts.append(helper.make_node("Cast", [tensor.name + "_half"], [tensor.name], to=TensorProto.FLOAT))
        else:
            weights.append(tensor)
    for node in graph.node:
        if WORDS not in node.input:
            nodes.append(node)
        elif node.op_type == "Gather" and node.input[0] == WORDS:
            nodes += lookup(node)
            lookups += 1
        else:
            sys.exit(f"{node.op_type} читает таблицу слов целиком — модель изменилась, скрипт нужно обновить")
    del graph.initializer[:]
    graph.initializer.extend(weights)
    del graph.node[:]
    graph.node.extend(casts + nodes)
    return lookups


def main(source, target):
    if (source / MARKER).exists():
        sys.exit(f"{source} уже сжата, нужен исходник")
    stage = target.with_name(target.name + ".tmp")
    shutil.rmtree(stage, ignore_errors=True)
    shutil.copytree(source, stage)
    for name, data in MODELS.items():
        model = onnx.load(source / name)
        lookups = compact(model.graph)
        if (name == "models/bert.onnx") != (lookups == 1):
            sys.exit(f"{name}: таблица слов не на своём месте — модель изменилась, скрипт нужно обновить")
        path = stage / name
        path.unlink()
        (path.parent / data).unlink()
        onnx.save(model, path, save_as_external_data=True, location=data, size_threshold=MIN_SIZE)
        onnx.checker.check_model(path)
        (path.parent / data).chmod(0o644)
    with (stage / "NOTICE").open("a", encoding="utf-8", newline="\n") as notice:
        notice.write(NOTICE)
    (stage / MARKER).write_text(VERSION + "\n")
    shutil.rmtree(target, ignore_errors=True)
    stage.rename(target)
    before, after = (sum(f.stat().st_size for f in d.rglob("*") if f.is_file()) / 1e6 for d in (source, target))
    print(f"Voice model: {before:.0f} -> {after:.0f} MB")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(Path(sys.argv[1]), Path(sys.argv[2]))
