#!/usr/bin/env python3
"""Stage CS5591 notifications against this project's exact cache; never modify the source cache.

The native 365:19 dropdown's kind-0 callback currently returns without server notification.
This prefix emits the selected row then value through the same IF_FIND/CC_OP1 operations
used by current CS10450/10451. Original instructions, locals, arguments and switch tables
are retained byte-for-byte. This proves bytecode/metadata contracts, not live client execution.
"""
import argparse
import gzip
import hashlib
import io
import json
import struct
import sys
import zlib
from pathlib import Path

sys.dont_write_bytecode = True
SCRIPT = 5591
SOURCE_SCRIPT_SHA = "cc3f4e0a3c9e3a1c278bfc67aa9c893bca2963c4dc09cfd67110de058e0e2cb3"
SOURCE_REFERENCE_SHA = "8a45e12b3d5b3bf35cdb02cdec9ddedbd46200b4fef086adc0679fb0d020ef8c"
NATIVE_NOTIFY_PINS = {10450: "9c72e0a2d2a18904103bf6a5359ea27f35070748e4659fc2b86a287d3fb8a907",
                      10451: "ecd139b01402f247b286c7f39cd1a80b411f85c437a4af92bf94f5c3d2e8e01d"}
ROWS = [10496] + [10756 + i * 4 + k for i in range(18) for k in range(3)]
OWNER = (365 << 16) | 19
VALUE_OWNER = (365 << 16) | 20
JUMPS = {0x713, 0x647, 0x412, 0xAB, 0x454, 0x73D, 0x3F2}
MAX_CONTAINER = 64 * 1024 * 1024


def require(ok, message):
    if not ok:
        raise ValueError(message)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def unpack(raw):
    require(len(raw) >= 5, "Truncated JS5 container")
    kind, size = raw[0], int.from_bytes(raw[1:5], "big")
    require(kind in (0, 2), "Unsupported source compression")
    end = size + (5 if kind == 0 else 9)
    require(end <= MAX_CONTAINER and len(raw) in (end, end + 2), "Invalid container length/trailer")
    data = raw[5:end] if kind == 0 else gzip.decompress(raw[9:end])
    if kind == 2:
        require(len(data) == int.from_bytes(raw[5:9], "big"), "Expanded length disagrees")
    require(len(data) <= MAX_CONTAINER, "Expanded container too large")
    return data, end


def container(data):
    buffer = io.BytesIO()
    with gzip.GzipFile(filename="", mode="wb", fileobj=buffer, mtime=0) as stream:
        stream.write(data)
    packed = buffer.getvalue()
    return b"\x02" + struct.pack(">II", len(packed), len(data)) + packed


class Codec:
    def __init__(self, report_bytes):
        report = json.loads(report_bytes)
        self.mapping = {int(k, 16): int(v["opcode950"], 16) for k, v in report["opcodeMap947to950"].items()}
        self.inverse = {v: k for k, v in self.mapping.items()}
        require(len(self.inverse) == len(self.mapping), "Opcode correspondence is not injective")
        self.widths = {int(k, 16): v for k, v in report["opcodeWidthsClient950"].items()}
        self.report_sha = sha(report_bytes)

    def encode(self, op, arg):
        native = self.mapping[op]
        head = struct.pack(">H", native)
        if op == 0x511:
            kind, value = arg
            require(kind in (0, 1, 2), "Bad constant kind")
            value = (value.encode("cp1252") + b"\0" if kind == 2 else
                     int(value).to_bytes(8 if kind == 1 else 4, "big", signed=True))
            return head + bytes([kind]) + value
        width = self.widths[native]
        require(width in (1, 4), "Unexpected registered operand width")
        return head + int(arg).to_bytes(width, "big", signed=width == 4)

    def decode(self, raw):
        require(len(raw) >= 19, "Short script")
        footer_length = int.from_bytes(raw[-2:], "big")
        end = len(raw) - footer_length - 18
        start = raw.index(0) + 1
        require(start <= end < len(raw) - 18, "Bad code boundary")
        count = int.from_bytes(raw[end:end + 4], "big")
        pos, operations = start, []
        while pos < end:
            require(pos + 2 <= end, "Truncated opcode")
            native = int.from_bytes(raw[pos:pos + 2], "big")
            pos += 2
            require(native in self.inverse and native in self.widths, "Unmapped/unregistered opcode")
            op = self.inverse[native]
            if op == 0x511:
                kind = raw[pos]
                pos += 1
                require(kind in (0, 1, 2), "Unsupported constant")
                if kind == 2:
                    stop = raw.index(0, pos, end)
                    arg = (kind, raw[pos:stop].decode("cp1252"))
                    pos = stop + 1
                else:
                    width = 8 if kind == 1 else 4
                    require(pos + width <= end, "Truncated constant")
                    arg = (kind, int.from_bytes(raw[pos:pos + width], "big", signed=True))
                    pos += width
            else:
                width = self.widths[native]
                require(pos + width <= end, "Truncated operand")
                arg = int.from_bytes(raw[pos:pos + width], "big", signed=width == 4)
                pos += width
            operations.append((op, arg))
        require(pos == end and len(operations) == count, "Footer instruction count/code boundary mismatch")
        tail = raw[end:]
        self.validate_branches(operations, tail)
        return operations, tail, start, end

    @staticmethod
    def validate_branches(operations, tail):
        require(len(tail) >= 19, "Truncated script metadata")
        pos, tables = 17, []
        for _ in range(tail[16]):
            require(pos + 2 <= len(tail) - 2, "Truncated switch header")
            count = int.from_bytes(tail[pos:pos + 2], "big")
            pos += 2
            entries = []
            for _ in range(count):
                require(pos + 8 <= len(tail) - 2, "Truncated switch entry")
                entries.append(struct.unpack(">ii", tail[pos:pos + 8]))
                pos += 8
            require(len({k for k, _ in entries}) == len(entries), "Duplicate switch key")
            tables.append(entries)
        require(pos == len(tail) - 2 and int.from_bytes(tail[-2:], "big") == len(tail) - 18,
                "Switch metadata length mismatch")
        for i, (op, arg) in enumerate(operations):
            offsets = [arg] if op in JUMPS else [v for _, v in tables[arg]] if op == 0x51A else []
            for offset in offsets:
                require(0 <= i + 1 + offset < len(operations), "Branch target outside script")


def prefix():
    ops, labels, fixups = [], {}, []
    def emit(op, arg=0): ops.append((op, arg))
    def push(value): emit(0x511, (0, value))
    def jump(op, label): fixups.append((len(ops), label)); emit(op, 0)
    emit(0x35E, 0); push(OWNER); jump(0x412, "original")
    emit(0x35E, 3); push(0); jump(0x412, "original")
    emit(0x35E, 2); push(0); jump(0x3F2, "original")
    emit(0x35E, 2); push(18); jump(0xAB, "original")
    for row in ROWS:
        emit(0x35E, 1); push(row); jump(0x647, "notify")
    jump(0x713, "original")
    labels["notify"] = len(ops)
    push(VALUE_OWNER); emit(0x5)
    for value in range(19):
        push(VALUE_OWNER); push(4); push(value); emit(0x691)
        for n in (1, 1, 0, 0): push(n)
        emit(0x8C3)
        for n in (-1, -1, 0, 0): push(n)
        emit(0x828)
        push(1); emit(0x511, (2, "Select")); emit(0x83C)
    emit(0x35E, 0); emit(0x35E, 1); emit(0x109); push(1); jump(0x412, "original")
    push(1); emit(0x3E8)
    push(VALUE_OWNER); emit(0x35E, 2); emit(0x109); push(1); jump(0x412, "original")
    push(1); emit(0x3E8)
    labels["original"] = len(ops)
    for at, label in fixups:
        ops[at] = (ops[at][0], labels[label] - at - 1)
    return ops


def patch(raw, codec):
    require(sha(raw) == SOURCE_SCRIPT_SHA, "CS5591 changed; review baseline before rebuilding")
    old, tail, start, end = codec.decode(raw)
    # On owner365:19 and kind0, the original switch enters index3 and returns at7.
    require(old[:8] == [(0x35E, 0), (0x51A, 0), (0x713, 25), (0x35E, 3),
                        (0x511, (0, 0)), (0x647, 1), (0x713, 1), (0x495, 0)],
            "Native kind-0 return contract changed")
    added = prefix()
    code = b"".join(codec.encode(*op) for op in added)
    # Copy original code bytes directly; no re-encoding of existing instructions.
    result = raw[:start] + code + raw[start:end] + struct.pack(">I", len(added) + len(old)) + tail[4:]
    actual, newtail, newstart, newend = codec.decode(result)
    require(actual == added + old, "Patched decoding does not preserve original instructions")
    require(newtail[4:] == tail[4:], "Arguments/locals/switch tables changed")
    require(result[newstart + len(code):newend] == raw[start:end], "Original code bytes changed")
    return result


def reference(data):
    require(data[0] == 7 and data[5] == 13, "Expected our format7 names/plainCRC/length reference")
    pos = 6
    def count():
        nonlocal pos
        require(pos < len(data), "Truncated reference count")
        width = 4 if data[pos] & 128 else 2
        require(pos + width <= len(data), "Truncated reference count")
        value = int.from_bytes(data[pos:pos + width], "big") & 0x7fffffff
        pos += width
        require(value <= 1000000, "Reference count exceeds bound")
        return value
    total, ids, current = count(), [], 0
    for i in range(total):
        delta = count()
        require(i == 0 or delta > 0, "Duplicate group ID")
        current += delta
        ids.append(current)
    offsets = {}
    for field, width in (("names", 4), ("crc", 4), ("plain_crc", 4), ("lengths", 8), ("versions", 4)):
        offsets[field] = pos
        pos += width * total
    require(pos <= len(data), "Truncated reference metadata")
    counts = [count() for _ in ids]
    files = []
    for n in counts:
        current, group_files = 0, []
        for i in range(n):
            delta = count()
            require(i == 0 or delta > 0, "Duplicate file ID")
            current += delta
            group_files.append(current)
        files.append(group_files)
    pos += sum(counts) * 4
    require(pos == len(data), "Reference has missing/trailing bytes")
    return ids, files, offsets


def stage(cache, report_path, output):
    cache, output = cache.resolve(), output.resolve()
    require(cache != output and cache not in output.parents and output not in cache.parents,
            "Staging directory must be separate from the source cache")
    require(not output.exists(), "Output already exists; choose a fresh staging directory")
    original_container = (cache / "12/5591.dat").read_bytes()
    original, original_end = unpack(original_container)
    original_reference = (cache / "255/12.dat").read_bytes()
    require(sha(original_reference) == SOURCE_REFERENCE_SHA, "Reference changed; rebase explicitly, never borrow a friend's cumulative table")
    ref, _ = unpack(original_reference)
    ids, files, offsets = reference(ref)
    i = ids.index(SCRIPT)
    require(files[i] == [0], "CS5591 must be a single-file archive")
    u32 = lambda at: int.from_bytes(ref[at:at + 4], "big")
    old_version = u32(offsets["versions"] + 4 * i)
    require(zlib.crc32(original_container[:original_end]) == u32(offsets["crc"] + 4 * i), "Baseline script CRC disagrees with reference")
    require(zlib.crc32(original) == u32(offsets["plain_crc"] + 4 * i), "Baseline plain CRC disagrees")
    require(original_end == u32(offsets["lengths"] + 8 * i) and len(original) == u32(offsets["lengths"] + 8 * i + 4), "Baseline lengths disagree")
    if len(original_container) != original_end:
        require(int.from_bytes(original_container[-2:], "big") == old_version & 65535, "Baseline version trailer disagrees")
    codec = Codec(report_path.read_bytes())
    evidence = {}
    for sid, expected in NATIVE_NOTIFY_PINS.items():
        raw, _ = unpack((cache / ("12/%s.dat" % sid)).read_bytes())
        require(sha(raw) == expected, "Native notification evidence changed")
        ops, _, _, _ = codec.decode(raw)
        required = {0x109, 0x3E8} if sid == 10450 else {0x3C2, 0x3E8, 0x5, 0x691, 0x8C3, 0x828, 0x83C}
        require(required.issubset({op for op, _ in ops}), "Native notification/actor-construction evidence absent")
        evidence[str(sid)] = expected
    patched = patch(original, codec)
    packed = container(patched)
    version = old_version + 1
    require(version <= 0xffffffff and u32(1) < 0xffffffff, "Reference version overflow")
    updated = bytearray(ref)
    edits = [(1, u32(1) + 1), (offsets["crc"] + 4 * i, zlib.crc32(packed)),
             (offsets["plain_crc"] + 4 * i, zlib.crc32(patched)), (offsets["lengths"] + 8 * i, len(packed)),
             (offsets["lengths"] + 8 * i + 4, len(patched)), (offsets["versions"] + 4 * i, version)]
    allowed = set()
    for at, value in edits:
        updated[at:at + 4] = struct.pack(">I", value)
        allowed.update(range(at, at + 4))
    require(all(a == b or at in allowed for at, (a, b) in enumerate(zip(ref, updated))), "An unrelated reference byte changed")
    require(reference(updated) == (ids, files, offsets), "Reference identities/structure changed")
    artifacts = {"12/5591.dat": packed + struct.pack(">H", version & 65535), "255/12.dat": container(updated)}
    manifest = {"status": "STAGED; LIVE CLIENT EXECUTION PENDING", "script": SCRIPT, "cacheSource": str(cache),
                "sourceReferenceSha256": sha(original_reference), "sourceScriptContainerSha256": sha(original_container),
                "originalScriptSha256": sha(original), "patchedScriptSha256": sha(patched),
                "opcodeEvidenceSha256": codec.report_sha, "nativeNotificationScriptPins": evidence,
                "groupVersionBefore": old_version, "groupVersionAfter": version, "referenceRevisionBefore": u32(1),
                "referenceRevisionAfter": u32(1) + 1, "referenceGroupCount": len(ids), "referenceChangedByteRanges": [[at, at + 4] for at, _ in edits],
                "rows": ROWS, "values": [0, 18], "serverPresetSupport": [0, 10],
                "contract": "365:19 row then365:20 value; server retains selection/channel/session authority and rejects unsupported values",
                "originalCodeAndMetadataPreserved": True, "sourceCacheUnchanged": True,
                "artifacts": {name: {"sha256": sha(data), "bytes": len(data)} for name, data in artifacts.items()},
                "limitations": ["Static decoder and branch/metadata invariants do not execute the actual client VM.",
                                "Staged files are an overlay, not a complete runnable cache.",
                                "Activation requires coordinated server/cache deployment and live dropdown observation; fallback dialogue works without this patch."]}
    output.mkdir(parents=True)
    for name, data in artifacts.items():
        target = output / "cache-overlay" / name
        target.parent.mkdir(parents=True, exist_ok=True)
        with target.open("xb") as stream:
            stream.write(data)
    (output / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    require((cache / "12/5591.dat").read_bytes() == original_container and (cache / "255/12.dat").read_bytes() == original_reference,
            "Source cache changed during staging")
    return manifest


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path, required=True)
    parser.add_argument("--opcodes", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    result = stage(args.cache, args.opcodes, args.output)
    print(json.dumps({"status": result["status"], "patchedScriptSha256": result["patchedScriptSha256"], "artifacts": result["artifacts"]}, indent=2))


if __name__ == "__main__":
    main()
