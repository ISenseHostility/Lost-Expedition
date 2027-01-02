"""The expeditions: who they were, where they were headed, and the pages they left behind."""

# The structures include those of mods that replace the game's own, as there would be nowhere to go otherwise.

# Pages have to fit on a book page under a three line heading, so keep them under 175 characters.
EXPEDITIONS = {
    'miners': {
        'name': 'The Miners',
        'place': 'Ancient City',
        'structures': ['minecraft:ancient_city'],
        'relic': 'felt_wraps',
        'stories': [
            ["The shaft broke through into dark stone that drinks the light. Odo dropped a hammer, and something far below us answered.",
             "We wrap our boots in felt now. Walk on it and the dark can't hear you. Half a minute, then it wears through.",
             "There's a whole city under the mountain, and nobody home but the noise. We go down at first light. Quietly."],
            ["Paid for a silver claim. Found no silver. Found candles, still standing in rows, two days' climb below our last torch.",
             "Bram says the black moss on the walls is alive. It clicks when you talk. We talk less now, and we wrap our feet.",
             "The map is done: stairs, a hall, a gate taller than a church. Whoever built it left in a hurry. We pack tonight."],
            ["Lantern oil: low. Bread: plenty. Courage: ask me tomorrow. The old tunnel goes down further than anyone told us.",
             "Lost the mule. It brayed once, near the shrieking thing. Since then we whisper, and cut up the good felt for wraps.",
             "Rosa counted forty chests through the spyglass. Forty! In a city with no doors and no lamps. The bells stay here."],
        ],
    },
    'locksmiths': {
        'name': 'The Locksmiths',
        'place': 'Trial Chambers',
        'structures': ['minecraft:trial_chambers'],
        'relic': 'filed_key',
        'stories': [
            ["The vault takes one key from each of us and then plays dead. Fine work. I'd like to shake the maker's hand, then rob him.",
             "Filed a spare down to almost nothing. Gave it a turn, and the vault forgot my face. It asked me for a key, like a stranger.",
             "Copper halls, lit lamps, and cages that spit out trouble when you come close. We know the way now. Bring every key."],
            ["Guild rule one: a lock is a question. Rule two: never answer with a pickaxe. We tried a pickaxe. Rule two stands.",
             "Each vault remembers who it paid. Ida thinks it keeps a list. So we file and we file, until the list comes up blank.",
             "Whoever built those chambers wanted to see what we're made of. The wind took my hat. We go back for the big vault."],
            ["Eleven locks opened this month. The twelfth is copper. It opened for Tam, and now it won't open again. I haven't slept.",
             "It's not the key that matters, it's who turned one before. My new file takes that away. Good for three vaults, I think.",
             "Tam drew the chambers from memory: a long hall, traps, then the vaults. Two days from here, straight down. Boots on."],
        ],
    },
    'deserters': {
        'name': 'The Deserters',
        'place': 'Woodland Mansion',
        'structures': ['minecraft:mansion'],
        'relic': 'forged_signet',
        'stories': [
            ["Handed in my axe and my banner. The captain will notice by supper. I kept the ring, because nobody counts rings.",
             "Wore the signet past a patrol today. They nodded. NODDED! Raise a hand to one of them, though, and the trick is over.",
             "They all come from the same house, deep in the dark woods. I know which floor the good things are on. One last visit."],
            ["We were eleven. Now we're three, and a ravager that won't stop following Pim. We've named her Biscuit.",
             "The smith made us a copy of the captain's ring. Poor gold, good shape. They look at your hand before your face.",
             "The manor keeps its books upstairs and its prisoners behind bars. We know one of the prisoners. We leave when it rains."],
            ["They told us the villages had it coming. I saw the village. It had a bakery. I walked out that same night.",
             "The ring wears out. A minute or so, then they look twice. Don't fight while you wear it. Don't linger, either.",
             "I owe that house a fire, and it owes me my brother's cloak. Dark oak, three floors, too many windows. Going back."],
        ],
    },
    'divers': {
        'name': 'The Divers',
        'place': 'Ocean Monument',
        'structures': ['minecraft:monument', 'betteroceanmonuments:ocean_monument'],
        'relic': 'pearl_charm',
        'stories': [
            ["Dived again. The moment I saw the green lights, my arms turned to lead. Couldn't chip a single stone loose.",
             "Grandmother's charm worked. The big one stared straight at me, and my arms stayed mine. Five minutes, more or less.",
             "It's a temple, all sea stone, with something golden shut in the middle. Kelp rope, milk, charm. We row at dawn."],
            ["Sponges! Dry the boat with one, wring it out, and dry it again. The reef traders will pay anything for sponges.",
             "The old eye in the deep makes your hands forget their work. Hold a pearl on a string close, and they remember.",
             "Three of those eyes guard the place, and there's a room full of sponges at the top. We need a bigger boat."],
            ["Water got into the flour again. Nils blames the tide. The tide blames Nils. Eleven days until the calm.",
             "Nils dived without his charm and couldn't break a lamp in an hour. Then he went down with it, and brought back six.",
             "Straight down from the cold current there's a hall with pillars, older than the coast. That's where we'll be."],
        ],
    },
    'scholars': {
        'name': 'The Scholars',
        'place': 'Desert Pyramid',
        'structures': ['minecraft:desert_pyramid', 'betterdeserttemples:desert_temple'],
        'relic': 'reed_sandals',
        'stories': [
            ["Professor Hale stepped on a stone plate, and it clicked. We've put his name first on the paper. It seemed only right.",
             "Sandals, plaited from river reed. The plates can't feel you in them. Half a minute, then the reed gives. We timed it from outside.",
             "One pyramid left on the list: two towers, and a pattern in orange on the floor. The real room is under that. We leave after the exams."],
            ["Day nine. Sand in the tea, sand in the ink, sand in the footnotes. The dean wants a receipt for the camel.",
             "Nine barrels of powder below a single floor plate! The architect didn't care for visitors. In reed sandals, he'd never know we came.",
             "Four chests at the bottom of a desert tomb, and one plate between them. I drew the short reed, so I go first. We start when the wind drops."],
            ["We're here to measure it, not to rob it. Wilma brought six empty sacks. She says those are for the measurements.",
             "Wilma tapped a plate with one toe, to see. Her hat came down at supper. Now she plaits us sandals out of reed, and we wear them.",
             "Step lightly, touch nothing, write it all down. The pyramid is out where the maps turn yellow. Wilma has packed the sacks again."],
        ],
    },
}

LANG = {
    'itemGroup.lost_expedition': 'Lost Expedition',
    'block.lost_expedition.suspicious_dirt': 'Suspicious Dirt',
    'item.lost_expedition.torn_page': 'Torn Page',
    'item.lost_expedition.torn_page.page': '%s, page %s of %s',
    'item.lost_expedition.torn_page.hint': 'Use it to add it to your journal',
    'item.lost_expedition.field_journal': 'Field Journal',
    'item.lost_expedition.field_journal.hint': 'Everything you know about the lost expeditions',
    'item.lost_expedition.relic_scrap': 'Relic Scrap',
    'item.lost_expedition.felt_wraps': 'Felt Wraps',
    'item.lost_expedition.felt_wraps.hint': "Sculk can't hear you for 30 seconds",
    'item.lost_expedition.filed_key': 'Filed Key',
    'item.lost_expedition.filed_key.hint': 'Use it on a vault you have opened, to open it again',
    'item.lost_expedition.forged_signet': 'Forged Signet',
    'item.lost_expedition.forged_signet.hint': 'Illagers ignore you for a minute, or until you hurt one',
    'item.lost_expedition.pearl_charm': 'Pearl Charm',
    'item.lost_expedition.pearl_charm.hint': "Mining Fatigue can't touch you for 5 minutes",
    'item.lost_expedition.reed_sandals': 'Reed Sandals',
    'item.lost_expedition.reed_sandals.hint': "Pressure plates and tripwires can't feel you for 30 seconds",
    'item.lost_expedition.relic.charges': 'Charges: %s/%s',
    'item.lost_expedition.relic.recharge': 'Click Relic Scraps onto it to recharge',
    'item.lost_expedition.expedition_map': 'Expedition Map: %s',
    'effect.lost_expedition.muffled': 'Muffled',
    'effect.lost_expedition.disguised': 'Disguised',
    'effect.lost_expedition.clear_headed': 'Clear-Headed',
    'effect.lost_expedition.light_footed': 'Light-Footed',
    'message.lost_expedition.page_read': 'Added to your journal: %s of %s pages found at this camp',
    'message.lost_expedition.page_known': 'You already have this page',
    'message.lost_expedition.headed_for': 'Now you know where they were headed: %s',
    'message.lost_expedition.trail_cold': 'You have the whole story, but the trail has gone cold',
    'message.lost_expedition.spent': 'No charges left. Relic Scraps will recharge it',
    'message.lost_expedition.still_working': 'It is still working',
    'message.lost_expedition.no_vault': 'Use it on a vault you have already opened',
    'message.lost_expedition.vault_untouched': "This vault hasn't paid you yet. Use a Trial Key",
    'message.lost_expedition.vault_reopened': 'The vault has forgotten you',
    'journal.lost_expedition.empty': 'Nothing in here yet.\n\nBrush the suspicious dirt at an abandoned camp, and read the pages you find.',
    'journal.lost_expedition.summary': 'Camps: %s\nWhole stories: %s',
    'journal.lost_expedition.newest_first': 'Newest camp first.',
    'journal.lost_expedition.camp': 'Camp at %s, %s',
    'journal.lost_expedition.missing': 'A page is missing here. It must still be in the ground at their camp.',
    'journal.lost_expedition.heading': 'Where they were going',
    'journal.lost_expedition.destination': '%s\nX: %s\nZ: %s\n\nThey never got there. You could.',
    'journal.lost_expedition.trail_cold': '%s\n\nThere is none within reach of this camp. The trail has gone cold.',
    'advancements.lost_expedition.root.title': 'Lost Expedition',
    'advancements.lost_expedition.root.description': 'Brush a Torn Page out of the dirt at an abandoned camp',
    'advancements.lost_expedition.whole_story.title': 'The Whole Story',
    'advancements.lost_expedition.whole_story.description': 'Find out where an expedition was headed',
    'advancements.lost_expedition.relic.title': 'Hand-Me-Down',
    'advancements.lost_expedition.relic.description': 'Dig up a relic that an expedition left behind',
    'advancements.lost_expedition.every_expedition.title': 'No One Forgotten',
    'advancements.lost_expedition.every_expedition.description': 'Read the whole story of every kind of expedition',
}


def lang(expeditions):
    entries = dict(LANG)
    for name in expeditions:
        expedition = EXPEDITIONS[name]
        key = f'expedition.lost_expedition.{name}'
        entries[key] = expedition['name']
        entries[key + '.destination'] = expedition['place']
        for s, story in enumerate(expedition['stories'], 1):
            for p, page in enumerate(story, 1):
                assert len(page) <= 175, (len(page), page)
                entries[f'{key}.story.{s}.{p}'] = page
    return entries
