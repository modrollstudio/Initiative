"""Writes NeoForge's `empty` GameTest plot: 8x8x8 of air, the same as Fabric's own empty plot, so the tests stand on
the same ground on both loaders. Run from the repo root with Python 3. Writes
neoforge/src/gametest/resources/data/initiative/structure/empty.nbt. Deterministic."""
import gzip
import struct

OUT = 'neoforge/src/gametest/resources/data/initiative/structure/empty.nbt'
SIZE = 8
DATA_VERSION = 3955  # Minecraft 1.21.1

END, INT, STRING, LIST, COMPOUND = 0, 3, 8, 9, 10


def string(text):
    data = text.encode()
    return struct.pack('>H', len(data)) + data


def named(tag, name, payload):
    return bytes([tag]) + string(name) + payload


def compound(*entries):
    return b''.join(entries) + bytes([END])


def list_of(tag, items):
    return bytes([tag]) + struct.pack('>i', len(items)) + b''.join(items)


def ints(values):
    return list_of(INT, [struct.pack('>i', v) for v in values])


blocks = [compound(named(LIST, 'pos', ints([x, y, z])), named(INT, 'state', struct.pack('>i', 0)))
          for x in range(SIZE) for y in range(SIZE) for z in range(SIZE)]
root = compound(
    named(LIST, 'size', ints([SIZE, SIZE, SIZE])),
    named(LIST, 'entities', list_of(END, [])),
    named(LIST, 'blocks', list_of(COMPOUND, blocks)),
    named(LIST, 'palette', list_of(COMPOUND, [compound(named(STRING, 'Name', string('minecraft:air')))])),
    named(INT, 'DataVersion', struct.pack('>i', DATA_VERSION)),
)
with open(OUT, 'wb') as out:
    out.write(gzip.compress(named(COMPOUND, '', root), mtime=0))
