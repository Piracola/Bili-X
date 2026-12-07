#!/usr/bin/env python3
"""Generate the icon surface BiliX uses from any supported icon library.

Usage:
    python scripts/gen_icons.py --library lucide --source <package dir or .tgz> [targets]

Targets (at least one required):
    --kotlin DIR       Kotlin facade: Icons / MiuixIcons objects plus one file per icon
    --canonical DIR    canonical <library>_*.xml drawables
    --drawables DIR    overwrite existing icon drawables in place (file names unchanged)
    --migrate-imports  rewrite androidx / miuix icon imports to the generated packages

Swapping the icon library is one flag once the map CSV has a column for it.
--library picks that column and the adapter that knows the library's layout.
The default map, scripts/lucide_icon_map.csv, carries only a lucide column, so
another library needs --map with a CSV that has its column; --emit on its own
names its icons directly and reads no map. Everything the app references keeps
its name and its slot; only the vector geometry changes, so no call site is
touched when the library changes.

Slots
-----
The app asks for a slot, never for a library-specific weight:

    outline   default stroke / outline
    filled    solid, used for selected and emphasised states
    light     thinner outline
    bold      heavier outline

Each library maps slots onto its own assets. A slot the library does not have
falls back to outline, and the fallback is recorded in the manifest.

Sources
-------
lucide-static (ISC): one stroke outline per icon, 24 viewport.
@phosphor-icons/core (MIT): regular / fill / light / bold per icon, 256 viewport,
drawn as filled outlines rather than strokes.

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

KOTLIN_PACKAGE = 'com.android.bilix.app.core.ui.icons'
MIUIX_PACKAGE = KOTLIN_PACKAGE + '.miuix'
KOTLIN_RELATIVE = 'com/android/bilix/app/core/ui/icons'
OLD_MATERIAL_PREFIX = 'androidx.compose.material.icons.'
OLD_MIUIX_PREFIX = 'top.yukonga.miuix.kmp.icon.'
VENDORED_MATERIAL = ROOT / 'material-icons/src/main/kotlin/androidx'
GENERATED_FACADE = ROOT / 'material-icons/src/main/kotlin' / KOTLIN_RELATIVE

MATERIAL_STYLES = ('Filled', 'Outlined', 'Rounded', 'Sharp', 'TwoTone')
MIUIX_WEIGHTS = ('Basic', 'Light', 'Regular', 'Medium', 'Demibold', 'Fill')

SLOTS = ('outline', 'filled', 'light', 'bold')
MATERIAL_SLOT = {'Filled': 'filled', 'Outlined': 'outline', 'Rounded': 'outline',
                 'Sharp': 'outline', 'TwoTone': 'outline', 'Default': 'filled'}
MIUIX_SLOT = {'Basic': 'outline', 'Light': 'light', 'Regular': 'outline',
              'Medium': 'bold', 'Demibold': 'bold', 'Fill': 'filled'}
STYLE_BY_PACKAGE = {'filled': 'Filled', 'outlined': 'Outlined', 'rounded': 'Rounded',
                    'sharp': 'Sharp', 'twotone': 'TwoTone'}

NUM = re.compile(r'[-+]?(?:\d+\.\d*|\.\d+|\d+)(?:[eE][-+]?\d+)?')
CMD = re.compile(r'[MmLlHhVvCcSsQqTtAaZz]')
ARITY = {'M': 2, 'L': 2, 'H': 1, 'V': 1, 'C': 6, 'S': 4, 'Q': 4, 'T': 2, 'A': 7}

MATERIAL_REF = re.compile(
    r'(?<![A-Za-z0-9_])Icons\s*\.\s*(AutoMirrored\s*\.\s*)?'
    r'(Filled|Outlined|Rounded|Sharp|TwoTone|Default)\s*\.\s*([A-Za-z0-9_]+)')
MATERIAL_IMPORT = re.compile(
    r'^import\s+(?:' + re.escape(OLD_MATERIAL_PREFIX) + '|' + re.escape(KOTLIN_PACKAGE + '.') + r')'
    r'(automirrored\.)?(filled|outlined|rounded|sharp|twotone)\.([A-Za-z0-9_]+)'
    r'(?:\s+as\s+([A-Za-z0-9_]+))?\s*$', re.M)
MIUIX_REF = re.compile(
    r'(?<![A-Za-z0-9_])MiuixIcons\s*\.\s*(Basic|Light|Regular|Medium|Demibold|Fill)\s*\.\s*([A-Za-z0-9_]+)')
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


def shape_commands(element, source):
    """Yield (commands, mode) for one SVG shape element; mode is 'fill' or 'stroke'."""
    tag = element.tag.replace(SVG_NS, '')
    get = element.get
    if get('transform'):
        raise ValueError(f'unsupported transform on <{tag}>: {get("transform")!r}')
    if tag in ('g', 'svg'):
        for child in element:
            yield from shape_commands(child, source)
        return
    mode = source.mode(element, tag)
    if tag == 'path':
        yield parse_path(get('d', '')), mode
    elif tag == 'circle':
        yield circle_commands(float(get('cx', 0)), float(get('cy', 0)), float(get('r', 0))), mode
    elif tag == 'ellipse':
        yield ellipse_commands(float(get('cx', 0)), float(get('cy', 0)),
                               float(get('rx', 0)), float(get('ry', 0))), mode
    elif tag == 'rect':
        yield rect_commands(float(get('x', 0)), float(get('y', 0)), float(get('width', 0)),
                            float(get('height', 0)), float(get('rx', 0) or 0),
                            float(get('ry', 0) or 0) if get('ry') else None), mode
    elif tag == 'line':
        yield parse_path(f'M{number(get("x1", 0))} {number(get("y1", 0))}'
                         f'L{number(get("x2", 0))} {number(get("y2", 0))}'), mode
    elif tag in ('polyline', 'polygon'):
        yield points_commands(get('points', ''), tag == 'polygon'), mode
    else:
        raise ValueError(f'unsupported element <{tag}>')


class IconSource:
    """Adapter for one icon library: where its assets live and how slots map onto them."""

    library = ''
    coordinate_prefix = ''
    license = ''
    viewport = 24.0
    stroke_width = 2.0
    slots = {}
    root_marker = ''

    def __init__(self, target):
        self.target = Path(target)
        self.archive = None
        if self.target.is_file():
            self.archive = tarfile.open(self.target)
        elif not (self.target / self.root_marker).is_dir():
            raise SystemExit(
                f'--source must be a {self.library} package directory or .tgz: {self.target}')

    def read(self, relative):
        if self.archive:
            try:
                member = self.archive.extractfile(f'package/{relative}')
            except KeyError:
                return None
            return member.read().decode('utf-8') if member else None
        path = self.target / relative
        return path.read_text(encoding='utf-8') if path.is_file() else None

    def version(self):
        raw = self.read('package.json')
        return json.loads(raw)['version'] if raw else 'unknown'

    def coordinate(self, version):
        return f'{self.coordinate_prefix}@{version}'

    def asset(self, name, slot):
        raise NotImplementedError

    def svg(self, name, slot):
        return self.read(self.asset(name, slot))

    def mode(self, element, tag):
        raise NotImplementedError

    def banner(self, version):
        return (f'Generated by scripts/gen_icons.py from {self.coordinate(version)} '
                f'({self.license}).')


class LucideSource(IconSource):
    library = 'lucide'
    coordinate_prefix = 'npm:lucide-static'
    license = 'ISC'
    viewport = 24.0
    stroke_width = 2.0
    root_marker = 'icons'
    slots = {slot: 'icons' for slot in SLOTS}

    def asset(self, name, slot):
        return f'icons/{name}.svg'

    def mode(self, element, tag):
        return 'fill' if element.get('fill') not in (None, '', 'none') else 'stroke'


class PhosphorSource(IconSource):
    library = 'phosphor'
    coordinate_prefix = 'npm:@phosphor-icons/core'
    license = 'MIT'
    viewport = 256.0
    stroke_width = 0.0
    root_marker = 'assets'
    slots = {'outline': 'regular', 'filled': 'fill', 'light': 'light', 'bold': 'bold'}

    def asset(self, name, slot):
        variant = self.slots[slot]
        suffix = '' if variant == 'regular' else f'-{variant}'
        return f'assets/{variant}/{name}{suffix}.svg'

    def mode(self, element, tag):
        if element.get('stroke'):
            raise ValueError(f'phosphor <{tag}> carries a stroke, which this adapter cannot render')
        return 'fill'


SOURCES = {'lucide': LucideSource, 'phosphor': PhosphorSource}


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


def load_icon(source, name, slot, fallbacks):
    """Return the shapes for one slot, falling back to outline when the library lacks it."""
    for candidate in (slot, 'outline'):
        svg = source.svg(name, candidate)
        if svg is None:
            continue
        if candidate != slot:
            fallbacks[f'{name}:{slot}'] = candidate
        shapes = list(shape_commands(ElementTree.fromstring(svg), source))
        if not shapes:
            raise SystemExit(f'no shapes parsed for {source.library} {name} ({candidate})')
        for commands, _ in shapes:
            if not commands_close(parse_path(path_data(commands)), commands):
                raise SystemExit(f'path round-trip mismatch for {source.library} {name}')
        return shapes
    raise SystemExit(f'missing {source.library} icon: {name} ({slot})')


def vector_xml(shapes, source, banner, width='24dp', height='24dp', extra=()):
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             f'<!-- {banner} Do not edit. -->',
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             f'    android:width="{width}"',
             f'    android:height="{height}"',
             f'    android:viewportWidth="{number(source.viewport)}"',
             f'    android:viewportHeight="{number(source.viewport)}"']
    lines += [f'    {attribute}' for attribute in extra]
    lines.append('>')
    for commands, mode in shapes:
        lines += ['    <path',
                  f'        android:pathData="{path_data(commands)}"']
        if mode == 'fill':
            lines.append('        android:fillColor="#FF000000" />')
        else:
            lines += ['        android:fillColor="#00000000"',
                      '        android:strokeColor="#FF000000"',
                      f'        android:strokeWidth="{number(source.stroke_width)}"',
                      '        android:strokeLineCap="round"',
                      '        android:strokeLineJoin="round" />']
    lines.append('</vector>')
    return '\n'.join(lines) + '\n'


KOTLIN_IMPORTS = [
    'import androidx.compose.ui.graphics.Color',
    'import androidx.compose.ui.graphics.SolidColor',
    'import androidx.compose.ui.graphics.StrokeCap',
    'import androidx.compose.ui.graphics.StrokeJoin',
    'import androidx.compose.ui.graphics.vector.ImageVector',
    'import androidx.compose.ui.graphics.vector.path',
    'import androidx.compose.ui.unit.dp',
]


def kotlin_body(shapes, source):
    lines = []
    pad = ' ' * 8
    for commands, mode in shapes:
        lines.append(f'{pad}path(')
        if mode == 'fill':
            lines.append(f'{pad}    fill = SolidColor(Color.Black),')
        else:
            lines += [f'{pad}    stroke = SolidColor(Color.Black),',
                      f'{pad}    strokeLineWidth = {kotlin_number(source.stroke_width)},',
                      f'{pad}    strokeLineCap = StrokeCap.Round,',
                      f'{pad}    strokeLineJoin = StrokeJoin.Round,']
        lines.append(f'{pad}) {{')
        lines += kotlin_commands(commands, 12)
        lines.append(f'{pad}}}')
    return lines


def kotlin_property(cache, receiver, name, vector_name, shapes, source, auto_mirror):
    lines = [f'private var {cache}: ImageVector? = null',
             '',
             f'public val {receiver}.{name}: ImageVector',
             f'    get() = {cache} ?: ImageVector.Builder(',
             f'        name = "{vector_name}",',
             '        defaultWidth = 24.dp,',
             '        defaultHeight = 24.dp,',
             f'        viewportWidth = {kotlin_number(source.viewport)},',
             f'        viewportHeight = {kotlin_number(source.viewport)},',
             f'        autoMirror = {"true" if auto_mirror else "false"},',
             '    ).apply {']
    lines += kotlin_body(shapes, source)
    lines += [f'    }}.build().also {{ {cache} = it }}', '']
    return lines


def icons_object_source(header):
    styles = '\n'.join(f'    public object {style}' for style in MATERIAL_STYLES)
    mirrored = '\n'.join(f'        public object {style}' for style in MATERIAL_STYLES)
    return (header + '\n\npackage ' + KOTLIN_PACKAGE + '\n\npublic object Icons {\n'
            + styles + '\n    public val Default: Filled get() = Filled'
            + '\n\n    public object AutoMirrored {\n' + mirrored + '\n    }\n}\n')


def miuix_object_source(header):
    weights = '\n'.join(f'    public object {weight}' for weight in MIUIX_WEIGHTS)
    return (header + '\n\npackage ' + MIUIX_PACKAGE + '\n\npublic object MiuixIcons {\n'
            + weights + '\n}\n')


def drawable_slot(name):
    return 'filled' if {'fill', 'filled'} & set(name.split('_')) else 'outline'


def canonical_name(library, name, slot):
    base = f'{library}_{name.replace("-", "_")}'
    return base if slot == 'outline' else f'{base}_{slot}'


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
    parser.add_argument('--library', required=True, choices=sorted(SOURCES))
    parser.add_argument('--source', required=True, type=Path)
    parser.add_argument('--map', type=Path, default=ROOT / 'scripts/lucide_icon_map.csv')
    parser.add_argument('--kotlin', type=Path)
    parser.add_argument('--canonical', type=Path)
    parser.add_argument('--drawables', type=Path)
    parser.add_argument('--migrate-imports', action='store_true')
    parser.add_argument('--emit-dir', type=Path,
                        help='write new drawables named by --emit instead of overwriting')
    parser.add_argument('--emit', action='append', default=[], metavar='NAME=ICON:SLOT',
                        help='repeatable; NAME is the resource stem, ICON the library name')
    parser.add_argument('--manifest', type=Path)
    args = parser.parse_args()
    for name in ('map', 'kotlin', 'canonical', 'drawables', 'emit_dir', 'manifest'):
        value = getattr(args, name)
        if value is not None:
            setattr(args, name, value.resolve())
    emit = []
    for spec in args.emit:
        stem, _, rest = spec.partition('=')
        icon, _, slot = rest.partition(':')
        if not stem or not icon or slot not in SLOTS:
            raise SystemExit(f'bad --emit {spec!r}; expected NAME=ICON:SLOT with SLOT in {SLOTS}')
        emit.append((stem, icon, slot))
    if emit and not args.emit_dir:
        raise SystemExit('--emit needs --emit-dir')
    # 只请求 --emit 时不读映射表、不扫描全仓、也不写默认 manifest：--emit 已经给出完整的
    # 图标名与槽位，这样新增少数图标不必先补齐整张映射表，提交里的 drawable 也能只靠脚本
    # 复现而不留下额外的未跟踪文件。
    emit_only = bool(emit) and not (args.kotlin or args.canonical or args.drawables
                                    or args.migrate_imports)
    if args.manifest is None and not emit_only:
        args.manifest = ROOT / 'artwork/curated-icons' / f'{args.library}.json'
    if not (args.kotlin or args.canonical or args.drawables or args.emit_dir
            or args.migrate_imports):
        raise SystemExit('nothing to do: pass at least one target')

    mapping = {}
    if not emit_only:
        with args.map.open(encoding='utf-8-sig', newline='') as handle:
            reader = csv.DictReader(handle)
            fieldnames = reader.fieldnames or []
            if args.library not in fieldnames:
                raise SystemExit(
                    f'{args.map} has no "{args.library}" column; add it and map every semantic')
            rows = list(reader)
        for row in rows:
            chosen = (row.get(args.library) or '').split('|')[0].strip()
            if chosen:
                mapping.setdefault((row.get('source'), row.get('semantic')), chosen)

    skip = [VENDORED_MATERIAL, GENERATED_FACADE]
    if args.kotlin:
        skip.append(args.kotlin / KOTLIN_RELATIVE)

    source = SOURCES[args.library](args.source)
    version = source.version()
    banner = source.banner(version)
    kotlin_header = '// ' + banner + ' Do not edit.'
    material, miuix, drawables = (set(), {}, set()) if emit_only else scan(skip)

    wanted = {}
    missing = set()
    for mirrored, style, name in sorted(material):
        icon = mapping.get(('material', name))
        if icon is None:
            missing.add(f'material {style}.{name}')
            continue
        wanted.setdefault((icon, MATERIAL_SLOT[style]), []).append(
            ('material', mirrored, style, name))
    for (package, declared), usages in sorted(miuix.items()):
        keys = [declared] + sorted({name for _, name in usages})
        icon = next((mapping[('miuix', key)] for key in keys
                     if ('miuix', key) in mapping), None)
        if icon is None:
            missing.add(f'miuix {package}.{declared}')
            continue
        for weight, name in sorted(usages, key=lambda usage: (usage[0] or '', usage[1])):
            slot = MIUIX_SLOT[weight] if weight else 'outline'
            wanted.setdefault((icon, slot), []).append(('miuix', package, declared, weight, name))
    if args.drawables:
        for name in sorted(drawables):
            icon = mapping.get(('drawable', name))
            if icon is not None:
                wanted.setdefault((icon, drawable_slot(name)), [])
    for stem, icon, slot in emit:
        wanted.setdefault((icon, slot), [])
    if missing:
        raise SystemExit(f'no {args.library} mapping for: ' + ', '.join(sorted(missing)))

    fallbacks = {}
    shapes = {key: load_icon(source, key[0], key[1], fallbacks) for key in sorted(wanted)}
    files = {}

    def record(path):
        files[path.resolve().relative_to(ROOT).as_posix()] = hashlib.sha256(
            path.read_bytes()).hexdigest()

    if args.kotlin:
        base = args.kotlin / KOTLIN_RELATIVE
        (base / 'miuix').mkdir(parents=True, exist_ok=True)
        (base / 'Icons.kt').write_text(icons_object_source(kotlin_header), encoding='utf-8')
        record(base / 'Icons.kt')
        (base / 'miuix' / 'MiuixIcons.kt').write_text(miuix_object_source(kotlin_header),
                                                     encoding='utf-8')
        record(base / 'miuix' / 'MiuixIcons.kt')
        miuix_files = {}
        for (icon, slot), targets in sorted(wanted.items()):
            for target in targets:
                if target[0] == 'material':
                    _, mirrored, style, name = target
                    package = KOTLIN_PACKAGE + ('.automirrored.' if mirrored else '.') + style.lower()
                    receiver = ('Icons.AutoMirrored.' if mirrored else 'Icons.') + style
                    vector_name = ('AutoMirrored.' if mirrored else '') + f'{style}.{name}'
                    directory = base / ('automirrored/' if mirrored else '') / style.lower()
                    directory.mkdir(parents=True, exist_ok=True)
                    path = directory / f'{name}.kt'
                    lines = [kotlin_header, '', f'package {package}', '']
                    lines += KOTLIN_IMPORTS + [f'import {KOTLIN_PACKAGE}.Icons', '']
                    lines += kotlin_property('_' + name[0].lower() + name[1:],
                                            receiver, name, vector_name, shapes[(icon, slot)],
                                            source, mirrored)
                    path.write_text('\n'.join(lines), encoding='utf-8')
                    record(path)
                else:
                    _, package, declared, weight, name = target
                    path = base / 'miuix' / package / f'{declared}.kt'
                    lines, seen = miuix_files.setdefault(path, ([], set()))
                    receiver = 'MiuixIcons' + (f'.{weight}' if weight else '')
                    if (receiver, declared) in seen:
                        continue
                    seen.add((receiver, declared))
                    if not lines:
                        lines.extend([kotlin_header, '', f'package {MIUIX_PACKAGE}.{package}', ''])
                        lines.extend(KOTLIN_IMPORTS + [f'import {MIUIX_PACKAGE}.MiuixIcons', ''])
                    cache = '_' + declared[0].lower() + declared[1:] + (weight or '')
                    vector_name = f'{weight}.{declared}' if weight else declared
                    lines.extend(kotlin_property(cache, receiver, declared, vector_name,
                                                 shapes[(icon, slot)], source, False))
        for path, (lines, _) in sorted(miuix_files.items()):
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text('\n'.join(lines), encoding='utf-8')
            record(path)

    if args.canonical:
        args.canonical.mkdir(parents=True, exist_ok=True)
        for (icon, slot) in sorted(shapes):
            path = args.canonical / f'{canonical_name(args.library, icon, slot)}.xml'
            path.write_text(vector_xml(shapes[(icon, slot)], source, banner), encoding='utf-8')
            record(path)

    skipped = []
    if args.drawables:
        for name in sorted(drawables):
            icon = mapping.get(('drawable', name))
            if icon is None or (icon, drawable_slot(name)) not in shapes:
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
            path.write_text(vector_xml(shapes[(icon, drawable_slot(name))], source, banner,
                                       width, height, extra), encoding='utf-8')
            record(path)

    if args.emit_dir:
        args.emit_dir.mkdir(parents=True, exist_ok=True)
        for stem, icon, slot in emit:
            path = args.emit_dir / f'{stem}.xml'
            path.write_text(vector_xml(shapes[(icon, slot)], source, banner), encoding='utf-8')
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

    if files and args.manifest is not None:
        args.manifest.parent.mkdir(parents=True, exist_ok=True)
        args.manifest.write_text(json.dumps({
            'library': source.library,
            'coordinate': source.coordinate(version),
            'license': source.license,
            'viewport': source.viewport,
            'slots': {slot: source.slots[slot] for slot in SLOTS},
            'degenerateSlots': [slot for slot in SLOTS if slot != 'outline'
                                and source.slots[slot] == source.slots['outline']],
            'iconCount': len({icon for icon, _ in shapes}),
            'shapeCount': len(shapes),
            'fallbacks': fallbacks,
            'files': files,
        }, indent=2, sort_keys=True) + '\n', encoding='utf-8')
        print(f'{source.coordinate(version)}: {len({icon for icon, _ in shapes})} icons, '
              f'{len(shapes)} shapes, {len(files)} files written')
    if fallbacks:
        print(f'slots without a {source.library} asset, drawn as outline: '
              + ', '.join(sorted(fallbacks)))
    if skipped:
        print('drawables left untouched: ' + ', '.join(skipped))


if __name__ == '__main__':
    main()
