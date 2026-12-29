"""Assemble native Patchouli resources. All actions use Patchouli and JEI."""
from pathlib import Path
import json
import re

base = Path(__file__).resolve().parent
ns = 'friends_guide:'
root = 'assets/friends_guide/patchouli_books/field_guide/en_us/'
data = {}
categories = {}
entries = {}
targets = set()
stacks = set()
recipes = set()
icons = {}
book = 'patchouli:guide_book[patchouli:book="{}"]'
aliases = {
    'field': book.format('friends_guide:field_guide'),
    'bees': book.format('productivebees:guide'),
    'hex': book.format('hexcasting:thehexbook'),
    'iron': book.format('irons_spellbooks:iss_guide_book'),
}
current = None


def stack(value):
    value = aliases.get(value, value)
    if ':' not in value:
        value = 'minecraft:' + value
    if not re.fullmatch(r'[a-z0-9._-]+:[a-z0-9_./-]+(?:\[[^()\n]+\])?', value):
        raise ValueError(f'Bad stack {value!r}')
    stacks.add(value)
    return value


def rich(text, collect=None):
    """[item|label] is a JEI link. [>entry#anchor|label] stays inside the book."""
    def link(match):
        key, label = match.groups()
        if key.startswith('>'):
            href = key[1:].replace('.', '/')
            targets.add(href)
            command = 'l:' + ns + href
            color = '9D420D'
        else:
            item = stack(key)
            if collect is not None and item not in collect:
                collect.append(item)
            command = 'cfitem:' + item
            color = '13634F'
        # Patchouli 93 uses a span's remaining width as the first line's hitbox.
        # Split at word boundaries without ending the active link or hover cluster.
        label = re.sub(r'([ -])', r'\1$(#'+color+')', label)
        return '$(' + command + ')' + label + '$(/l)'
    text = re.sub(r'\[([^\[\]|\n]+)\|([^\[\]\n|]+)\]', link, text)
    text = re.sub(r'\*\*(.+?)\*\*', r'$(bold)\1$()', text)
    return text.replace('\n\n', '$(br2)').replace('\n', '$(br)')


def chapter(code, title, icon, intro, parent=None, order=None):
    if code in categories or code in entries:
        raise ValueError(code)
    obj = dict(name=title, description=rich(intro), icon=stack(icon),
               sortnum=order if order is not None else int(code))
    # Keep the existing IDs (including saved bookmarks) when lifting Routes to the front page.
    if not parent and code != '05/routes' and obj['sortnum'] >= 6:
        obj['sortnum'] += 1
    if parent:
        if parent not in categories:
            raise ValueError(parent)
        obj['parent'] = ns + parent
    categories[code] = obj


def entry(code, title, icon, parent=None, order=None):
    global current
    code = code.replace('.', '/')
    category = parent or code.split('/')[0]
    if category not in categories or code in entries or code in categories:
        raise ValueError(code)
    current = dict(name=title, category=ns+category, icon=stack(icon),
                   sortnum=order if order is not None else int(code.split('/')[-1]),
                   read_by_default=False, pages=[])
    entries[code] = current


def template(key, count, size, picture):
    path = root+'templates/'+key+'.json'
    if path in data:
        return
    parts = [dict(type='patchouli:header', text='#heading', x=58, y=0,
                  scale=size, color='633219', centered=True)]
    y = 14
    if picture:
        parts.append(dict(type='patchouli:image', image='#drawing', x=0, y=y,
                          width=232, height=100, texture_width=232, texture_height=100, scale=0.5))
        y += 55
    parts.append(dict(type='patchouli:text', text='#text', x=0, y=y,
                      color='35291E', max_width=116, line_height=9))
    width = min(29, 116 // max(1, count))
    for i in range(count):
        parts.append(dict(type='patchouli:item', item='#slot'+str(i),
                          x=50 + (2*i+1-count)*width//2, y=131,
                          framed=count<=4, link_recipe=False))
    data[path] = dict(components=parts)


def p(title, text, *, extra=(), anchor=None, image=None, scale=1, map_items=True):
    """All item names are active in prose. Repeat native icons for tooltips and R/U."""
    items = []
    obj = dict(heading=title, text=rich(text, items))
    for i in extra:
        s = stack(i)
        if s not in items:
            items.append(s)
    if len(items) > 6:
        raise ValueError(f'Too many icons: {title} {items}')
    key = ('figure' if image else 'sheet')+str(len(items))+'_'+str(round(scale*100))
    template(key, len(items), scale, image)
    obj['type'] = ns + key
    if image:
        obj['drawing'] = ns+'textures/guide/'+image+'.png'
    if anchor:
        obj['anchor'] = anchor
    for i, s in enumerate(items):
        obj['slot'+str(i)] = s
        if map_items and '[' not in s and s not in icons:
            icons[s] = current['name']
            current.setdefault('extra_recipe_mappings', {})[s] = len(current['pages'])
    current['pages'].append(obj)


def craft(first, second=None, text=None, title=None):
    obj = dict(type='patchouli:crafting', recipe=first)
    recipes.add(first)
    if second:
        obj['recipe2'] = second
        recipes.add(second)
    if text:
        obj['text'] = rich(text)
    if title:
        obj['title'] = title
    current['pages'].append(obj)


def finish():
    for href in targets:
        key, _, tag = href.partition('#')
        if key not in entries and key not in categories:
            raise ValueError(f'Unknown destination {href}')
        if tag and not any(page.get('anchor') == tag for page in entries[key]['pages']):
            raise ValueError(f'Unknown anchor {href}')
    for code, obj in categories.items():
        data[root+'categories/'+code+'.json'] = obj
    for code, obj in entries.items():
        if not obj['pages']:
            raise ValueError(code)
        data[root+'entries/'+code+'.json'] = obj
    return {path:(json.dumps(obj, ensure_ascii=False, indent=2)+'\n').encode()
            for path, obj in data.items()}
