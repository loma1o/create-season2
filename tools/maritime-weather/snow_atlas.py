"""Cutout tiles using the grain and threshold of Advanced Weather 0.1.4 wind plaster."""
import math
import struct
import zlib


def grain(x, y, z):
    p = [(v * 0.1031) % 1 for v in (x, y, z)]
    dot = sum(a * (b + 31.32) for a, b in zip(p, reversed(p)))
    a, b, c = (v + dot for v in p)
    return ((a + b) * c) % 1


def snow_atlas():
    # 32 coverage levels across, 16 stable variations down. Nearest-filtered 16px tiles.
    width, height = 512, 256
    rows = bytearray()
    for y in range(height):
        rows.append(0)
        for x in range(width):
            px, py = x % 16, 15 - y % 16
            tile = y // 16
            value = grain(px + 97, py + 97, tile * 16 + 97)
            alpha = 255 if value < (x // 16) / 64 else 0
            tone = math.floor(236 + 16 * grain(px + 53, py + 53, tile + 53))
            rows.extend((tone - 5, tone - 2, min(255, tone + 3), alpha))

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data))

    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(bytes(rows), 9)) + chunk(b'IEND', b''))
