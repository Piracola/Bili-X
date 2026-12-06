#!/usr/bin/env python3
"""Generate the Lucide icon surface BiliX uses, driven by scripts/lucide_icon_map.csv.

Usage:
    python scripts/gen_lucide_icons.py --lucide <lucide-static dir or .tgz> [targets]

Targets (at least one required):
    --kotlin DIR       Kotlin facade: Icons / MiuixIcons objects plus one file per icon
    --canonical DIR    canonical lucide_*.xml drawables
    --drawables DIR    overwrite existing icon drawables in place (file names unchanged)
    --migrate-imports  rewrite androidx / miuix icon imports to the generated packages

Source: lucide-static (ISC). Only icons the repository actually references are generated, and
only as stroke outlines: the selected state is expressed with colour / indicators, so no solid
variants are produced. Every shape is parsed once into absolute path commands; the Kotlin and
the XML outputs are both rendered from that single command list, so they cannot drift apart.

No file is ever deleted; the manifest records a hash for every file a run writes.
"""
import argparse
import csv
import hashlib
import json
import re
import tarfile
from pathlib import Path
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[1]
SVG_NS = '{http://www.w3.org/2000/svg}'
ANDROID_NS = '{http://schemas.android.com/apk/res/android}'
STROKE_WIDTH = 2

KOTLIN_PACKAGE = 'com.android.bilix.app.core.ui.icons'
MIUIX_PACKAGE = KOTLIN_PACKAGE + '.miuix'
KOTLIN_RELATIVE = 'com/android/bilix/app/core/ui/icons'
OLD_MATERIAL_PREFIX = 'androidx.compose.material.icons.'
OLD_MIUIX_PREFIX = 'top.yukonga.miuix.kmp.icon.'
VENDORED_MATERIAL = ROOT / 'material-icons/src/main/kotlin/androidx'

MATERIAL_STYLES = ('Filled', 'Outlined', 'Rounded', 'Sharp', 'TwoTone')
MIUIX_WEIGHTS = ('Basic', 'Light', 'Regular', 'Medium', 'Demibold')

NUM = re.compile(r'[-+]?(?:\d+\.\d*|\.\d+|\d+)(?:[eE][-+]?\d+)?')
CMD = re.compile(r'[MmLlHhVvCcSsQqTtAaZz]')
ARITY = {'M': 2, 'L': 2, 'H': 1, 'V': 1, 'C': 6, 'S': 4, 'Q': 4, 'T': 2, 'A': 7}
STYLE_BY_PACKAGE = {'filled': 'Filled', 'outlined': 'Outlined', 'rounded': 'Rounded',
                    'sharp': 'Sharp', 'twotone': 'TwoTone'}

MATERIAL_REF = re.compile(
    r'(?<![A-Za-z0-9_])Icons\s*\.\s*(AutoMirrored\s*\.\s*)?'
    r'(Filled|Outlined|Rounded|Sharp|TwoTone|Default)\s*\.\s*([A-Za-z0-9_]+)')
MATERIAL_IMPORT = re.compile(
    r'^import\s+(?:' + re.escape(OLD_MATERIAL_PREFIX) + '|' + re.escape(KOTLIN_PACKAGE + '.') + r')'
    r'(automirrored\.)?(filled|outlined|rounded|sharp|twotone)\.([A-Za-z0-9_]+)'
    r'(?:\s+as\s+([A-Za-z0-9_]+))?\s*$', re.M)
MIUIX_REF = re.compile(
    r'(?<![A-Za-z0-9_])MiuixIcons\s*\.\s*(Basic|Light|Regular|Medium|Demibold)\s*\.\s*([A-Za-z0-9_]+)')
MIUIX_FLAT = re.compile(r'(?<![A-Za-z0-9_])MiuixIcons\s*\.\s*([A-Za-z0-9_]+)')
MIUIX_IMPORT = re.compile(
    r'^import\s+(?:' + re.escape(OLD_MIUIX_PREFIX) + '|' + re.escape(MIUIX_PACKAGE + '.') + r')'
    r'(basic|extended)\.([A-Za-z0-9_]+)(?:\s+as\s+([A-Za-z0-9_]+))?\s*$', re.M)
MIUIX_WILD = re.compile(
    r'^import\s+(?:' + re.escape(OLD_MIUIX_PREFIX) + '|' + re.escape(MIUIX_PACKAGE + '.') + r')'
    r'(basic|extended)\.\*\s*$', re.M)
DRAWABLE_REF = re.compile(r'(?:R\.drawable\.|@drawable/)([A-Za-z0-9_]+)')


def literal_spans(text):
    """Yield (start, end) spans of comments and literals; Kotlin /* */ nests."""
    spans = []
    index = 0
    length = len(text)
    while index < length:
        char = text[index]
        if char == '/' and text.startswith('//', index):
            end = text.find('\n', index)
            end = length if end < 0 else end
        elif char == '/' and text.startswith('/*', index):
            depth = 1
            end = index + 2
            while end < length and depth:
                if text.startswith('/*', end):
                    depth += 1
                    end += 2
                elif text.startswith('*/', end):
                    depth -= 1
                    end += 2
                else:
                    end += 1
        elif char == '"' or char == "'":
            if char == '"' and text.startswith('"""', index):
                close = text.find('"""', index + 3)
                end = length if close < 0 else close + 3
            else:
                end = index + 1
                while end < length:
                    if text[end] == '\\':
                        end += 2
                    elif text[end] == char:
                        end += 1
                        break
                    else:
                        end += 1
        else:
            index += 1
            continue
        spans.append((index, end))
        index = end
    return spans


def code_only(text):
    """Blank out comments and literals so scans and rewrites ignore them."""
    pieces = []
    last = 0
    for start, end in literal_spans(text):
        pieces.append(text[last:start])
        pieces.append(' ' * (end - start))
        last = end
    pieces.append(text[last:])
    return ''.join(pieces)


def replace_code_only(text, old, new):
    pieces = []
    last = 0
    for start, end in literal_spans(text):
        pieces.append(text[last:start].replace(old, new))
        pieces.append(text[start:end])
        last = end
    pieces.append(text[last:].replace(old, new))
    return ''.join(pieces)


def number(value):
    text = f'{float(value):.4f}'.rstrip('0').rstrip('.')
    return '0' if text in ('', '-0') else text


def kotlin_number(value):
    return number(value) + 'f'


class PathReader:
    """Streaming SVG path-data reader; arc flags are read as single characters."""

    def __init__(self, data):
        self.data = data
        self.index = 0

    def skip(self):
        while self.index < len(self.data) and self.data[self.index] in ' \t\r\n,':
            self.index += 1

    def peek_command(self):
        self.skip()
        if self.index < len(self.data) and CMD.match(self.data[self.index]):
            return self.data[self.index]
        return None

    def take_command(self):
        command = self.peek_command()
        if command is not None:
            self.index += 1
        return command

    def take_number(self):
        self.skip()
        match = NUM.match(self.data, self.index)
        if not match:
            raise ValueError(f'expected a number at {self.index} in {self.data!r}')
        self.index = match.end()
        return float(match.group())

    def take_flag(self):
        self.skip()
        if self.index >= len(self.data) or self.data[self.index] not in '01':
            raise ValueError(f'expected an arc flag at {self.index} in {self.data!r}')
        flag = self.data[self.index] == '1'
        self.index += 1
        return flag

    def at_end(self):
        self.skip()
        return self.index >= len(self.data)


def parse_path(data):
    """Return absolute commands: ('M',x,y) ('L',x,y) ('C',6) ('Q',4) ('A',7) ('Z',)."""
    reader = PathReader(data)
    commands = []
    current = (0.0, 0.0)
    start = (0.0, 0.0)
    control = None
    previous = None
    letter = reader.take_command()
    if letter not in 'Mm':
        raise ValueError(f'path data must start with a moveto: {data!r}')
    first = True
    while letter is not None:
        upper = letter.upper()
        relative = letter.islower()
        if upper == 'Z':
            commands.append(('Z',))
            current = start
            control = None
            previous = 'Z'
            letter = reader.take_command()
            continue
        if upper == 'A':
            rx, ry, theta = reader.take_number(), reader.take_number(), reader.take_number()
            large, sweep = reader.take_flag(), reader.take_flag()
            x, y = reader.take_number(), reader.take_number()
            if relative:
                x, y = current[0] + x, current[1] + y
            commands.append(('A', rx, ry, theta, large, sweep, x, y))
            current = (x, y)
            control = None
            previous = 'A'
        else:
            values = [reader.take_number() for _ in range(ARITY[upper])]
            if relative and not (first and upper == 'M'):
                if upper in ('M', 'L', 'T'):
                    values[0] += current[0]
                    values[1] += current[1]
                elif upper == 'H':
                    values[0] += current[0]
                elif upper == 'V':
                    values[0] += current[1]
                elif upper == 'C':
                    values = [values[0] + current[0], values[1] + current[1],
                              values[2] + current[0], values[3] + current[1],
                              values[4] + current[0], values[5] + current[1]]
                elif upper in ('S', 'Q'):
                    values = [values[0] + current[0], values[1] + current[1],
                              values[2] + current[0], values[3] + current[1]]
            if upper == 'M':
                commands.append(('M', values[0], values[1]))
                current = (values[0], values[1])
                start = current
                control = None
            elif upper == 'L':
                commands.append(('L', values[0], values[1]))
                current = (values[0], values[1])
                control = None
            elif upper == 'H':
                commands.append(('L', values[0], current[1]))
                current = (values[0], current[1])
                control = None
            elif upper == 'V':
                commands.append(('L', current[0], values[0]))
                current = (current[0], values[0])
                control = None
            elif upper == 'C':
                commands.append(('C', *values))
                control = (values[2], values[3])
                current = (values[4], values[5])
            elif upper == 'S':
                if previous in ('C', 'S'):
                    reflected = (2 * current[0] - control[0], 2 * current[1] - control[1])
                else:
                    reflected = current
                commands.append(('C', reflected[0], reflected[1], values[0], values[1],
                                 values[2], values[3]))
                control = (values[0], values[1])
                current = (values[2], values[3])
            elif upper == 'Q':
                commands.append(('Q', *values))
                control = (values[0], values[1])
                current = (values[2], values[3])
            elif upper == 'T':
                if previous in ('Q', 'T'):
                    reflected = (2 * current[0] - control[0], 2 * current[1] - control[1])
                else:
                    reflected = current
                commands.append(('Q', reflected[0], reflected[1], values[0], values[1]))
                control = reflected
                current = (values[0], values[1])
            previous = upper
        first = False
        following = reader.peek_command()
        if following is not None:
            letter = reader.take_command()
        elif reader.at_end():
            letter = None
        elif upper == 'M':
            letter = 'l' if relative else 'L'
    return commands


def path_data(commands):
    parts = []
    for command in commands:
        op = command[0]
        if op == 'Z':
            parts.append('Z')
        elif op == 'A':
            parts.append('A' + ' '.join([
                number(command[1]), number(command[2]), number(command[3]),
                '1' if command[4] else '0', '1' if command[5] else '0',
                number(command[6]), number(command[7])]))
        else:
            parts.append(op + ' '.join(number(value) for value in command[1:]))
    return ''.join(parts)


def kotlin_commands(commands, indent):
    pad = ' ' * indent
    lines = []
    for command in commands:
        op = command[0]
        if op == 'M':
            lines.append(f'{pad}moveTo({kotlin_number(command[1])}, {kotlin_number(command[2])})')
        elif op == 'L':
            lines.append(f'{pad}lineTo({kotlin_number(command[1])}, {kotlin_number(command[2])})')
        elif op == 'C':
            lines.append(f'{pad}curveTo(' + ', '.join(kotlin_number(v) for v in command[1:]) + ')')
        elif op == 'Q':
            lines.append(f'{pad}quadTo(' + ', '.join(kotlin_number(v) for v in command[1:]) + ')')
        elif op == 'A':
            lines.append(
                f'{pad}arcTo({kotlin_number(command[1])}, {kotlin_number(command[2])}, '
                f'{kotlin_number(command[3])}, {"true" if command[4] else "false"}, '
                f'{"true" if command[5] else "false"}, '
                f'{kotlin_number(command[6])}, {kotlin_number(command[7])})')
        elif op == 'Z':
            lines.append(f'{pad}close()')
    return lines


def circle_commands(cx, cy, r):
    return parse_path(
        f'M{number(cx - r)} {number(cy)}a{number(r)} {number(r)} 0 1 0 {number(2 * r)} 0'
        f'a{number(r)} {number(r)} 0 1 0 {number(-2 * r)} 0')


def ellipse_commands(cx, cy, rx, ry):
    return parse_path(
        f'M{number(cx - rx)} {number(cy)}a{number(rx)} {number(ry)} 0 1 0 {number(2 * rx)} 0'
        f'a{number(rx)} {number(ry)} 0 1 0 {number(-2 * rx)} 0')


def rect_commands(x, y, width, height, rx=0.0, ry=None):
    if ry is None:
        ry = rx
    elif rx <= 0:
        rx = ry
    rx = min(rx, width / 2)
    ry = min(ry, height / 2)
    if rx <= 0 and ry <= 0:
        return parse_path(f'M{number(x)} {number(y)}H{number(x + width)}'
                          f'V{number(y + height)}H{number(x)}Z')
    return parse_path(
        f'M{number(x + rx)} {number(y)}H{number(x + width - rx)}'
        f'A{number(rx)} {number(ry)} 0 0 1 {number(x + width)} {number(y + ry)}'
        f'V{number(y + height - ry)}'
        f'A{number(rx)} {number(ry)} 0 0 1 {number(x + width - rx)} {number(y + height)}'
        f'H{number(x + rx)}A{number(rx)} {number(ry)} 0 0 1 {number(x)} {number(y + height - ry)}'
        f'V{number(y + ry)}A{number(rx)} {number(ry)} 0 0 1 {number(x + rx)} {number(y)}Z')


def points_commands(points, close):
    values = [v for v in re.split(r'[\s,]+', points.strip()) if v]
    if len(values) < 4 or len(values) % 2:
        raise ValueError(f'bad point list: {points!r}')
    data = f'M{number(values[0])} {number(values[1])}'
    for index in range(2, len(values), 2):
        data += f'L{number(values[index])} {number(values[index + 1])}'
    return parse_path(data + ('Z' if close else ''))


def shape_commands(element):
    """Yield (commands, filled) for one SVG shape element."""
    tag = element.tag.replace(SVG_NS, '')
    get = element.get
    if get('transform'):
        raise ValueError(f'unsupported transform on <{tag}>: {get("transform")!r}')
    filled = get('fill') not in (None, '', 'none')
    if tag == 'path':
        yield parse_path(get('d', '')), filled
    elif tag == 'circle':
        yield circle_commands(float(get('cx', 0)), float(get('cy', 0)), float(get('r', 0))), filled
    elif tag == 'ellipse':
        yield ellipse_commands(float(get('cx', 0)), float(get('cy', 0)),
                               float(get('rx', 0)), float(get('ry', 0))), filled
    elif tag == 'rect':
        yield rect_commands(float(get('x', 0)), float(get('y', 0)), float(get('width', 0)),
                            float(get('height', 0)), float(get('rx', 0) or 0),
                            float(get('ry', 0) or 0) if get('ry') else None), filled
    elif tag == 'line':
        yield parse_path(f'M{number(get("x1", 0))} {number(get("y1", 0))}'
                         f'L{number(get("x2", 0))} {number(get("y2", 0))}'), filled
    elif tag in ('polyline', 'polygon'):
        yield points_commands(get('points', ''), tag == 'polygon'), filled
    elif tag in ('g', 'svg'):
        for child in element:
            yield from shape_commands(child)
    else:
        raise ValueError(f'unsupported element <{tag}>')


class LucideSource:
    def __init__(self, target):
        self.target = Path(target)
        self.archive = None
        if self.target.is_file():
            self.archive = tarfile.open(self.target)
        elif not (self.target / 'icons').is_dir():
            raise SystemExit(f'--lucide must be a lucide-static directory or .tgz: {self.target}')

    def read(self, relative):
        if self.archive:
            member = self.archive.extractfile(f'package/{relative}')
            return member.read().decode('utf-8') if member else None
        path = self.target / relative
        return path.read_text(encoding='utf-8') if path.is_file() else None

    def version(self):
        raw = self.read('package.json')
        return json.loads(raw)['version'] if raw else 'unknown'

    def svg(self, name):
        return self.read(f'icons/{name}.svg')


def commands_close(left, right, tolerance=1e-3):
    """Compare two command lists, allowing for the rounding applied when serialising."""
    if len(left) != len(right):
        return False
    for first, second in zip(left, right):
        if first[0] != second[0] or len(first) != len(second):
            return False
        for a, b in zip(first[1:], second[1:]):
            if isinstance(a, bool) or isinstance(b, bool):
                if a != b:
                    return False
            elif abs(float(a) - float(b)) > tolerance:
                return False
    return True


def load_icon(source, name):
    svg = source.svg(name)
    if svg is None:
        raise SystemExit(f'missing lucide icon: {name}')
    shapes = list(shape_commands(ElementTree.fromstring(svg)))
    if not shapes:
        raise SystemExit(f'no shapes parsed for {name}')
    for commands, _ in shapes:
        if not commands_close(parse_path(path_data(commands)), commands):
            raise SystemExit(f'path round-trip mismatch for {name}')
    return shapes


def vector_xml(shapes, width='24dp', height='24dp', extra=()):
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             '<!-- Generated by scripts/gen_lucide_icons.py from lucide-static (ISC). Do not edit. -->',
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             f'    android:width="{width}"',
             f'    android:height="{height}"',
             '    android:viewportWidth="24"',
             '    android:viewportHeight="24"']
    lines += [f'    {attribute}' for attribute in extra]
    lines.append('>')
    for commands, filled in shapes:
        lines += ['    <path',
                  f'        android:pathData="{path_data(commands)}"',
                  f'        android:fillColor="{"#FF000000" if filled else "#00000000"}"',
                  '        android:strokeColor="#FF000000"',
                  f'        android:strokeWidth="{STROKE_WIDTH}"',
                  '        android:strokeLineCap="round"',
                  '        android:strokeLineJoin="round" />']
    lines.append('</vector>')
    return '\n'.join(lines) + '\n'


KOTLIN_HEADER = '// Generated by scripts/gen_lucide_icons.py from lucide-static (ISC). Do not edit.'
KOTLIN_IMPORTS = [
    'import androidx.compose.ui.graphics.Color',
    'import androidx.compose.ui.graphics.SolidColor',
    'import androidx.compose.ui.graphics.StrokeCap',
    'import androidx.compose.ui.graphics.StrokeJoin',
    'import androidx.compose.ui.graphics.vector.ImageVector',
    'import androidx.compose.ui.graphics.vector.path',
    'import androidx.compose.ui.unit.dp',
]


def kotlin_body(shapes):
    lines = []
    for commands, filled in shapes:
        pad = ' ' * 8
        lines.append(f'{pad}path(')
        if filled:
            lines.append(f'{pad}    fill = SolidColor(Color.Black),')
        lines += [f'{pad}    stroke = SolidColor(Color.Black),',
                  f'{pad}    strokeLineWidth = {STROKE_WIDTH}f,',
                  f'{pad}    strokeLineCap = StrokeCap.Round,',
                  f'{pad}    strokeLineJoin = StrokeJoin.Round,',
                  f'{pad}) {{']
        lines += kotlin_commands(commands, 12)
        lines.append(f'{pad}}}')
    return lines


def kotlin_property(cache, receiver, name, vector_name, shapes, auto_mirror):
    lines = [f'private var {cache}: ImageVector? = null',
             '',
             f'public val {receiver}.{name}: ImageVector',
             f'    get() = {cache} ?: ImageVector.Builder(',
             f'        name = "{vector_name}",',
             '        defaultWidth = 24.dp,',
             '        defaultHeight = 24.dp,',
             '        viewportWidth = 24f,',
             '        viewportHeight = 24f,',
             f'        autoMirror = {"true" if auto_mirror else "false"},',
             '    ).apply {']
    lines += kotlin_body(shapes)
    lines += [f'    }}.build().also {{ {cache} = it }}', '']
    return lines


def icons_object_source():
    styles = '\n'.join(f'    public object {style}' for style in MATERIAL_STYLES)
    mirrored = '\n'.join(f'        public object {style}' for style in MATERIAL_STYLES)
    return (KOTLIN_HEADER + '\n\npackage ' + KOTLIN_PACKAGE + '\n\npublic object Icons {\n'
            + styles + '\n    public val Default: Filled get() = Filled'
            + '\n\n    public object AutoMirrored {\n' + mirrored + '\n    }\n}\n')


def miuix_object_source():
    weights = '\n'.join(f'    public object {weight}' for weight in MIUIX_WEIGHTS)
    return (KOTLIN_HEADER + '\n\npackage ' + MIUIX_PACKAGE + '\n\npublic object MiuixIcons {\n'
            + weights + '\n}\n')


def scan(skip):
    """Return (material combos, miuix declarations, referenced drawables)."""
    material = set()
    miuix = {}
    drawables = set()
    for module in sorted(ROOT.iterdir()):
        src = module / 'src'
        if not src.is_dir():
            continue
        for path in src.rglob('*'):
            if path.suffix not in ('.kt', '.xml') or not path.is_file():
                continue
            if any(part in ('build', '.cxx') for part in path.parts):
                continue
            if any(str(path).startswith(str(skip_dir)) for skip_dir in skip):
                continue
            raw = path.read_text(encoding='utf-8', errors='replace')
            text = code_only(raw) if path.suffix == '.kt' else raw
            for match in MATERIAL_REF.finditer(text):
                mirrored = bool(match.group(1))
                style = match.group(2)
                material.add((mirrored, 'Filled' if style == 'Default' else style, match.group(3)))
            for match in MATERIAL_IMPORT.finditer(text):
                material.add((bool(match.group(1)), STYLE_BY_PACKAGE[match.group(2)], match.group(3)))
            if 'MiuixIcons' in text:
                aliases = {m.group(3) or m.group(2): (m.group(1), m.group(2))
                           for m in MIUIX_IMPORT.finditer(text)}
                wildcards = {m.group(1) for m in MIUIX_WILD.finditer(text)}
                usages = [(m.group(1), m.group(2)) for m in MIUIX_REF.finditer(text)]
                usages += [(None, m.group(1)) for m in MIUIX_FLAT.finditer(text)
                           if m.group(1) not in MIUIX_WEIGHTS]
                for weight, name in usages:
                    package = 'basic' if weight == 'Basic' else 'extended'
                    if name in aliases:
                        declared_package, declared = aliases[name]
                        if declared_package != package:
                            raise SystemExit(
                                f'{path}: MiuixIcons.{weight + "." if weight else ""}{name} is '
                                f'imported from {declared_package} but used as {package}')
                    elif package in wildcards:
                        declared = name
                    else:
                        raise SystemExit(
                            f'{path}: cannot resolve MiuixIcons.'
                            f'{weight + "." if weight else ""}{name} to an import')
                    miuix.setdefault((package, declared), set()).add((weight, name))
            for match in DRAWABLE_REF.finditer(text):
                drawables.add(match.group(1))
    return material, miuix, drawables


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--lucide', required=True, type=Path)
    parser.add_argument('--map', type=Path, default=ROOT / 'scripts/lucide_icon_map.csv')
    parser.add_argument('--kotlin', type=Path)
    parser.add_argument('--canonical', type=Path)
    parser.add_argument('--drawables', type=Path)
    parser.add_argument('--migrate-imports', action='store_true')
    parser.add_argument('--manifest', type=Path, default=ROOT / 'artwork/curated-icons/lucide.json')
    args = parser.parse_args()
    for name in ('map', 'kotlin', 'canonical', 'drawables', 'manifest'):
        value = getattr(args, name)
        if value is not None:
            setattr(args, name, value.resolve())
    if not (args.kotlin or args.canonical or args.drawables or args.migrate_imports):
        raise SystemExit('nothing to do: pass at least one target')

    with args.map.open(encoding='utf-8-sig', newline='') as handle:
        rows = list(csv.DictReader(handle))
    mapping = {}
    for row in rows:
        lucide = (row.get('lucide') or '').split('|')[0].strip()
        if lucide:
            mapping.setdefault((row.get('source'), row.get('semantic')), lucide)

    skip = [VENDORED_MATERIAL]
    if args.kotlin:
        skip.append(args.kotlin / KOTLIN_RELATIVE)

    source = LucideSource(args.lucide)
    version = source.version()
    material, miuix, drawables = scan(skip)

    wanted = {}
    missing = set()
    for mirrored, style, name in sorted(material):
        lucide = mapping.get(('material', name))
        if lucide is None:
            missing.add(f'material {style}.{name}')
            continue
        wanted.setdefault(lucide, []).append(('material', mirrored, style, name))
    for (package, declared), usages in sorted(miuix.items()):
        keys = [declared] + sorted({name for _, name in usages})
        lucide = next((mapping[('miuix', key)] for key in keys
                       if ('miuix', key) in mapping), None)
        if lucide is None:
            missing.add(f'miuix {package}.{declared}')
            continue
        ordered = sorted(usages, key=lambda usage: (usage[0] or '', usage[1]))
        wanted.setdefault(lucide, []).append(('miuix', package, declared, ordered))
    if args.drawables:
        for name in sorted(drawables):
            lucide = mapping.get(('drawable', name))
            if lucide is not None:
                wanted.setdefault(lucide, [])
    if missing:
        raise SystemExit('no lucide mapping for: ' + ', '.join(sorted(missing)))

    shapes = {name: load_icon(source, name) for name in sorted(wanted)}
    files = {}

    def record(path):
        files[path.resolve().relative_to(ROOT).as_posix()] = hashlib.sha256(
            path.read_bytes()).hexdigest()

    if args.kotlin:
        base = args.kotlin / KOTLIN_RELATIVE
        (base / 'miuix').mkdir(parents=True, exist_ok=True)
        (base / 'Icons.kt').write_text(icons_object_source(), encoding='utf-8')
        record(base / 'Icons.kt')
        (base / 'miuix' / 'MiuixIcons.kt').write_text(miuix_object_source(), encoding='utf-8')
        record(base / 'miuix' / 'MiuixIcons.kt')
        for lucide, targets in sorted(wanted.items()):
            for target in targets:
                if target[0] == 'material':
                    _, mirrored, style, name = target
                    package = KOTLIN_PACKAGE + ('.automirrored.' if mirrored else '.') + style.lower()
                    receiver = ('Icons.AutoMirrored.' if mirrored else 'Icons.') + style
                    vector_name = ('AutoMirrored.' if mirrored else '') + f'{style}.{name}'
                    directory = base / ('automirrored/' if mirrored else '') / style.lower()
                    directory.mkdir(parents=True, exist_ok=True)
                    path = directory / f'{name}.kt'
                    lines = [KOTLIN_HEADER, '', f'package {package}', '']
                    lines += KOTLIN_IMPORTS + [f'import {KOTLIN_PACKAGE}.Icons', '']
                    lines += kotlin_property('_' + name[0].lower() + name[1:], receiver, name,
                                            vector_name, shapes[lucide], mirrored)
                    path.write_text('\n'.join(lines), encoding='utf-8')
                    record(path)
                else:
                    _, package, declared, usages = target
                    directory = base / 'miuix' / package
                    directory.mkdir(parents=True, exist_ok=True)
                    lines = [KOTLIN_HEADER, '', f'package {MIUIX_PACKAGE}.{package}', '']
                    lines += KOTLIN_IMPORTS + [f'import {MIUIX_PACKAGE}.MiuixIcons', '']
                    for weight, name in usages:
                        cache = '_' + declared[0].lower() + declared[1:] + (weight or '')
                        receiver = 'MiuixIcons' + (f'.{weight}' if weight else '')
                        vector_name = f'{weight}.{declared}' if weight else declared
                        lines += kotlin_property(cache, receiver, declared, vector_name,
                                                 shapes[lucide], False)
                    path = directory / f'{declared}.kt'
                    path.write_text('\n'.join(lines), encoding='utf-8')
                    record(path)

    if args.canonical or args.drawables:
        for lucide in sorted(shapes):
            if args.canonical:
                args.canonical.mkdir(parents=True, exist_ok=True)
                path = args.canonical / f"lucide_{lucide.replace('-', '_')}.xml"
                path.write_text(vector_xml(shapes[lucide]), encoding='utf-8')
                record(path)

    skipped = []
    if args.drawables:
        for name in sorted(drawables):
            lucide = mapping.get(('drawable', name))
            if lucide is None or lucide not in shapes:
                continue
            path = args.drawables / f'{name}.xml'
            if not path.is_file():
                skipped.append(f'{name} (missing)')
                continue
            root = ElementTree.fromstring(path.read_text(encoding='utf-8'))
            if root.tag != 'vector':
                skipped.append(f'{name} (not a <vector>)')
                continue
            if root.find('group') is not None:
                skipped.append(f'{name} (has <group>)')
                continue
            width = root.get(ANDROID_NS + 'width')
            height = root.get(ANDROID_NS + 'height')
            if not width or not height:
                skipped.append(f'{name} (no intrinsic size)')
                continue
            extra = []
            for attribute in ('tint', 'alpha', 'autoMirrored'):
                value = root.get(ANDROID_NS + attribute)
                if value is not None:
                    extra.append(f'android:{attribute}="{value}"')
            path.write_text(vector_xml(shapes[lucide], width, height, extra), encoding='utf-8')
            record(path)

    if args.migrate_imports:
        migrated = 0
        for module in sorted(ROOT.iterdir()):
            src = module / 'src'
            if not src.is_dir():
                continue
            for path in src.rglob('*.kt'):
                if not path.is_file() or any(part == 'build' for part in path.parts):
                    continue
                if any(str(path).startswith(str(skip_dir)) for skip_dir in skip):
                    continue
                text = path.read_text(encoding='utf-8')
                updated = replace_code_only(text, OLD_MATERIAL_PREFIX, KOTLIN_PACKAGE + '.')
                updated = replace_code_only(updated, OLD_MIUIX_PREFIX, MIUIX_PACKAGE + '.')
                if updated != text:
                    path.write_text(updated, encoding='utf-8')
                    migrated += 1
        print(f'migrated icon imports in {migrated} files')

    if files:
        args.manifest.parent.mkdir(parents=True, exist_ok=True)
        args.manifest.write_text(json.dumps({
            'coordinate': f'npm:lucide-static@{version}',
            'license': 'ISC',
            'iconCount': len(shapes),
            'files': files,
        }, indent=2, sort_keys=True) + '\n', encoding='utf-8')
        print(f'lucide-static v{version}: {len(shapes)} icons, {len(files)} files written')
    if skipped:
        print('drawables left untouched: ' + ', '.join(skipped))


if __name__ == '__main__':
    main()