#!/usr/bin/env python3
"""Writes the mod's assets and data for every Minecraft version, in the format each of them reads.

    python3 tools/generate.py

Edit the texts in stories.py, the camps in camps.py and the textures in textures.py, not the generated files.
"""
import json
import shutil
from pathlib import Path

import camps
import nbt
import stories
import textures

ROOT = Path(__file__).resolve().parent.parent
MOD = 'lost_expedition'

RELICS = ['felt_wraps', 'filed_key', 'forged_signet', 'pearl_charm', 'reed_sandals']
ITEMS = ['torn_page', 'field_journal', 'relic_scrap']

# item, weight, min, max
CAMP_SUPPLIES = [
    ('bread', 10, 2, 4), ('torch', 10, 4, 9), ('iron_nugget', 8, 4, 10), ('string', 8, 2, 4), ('candle', 6, 1, 3), ('leather', 6, 1, 3),
    ('gold_nugget', 6, 3, 8), ('lantern', 5, 1, 1), ('amethyst_shard', 4, 1, 3), ('emerald', 4, 1, 3), ('experience_bottle', 4, 1, 2),
    ('compass', 3, 1, 1), ('ender_pearl', 2, 1, 1), ('spyglass', 2, 1, 1),
]
BARREL_FOOD = [('bread', 8, 1, 4), ('apple', 6, 1, 4), ('carrot', 5, 2, 6), ('dried_kelp', 4, 3, 9), ('cooked_beef', 3, 1, 3)]
BARREL_GEAR = [('coal', 8, 2, 6), ('torch', 8, 3, 8), ('string', 6, 1, 5), ('paper', 6, 1, 6), ('lead', 4, 1, 2), ('iron_ingot', 4, 1, 3),
               ('map', 3, 1, 1), ('leather_boots', 3, 1, 1)]

# Everything that turns up in the game's own brushing sites and isn't worth the brushing.
COMMON_FINDS = ['wheat', 'wheat_seeds', 'beetroot_seeds', 'wooden_hoe', 'stick', 'coal', 'brick', 'clay', 'gunpowder', 'string', 'dead_bush', 'flower_pot',
                'white_dye', 'yellow_dye', 'orange_dye', 'blue_dye', 'light_blue_dye', 'oak_hanging_sign', 'spruce_hanging_sign'] + [
    f'{color}_stained_glass_pane' for color in ('blue', 'light_blue', 'magenta', 'pink', 'purple', 'red', 'yellow')]

# What hides the finds at a camp that doesn't have enough dirt paths, like some of Terralith's.
CAMP_GROUND = ['dirt', 'coarse_dirt', 'rooted_dirt', 'grass_block', 'podzol', 'mycelium', 'moss_block', 'mud', 'gravel', 'sand', 'red_sand']

FOOLED_BY_SIGNET = ['pillager', 'vindicator', 'evoker', 'illusioner', 'ravager', 'witch', 'vex']


class Pack:
    """One resources folder, and the formats of the version it's for."""

    def __init__(self, folder, version):
        self.folder = ROOT / folder
        self.version = version
        self.plural = version < (1, 21)

    def write(self, path, value):
        file = self.folder / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(json.dumps(value, indent=2, ensure_ascii=False) + '\n')

    def data(self, kind, name, value, namespace=MOD):
        """`kind` is the folder's name from 1.21 on. Before that most of them were plural."""
        if self.plural:
            for new, old in (('loot_table', 'loot_tables'), ('recipe', 'recipes'), ('advancement', 'advancements'),
                             ('tags/item', 'tags/items'), ('tags/block', 'tags/blocks'), ('tags/entity_type', 'tags/entity_types')):
                kind = old if kind == new else kind
        self.write(f'data/{namespace}/{kind}/{name}.json', value)

    def tag(self, registry, name, values, namespace=MOD):
        """What another mod adds is optional, as the game refuses a tag with something unknown in it."""
        values = [value if value.lstrip('#').split(':')[0] in ('minecraft', MOD) else {'id': value, 'required': False} for value in values]
        self.data(f'tags/{registry}', name, {'values': values}, namespace)


def assets(pack, items):
    pack.write(f'assets/{MOD}/blockstates/suspicious_dirt.json',
               {'variants': {f'dusted={i}': {'model': f'{MOD}:block/suspicious_dirt_{i}'} for i in range(4)}})
    for i in range(4):
        pack.write(f'assets/{MOD}/models/block/suspicious_dirt_{i}.json',
                   {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/suspicious_dirt_{i}'}})
    for item in items:
        pack.write(f'assets/{MOD}/models/item/{item}.json',
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{item}'}})
    if pack.version >= (1, 21, 4):
        for item in items:
            pack.write(f'assets/{MOD}/items/{item}.json', {'model': {'type': 'minecraft:model', 'model': f'{MOD}:item/{item}'}})
        pack.write(f'assets/{MOD}/items/suspicious_dirt.json', {'model': {'type': 'minecraft:model', 'model': f'{MOD}:block/suspicious_dirt_0'}})
    else:
        pack.write(f'assets/{MOD}/models/item/suspicious_dirt.json', {'parent': f'{MOD}:block/suspicious_dirt_0'})
    textures.write(pack.folder / 'assets' / MOD / 'textures', items)


def common_data(pack, expeditions):
    relics = [stories.EXPEDITIONS[e]['relic'] for e in expeditions]
    for name in expeditions:
        expedition = stories.EXPEDITIONS[name]
        pack.write(f'data/{MOD}/lost_expedition/expedition/{name}.json', {
            'destination': f'{MOD}:destination/{name}',
            'relic': f'{MOD}:{expedition["relic"]}',
            'stories': len(expedition['stories']),
            'weight': 1,
        })
        pack.tag('worldgen/structure', f'destination/{name}', expedition['structures'])
    pack.tag('item', 'common_finds', [f'minecraft:{item}' for item in COMMON_FINDS])
    pack.tag('entity_type', 'fooled_by_signet', [f'minecraft:{mob}' for mob in FOOLED_BY_SIGNET])
    pack.tag('block', 'camp_ground', [f'minecraft:{block}' for block in CAMP_GROUND])
    pack.tag('block', 'mineable/shovel', [f'{MOD}:suspicious_dirt'], namespace='minecraft')
    # Otherwise the netherrack of a ruined portal nearby covers the patches.
    pack.tag('block', 'features_cannot_replace', [f'{MOD}:suspicious_dirt'], namespace='minecraft')

    ingredients = ['minecraft:book', 'minecraft:string']
    if pack.version < (1, 21, 2):
        ingredients = [{'item': item} for item in ingredients]
    pack.data('recipe', 'field_journal', {
        'type': 'minecraft:crafting_shapeless',
        'category': 'misc',
        'ingredients': ingredients,
        'result': {'item' if pack.plural else 'id': f'{MOD}:field_journal'},
    })
    advancements(pack, relics)


def advancements(pack, relics):
    def advancement(name, icon, criteria, parent=None, frame='task', **display):
        value = {}
        if parent:
            value['parent'] = f'{MOD}:{parent}'
        value['display'] = {
            'icon': {'item' if pack.plural else 'id': f'{MOD}:{icon}'},
            'title': {'translate': f'advancements.{MOD}.{name}.title'},
            'description': {'translate': f'advancements.{MOD}.{name}.description'},
            'frame': frame, **display,
        }
        value['criteria'] = criteria
        pack.data('advancement', name, value)

    def has(items):
        return {'has_item': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'{MOD}:{i}' for i in items]}]}}}

    by_code = {'done': {'trigger': 'minecraft:impossible'}}
    background = 'minecraft:block/coarse_dirt' if pack.version >= (1, 21, 5) else 'minecraft:textures/block/coarse_dirt.png'
    advancement('root', 'torn_page', has(['torn_page']), background=background)
    advancement('whole_story', 'field_journal', by_code, parent='root')
    advancement('relic', relics[0], has(relics), parent='root')
    advancement('every_expedition', 'relic_scrap', by_code, parent='whole_story', frame='goal')


def loot(pack):
    def count(low, high):
        number = high if low == high else {'type': 'minecraft:uniform', 'min': low, 'max': high}
        if pack.version >= (26, 3):
            return {'modifier': {'type': 'minecraft:set_count', 'count': number}}
        return {'functions': [{'function': 'minecraft:set_count', 'count': number}]}

    def entry(item, weight, low, high):
        return {'type': 'minecraft:item', 'name': f'minecraft:{item}', 'weight': weight, **(count(low, high) if high > 1 else {})}

    pack.data('loot_table', 'archaeology/camp_supplies', {
        'type': 'minecraft:archaeology',
        'pools': [{'rolls': 1, 'entries': [entry(*item) for item in CAMP_SUPPLIES]}],
    })
    rolls = {'type': 'minecraft:uniform', 'min': 2, 'max': 3}
    pack.data('loot_table', 'chests/camp_barrel', {
        'type': 'minecraft:chest',
        'pools': [
            # The camp is no use without a brush, so every camp has one.
            {'rolls': 1, 'entries': [entry('brush', 1, 1, 1)]},
            {'rolls': rolls, 'entries': [entry(*item) for item in BARREL_FOOD]},
            {'rolls': rolls, 'entries': [entry(*item) for item in BARREL_GEAR]},
        ],
    })


def own_camps(pack, generate=True):
    """The camps made for this mod. Without `generate` there are no new ones, but the game still knows those in older worlds."""
    own = [f'{MOD}:camp_{wood}' for wood in camps.KITS]
    pack.tag('worldgen/structure', 'camps', own if generate else ['#minecraft:abandoned_camp'] + own)
    folder = pack.folder / 'data' / MOD / ('structures' if pack.plural else 'structure') / 'camp'
    pools = {}
    for wood, layout, camp in camps.all_camps():
        (folder / wood).mkdir(parents=True, exist_ok=True)
        nbt.write(folder / wood / f'{layout}.nbt', camp.template())
        pools.setdefault(wood, []).append(f'{MOD}:camp/{wood}/{layout}')
    for wood, kit in camps.KITS.items():
        pack.tag('worldgen/biome', f'has_structure/camp_{wood}', kit['biomes'] + camps.modded_biomes(wood))
        pack.data('worldgen/template_pool', f'camp/{wood}', {
            **({'name': f'{MOD}:camp/{wood}'} if pack.plural else {}),
            'fallback': 'minecraft:empty',
            'elements': [{'weight': 1, 'element': {
                'element_type': 'minecraft:single_pool_element',
                'location': location,
                'processors': 'minecraft:empty',
                'projection': 'rigid',
            }} for location in pools[wood]],
        })
        pack.data('worldgen/structure', f'camp_{wood}', {
            'type': 'minecraft:jigsaw',
            'biomes': f'#{MOD}:has_structure/camp_{wood}',
            'step': 'surface_structures',
            'spawn_overrides': {},
            'terrain_adaptation': 'beard_thin',
            'start_pool': f'{MOD}:camp/{wood}',
            'size': 1,
            'start_height': {'absolute': 0},
            'project_start_to_heightmap': 'WORLD_SURFACE_WG',
            'max_distance_from_center': 80,
            'use_expansion_hack': False,
        })
    if not generate:
        return
    pack.data('worldgen/structure_set', 'camps', {
        'structures': [{'structure': f'{MOD}:camp_{wood}', 'weight': 1} for wood in camps.KITS],
        'placement': {'type': 'minecraft:random_spread', 'salt': 1470258369, 'spacing': 32, 'separation': 10},
    })


def everything(folder, version, expeditions):
    pack = Pack(folder, version)
    shutil.rmtree(pack.folder / 'assets', ignore_errors=True)
    shutil.rmtree(pack.folder / 'data', ignore_errors=True)
    items = ITEMS + [relic for relic in RELICS if relic in [stories.EXPEDITIONS[e]['relic'] for e in expeditions]]
    assets(pack, items)
    pack.write(f'assets/{MOD}/lang/en_us.json', stories.lang(expeditions))
    common_data(pack, expeditions)
    return pack


def main():
    every = list(stories.EXPEDITIONS)
    without_trials = [name for name in every if name != 'locksmiths']  # 1.20.1 has no trial chambers

    for folder, version, expeditions in (('1.20.1', (1, 20, 1), without_trials), ('1.21.1', (1, 21, 1), every)):
        pack = everything(f'{folder}/common/src/main/resources', version, expeditions)
        loot(pack)
        own_camps(pack)

    everything('26.x/common/src/main/resources', (26, 1), every)
    for name, version in (('26.1', (26, 1)), ('26.2', (26, 2)), ('26.3', (26, 3)), ('26.4', (26, 4))):
        pack = Pack(f'26.x/common/versions/{name}/src/main/resources', version)
        shutil.rmtree(pack.folder, ignore_errors=True)
        loot(pack)
        own_camps(pack, generate=version < (26, 3))  # 26.3 has its own

    for folder, structures in (('1.20.1', 'structures'), ('1.21.1', 'structure'), ('26.x', 'structure')):
        tests = ROOT / folder / f'fabric/src/gametest/resources/data/{MOD}_gametest' / structures
        tests.mkdir(parents=True, exist_ok=True)
        nbt.write(tests / 'few_paths.nbt', camps.few_paths().template())


if __name__ == '__main__':
    main()
