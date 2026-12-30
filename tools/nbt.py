"""Writes structure templates (gzipped NBT) without any dependencies."""
import gzip
import struct




def _string(text):
    data = text.encode()
    return struct.pack('>H', len(data)) + data


def _tag(value):
    if isinstance(value, bool):
        return 1, struct.pack('>b', value)
    if isinstance(value, int):
        return 3, struct.pack('>i', value)
    if isinstance(value, str):
        return 8, _string(value)
    if isinstance(value, list):
        tags = [_tag(v) for v in value]
        kind = tags[0][0] if tags else 0
        return 9, struct.pack('>bi', kind, len(tags)) + b''.join(data for _, data in tags)
    out = b''
    for key, child in value.items():
        kind, data = _tag(child)
        out += struct.pack('>b', kind) + _string(key) + data
    return 10, out + b'\0'


def write(path, root):
    with open(path, 'wb') as f:
        # No file name or time in the header, so the same camp always gives the same bytes.
        with gzip.GzipFile(filename='', mode='wb', fileobj=f, mtime=0) as z:
            z.write(b'\x0a\0\0' + _tag(root)[1])
