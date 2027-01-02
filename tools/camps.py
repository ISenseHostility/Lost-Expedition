"""The camps for Minecraft versions that don't have any of their own (before 26.3)."""
import random

DATA_VERSION = 3465  # 1.20.1. Newer versions update the templates when they load them.
SIZE = 13

# What the camps are made of, and the biomes they show up in.
KITS = {
    'oak': dict(wool=('red', 'white'), biomes=[
        'minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:forest', 'minecraft:flower_forest', 'minecraft:birch_forest',
        'minecraft:old_growth_birch_forest', 'minecraft:meadow', 'minecraft:cherry_grove', 'minecraft:swamp']),
    'spruce': dict(wool=('green', 'light_gray'), biomes=[
        'minecraft:taiga', 'minecraft:snowy_taiga', 'minecraft:old_growth_pine_taiga', 'minecraft:old_growth_spruce_taiga',
        'minecraft:windswept_forest', 'minecraft:grove']),
    'acacia': dict(wool=('orange', 'yellow'), biomes=[
        'minecraft:savanna', 'minecraft:savanna_plateau', 'minecraft:wooded_badlands']),
    'jungle': dict(wool=('cyan', 'white'), biomes=[
        'minecraft:jungle', 'minecraft:sparse_jungle', 'minecraft:bamboo_jungle']),
}

# The same for the biomes of other mods: those with room for a camp, and without too many cliffs.
MODDED_BIOMES = {
    'terralith': {
        'oak': 'birch_taiga blooming_plateau blooming_valley brushland cloud_forest lavender_forest lavender_valley moonlight_grove '
               'moonlight_valley sakura_grove sakura_valley steppe temperate_highlands valley_clearing',
        'spruce': 'alpine_grove alpine_highlands cold_shrubland forested_highlands highlands lush_valley rocky_shrubland shield shield_clearing '
                  'siberian_grove siberian_taiga snowy_maple_forest snowy_shield wintry_forest wintry_lowlands yosemite_lowlands',
        'acacia': 'arid_highlands hot_shrubland savanna_badlands savanna_slopes shrubland',
        'jungle': 'amethyst_rainforest rocky_jungle tropical_jungle',
    },
    'biomesoplenty': {
        'oak': 'aspen_glade grassland jacaranda_glade lavender_field mediterranean_forest mystic_grove old_growth_woodland orchard origin_valley '
               'overgrown_greens pasture prairie pumpkin_patch rocky_shrubland shrubland subtropics woodland',
        'spruce': 'coniferous_forest field fir_clearing forested_field maple_woods redwood_forest seasonal_forest snowy_coniferous_forest '
                  'snowy_fir_clearing snowy_maple_woods tundra',
        'acacia': 'lush_savanna scrubland',
        'jungle': 'fungal_jungle rainforest rocky_rainforest',
    },
    'regions_unexplored': {
        'oak': 'autumnal_maple_forest bamboo_forest barley_fields clover_plains deciduous_forest flower_fields grassland highland_fields '
               'magnolia_woodland maple_forest mauve_hills old_growth_forest orchard poppy_fields prairie pumpkin_fields rocky_meadow '
               'silver_birch_forest temperate_grove willow_forest windswept_maple_forest wisteria_grove',
        'spruce': 'blackwood_taiga boreal_taiga cold_boreal_taiga cold_deciduous_forest frozen_pine_taiga golden_boreal_taiga '
                  'old_growth_boreal_taiga old_growth_golden_boreal_taiga pine_taiga redwoods shrubland sparse_redwoods tundra',
        'acacia': 'baobab_savanna dry_bushland outback steppe',
        'jungle': 'eucalyptus_forest rainforest sparse_rainforest',
    },
    'biomeswevegone': {
        'oak': 'allium_shrubland amaranth_grassland asphodel_meadow coconino_meadow forgotten_forest orchard overgrowth_woodlands prairie '
               'pumpkin_valley rose_fields sakura_grove temperate_grove tuscany_plains zelkova_forest',
        'spruce': 'aspen_boreal black_forest canadian_shield cika_woods coniferous_forest frosted_coniferous_forest frosted_taiga maple_taiga '
                  'redwood_thicket',
        'acacia': 'araucaria_savanna baobab_savanna firecracker_chaparral ironwood_gour',
        'jungle': 'fragment_jungle jacaranda_jungle tropical_rainforest',
    },
}


def modded_biomes(wood):
    return [f'{mod}:{biome}' for mod, kits in MODDED_BIOMES.items() for biome in kits[wood].split()]


class Camp:
    def __init__(self, wood, layout):
        self.wood = wood
        self.wool = KITS[wood]['wool']
        self.random = random.Random(f'{wood}/{layout}')
        self.blocks = {}

    def set(self, x, y, z, name, nbt=None, **properties):
        self.blocks[x, y, z] = (f'minecraft:{name}', {k: str(v).lower() for k, v in properties.items()}, nbt)
        # Dirt paths turn into dirt below a solid block.
        if y == 1 and name not in ('air', 'campfire') and not name.endswith('carpet'):
            self.blocks[x, 0, z] = ('minecraft:coarse_dirt', {}, None)

    def cloth(self, x, y, z, stripe):
        self.set(x, y, z, f'{self.wool[stripe % 2]}_wool')

    def path(self, cx, cz, radius):
        for x in range(SIZE):
            for z in range(SIZE):
                distance = ((x - cx) ** 2 + (z - cz) ** 2) ** 0.5
                if distance <= radius - self.random.random() * 0.9 and (x, 0, z) not in self.blocks:
                    self.blocks[x, 0, z] = ('minecraft:dirt_path', {}, None)

    def fire(self, x, z, lit=False):
        self.set(x, 1, z, 'campfire', lit=lit, facing='north', signal_fire=False, waterlogged=False)
        self.blocks[x, 0, z] = ('minecraft:coarse_dirt', {}, None)

    def seat(self, x, z, axis):
        self.set(x, 1, z, f'{self.wood}_log', axis=axis)

    def barrel(self, x, z, facing='up'):
        self.set(x, 1, z, 'barrel', facing=facing, open=False,
                 nbt={'id': 'minecraft:barrel', 'LootTable': 'lost_expedition:chests/camp_barrel'})

    def bed(self, x, z, dx, dz, color):
        facing = {(0, 1): 'south', (0, -1): 'north', (1, 0): 'east', (-1, 0): 'west'}[dx, dz]
        self.set(x, 1, z, f'{color}_bed', part='foot', facing=facing, occupied=False, nbt={'id': 'minecraft:bed'})
        self.set(x + dx, 1, z + dz, f'{color}_bed', part='head', facing=facing, occupied=False, nbt={'id': 'minecraft:bed'})

    def post(self, x, z, height, lantern=False, arm=None):
        for y in range(1, height + 1):
            self.fence(x, y, z)
        if lantern:
            self.set(x, height + 1, z, 'lantern', hanging=False, waterlogged=False)

    def fence(self, x, y, z):
        self.set(x, y, z, f'{self.wood}_fence', north=False, south=False, east=False, west=False, waterlogged=False)

    def tent(self, x, z0, z1, back, gaps=()):
        """An A-frame five blocks wide, with its ridge along z. `back` is the closed end."""
        for z in range(z0, z1 + 1):
            for dx, y in ((0, 1), (4, 1), (1, 2), (3, 2), (2, 3)):
                if (dx, z) not in gaps:
                    self.cloth(x + dx, y, z, z)
            for dx in (1, 2, 3):
                if z != back:
                    self.blocks.setdefault((x + dx, 0, z), ('minecraft:coarse_dirt', {}, None))
        for dx, y in ((1, 1), (2, 1), (3, 1), (2, 2)):
            self.cloth(x + dx, y, back, back)

    def clear(self):
        """Air above the camp, so no hillside runs through it."""
        for x in range(SIZE):
            for z in range(SIZE):
                if any((x, y, z) in self.blocks for y in range(6)):
                    for y in range(1, 6):
                        self.blocks.setdefault((x, y, z), ('minecraft:air', {}, None))

    def template(self):
        self.clear()
        palette, blocks = [], []
        for pos, (name, properties, nbt) in sorted(self.blocks.items(), key=lambda b: (b[0][1], b[0][2], b[0][0])):
            state = {'Name': name}
            if properties:
                state['Properties'] = properties
            if state not in palette:
                palette.append(state)
            block = {'pos': list(pos), 'state': palette.index(state)}
            if nbt:
                block['nbt'] = nbt
            blocks.append(block)
        return {'DataVersion': DATA_VERSION, 'size': [SIZE, 6, SIZE], 'palette': palette, 'blocks': blocks, 'entities': []}

    def open_paths(self):
        return [p for p, b in self.blocks.items() if b[0] == 'minecraft:dirt_path'
                and self.blocks.get((p[0], 1, p[2]), ('minecraft:air',))[0] in ('minecraft:air',)]


def scout(camp):
    """One tent, one fire."""
    camp.tent(4, 7, 11, back=11)
    camp.bed(5, 9, 0, 1, camp.wool[0])
    camp.barrel(7, 10)
    camp.fire(6, 3)
    camp.seat(4, 3, 'z')
    camp.seat(4, 2, 'z')
    camp.seat(8, 3, 'z')
    camp.post(3, 7, 1, lantern=True)
    camp.set(9, 1, 6, 'crafting_table')
    camp.path(6, 3.5, 4.2)


def pair(camp):
    """Two tents, both facing the fire."""
    camp.tent(0, 7, 11, back=11)
    camp.tent(8, 7, 11, back=11)
    camp.bed(1, 9, 0, 1, camp.wool[0])
    camp.bed(11, 9, 0, 1, camp.wool[1])
    camp.barrel(3, 10)
    camp.fire(6, 4)
    camp.seat(6, 2, 'x')
    camp.seat(7, 2, 'x')
    camp.seat(3, 4, 'z')
    camp.post(6, 9, 2, lantern=True)
    camp.set(9, 1, 3, 'hay_block', axis='x')
    camp.set(9, 1, 2, 'hay_block', axis='z')
    camp.set(9, 2, 2, 'hay_block', axis='y')
    camp.path(6, 5, 4.8)


def lean_to(camp):
    """A sloping roof on posts, for travellers in a hurry."""
    for x in range(3, 10):
        camp.cloth(x, 1, 11, x)
        camp.cloth(x, 2, 10, x)
        camp.cloth(x, 3, 9, x)
        camp.cloth(x, 3, 8, x)
    for x in (3, 9):
        camp.fence(x, 1, 8)
        camp.fence(x, 2, 8)
    camp.bed(5, 10, 1, 0, camp.wool[1])
    camp.barrel(8, 10, facing='north')
    camp.fire(6, 4)
    camp.seat(3, 4, 'z')
    camp.seat(3, 5, 'z')
    camp.seat(9, 4, 'z')
    camp.set(4, 1, 9, f'{camp.wool[0]}_carpet')
    camp.post(10, 6, 2, lantern=True)
    camp.set(2, 1, 7, 'hay_block', axis='x')
    camp.path(6, 5, 4.6)


def canopy(camp):
    """A high canopy with a table below it, for travellers with plans."""
    for x in (3, 9):
        for z in (6, 11):
            for y in (1, 2, 3):
                camp.fence(x, y, z)
    for x in range(3, 10):
        for z in range(6, 12):
            edge = x in (3, 9) or z in (6, 11)
            if edge or (4 <= x <= 8 and 7 <= z <= 10):
                camp.cloth(x, 4, z, x)
    for x in range(5, 8):
        for z in (8, 9):
            camp.cloth(x, 5, z, x)
            del camp.blocks[x, 4, z]
    camp.set(6, 1, 10, 'cartography_table')
    camp.set(5, 1, 10, 'crafting_table')
    camp.barrel(8, 10)
    camp.bed(4, 8, 0, 1, camp.wool[0])
    camp.set(8, 1, 8, f'{camp.wood}_stairs', facing='east', half='bottom', shape='straight', waterlogged=False)
    camp.fire(6, 3)
    camp.seat(4, 2, 'z')
    camp.seat(8, 3, 'z')
    camp.set(6, 1, 1, f'{camp.wood}_stairs', facing='north', half='bottom', shape='straight', waterlogged=False)
    camp.set(6, 4, 8, 'lantern', hanging=True, waterlogged=False)
    camp.path(6, 5, 4.6)


def ruin(camp):
    """A tent that a storm got to first."""
    camp.tent(3, 6, 11, back=11, gaps={(4, 6), (3, 6), (4, 7), (3, 7), (2, 6), (4, 8), (3, 9)})
    camp.set(9, 1, 7, f'{camp.wool[0]}_wool')
    camp.set(8, 1, 5, f'{camp.wool[1]}_carpet')
    camp.set(9, 1, 5, f'{camp.wool[0]}_carpet')
    camp.set(4, 2, 10, 'cobweb') if (4, 2, 10) not in camp.blocks else None
    camp.set(6, 1, 10, 'cobweb')
    camp.barrel(4, 10, facing='south')
    camp.fire(5, 3)
    camp.seat(3, 3, 'z')
    camp.seat(7, 2, 'x')
    camp.fence(2, 1, 6)
    camp.set(2, 1, 5, f'{camp.wood}_trapdoor', facing='north', half='bottom', open=False, powered=False, waterlogged=False)
    camp.path(5.5, 4, 4.4)


LAYOUTS = {'scout': scout, 'pair': pair, 'lean_to': lean_to, 'canopy': canopy, 'ruin': ruin}


def all_camps():
    for wood in KITS:
        for name, build in LAYOUTS.items():
            camp = Camp(wood, name)
            build(camp)
            assert len(camp.open_paths()) >= 14, (wood, name, len(camp.open_paths()))
            yield wood, name, camp


def few_paths():
    """For the game tests: a camp like those of other mods, on sand with three dirt paths. Half of it is below a log."""
    camp = Camp('oak', 'few_paths')
    for x in range(7):
        for z in range(7):
            camp.blocks[x, 0, z] = ('minecraft:dirt_path' if z == 1 and x in (1, 3, 5) else 'minecraft:sand', {}, None)
            camp.blocks[x, 1, z] = ('minecraft:oak_log', {'axis': 'y'}, None) if z > 3 else ('minecraft:air', {}, None)
    return camp
