# Changelog

Every version comes out for all LTS versions of Minecraft: 1.20.1, 1.21.1 and 26.x (26.1 to 26.4.1).

## [1.1.0]

A new expedition. Update the server and the players together: there's a new item, so the old and the new version can't play with each other.

- **The Scholars** were headed for a Desert Pyramid, to measure it and not to rob it. They left three new stories, which makes 15 (12 on 1.20.1).
- **Reed Sandals** are their relic: pressure plates and tripwires can't feel you for 30 seconds. Long enough to empty the chests around the TNT, if you're off the plate before the reed gives.
- **Worlds you already play in** have Scholars as well: a camp where nobody has brushed anything yet can turn out to be theirs. Camps you have started on stay as they are.
- **No One Forgotten** now asks for the Scholars' story too. If you already have the advancement, you keep it.
- **Fixed:** a creeper that blew up a patch of suspicious dirt could take the relic of the camp with it. The pages and the relic now move to the patches that are left, like they do when you break one yourself.
- **Fixed:** the same when a village was built right through a camp. That can cover some of its patches, and then the last page and the relic were missing. This also works for camps that are already in your world.

## [1.0.1]

Fixes for worlds that move to a newer version of Minecraft. A world that has already moved gets its old journals back as well. Nothing changes for worlds that stay on the same version.

- **Journals are no longer empty on 26.x** (26.1 to 26.4.1). Your old journal comes back in a world from 1.20.1 or 1.21.1, together with everything you've read since.
- **Stories that came together** from pages before and after the move are finished when you open your journal: you get the map to where they were headed, if there is such a place nearby.
- **Camps remember what you dug up** before moving to 26.x, so a half-finished camp still has only its other finds.
- **Torn Pages from 1.20.1 can be read again** on 1.21.1 and 26.x. They were blank.
- **Relics from 1.20.1 keep their charges** on 1.21.1 and 26.x. They were full again.
- **26.3 and newer still know the mod's own camps** in worlds from an older version, so the log no longer has an error for each of them ("Unknown structure start"). New camps there are still Minecraft's own.

## [1.0.0]

The first release.

- **Suspicious dirt** at abandoned camps: six patches with three torn pages, two lots of supplies and a relic.
- **Field Journal** with 12 stories (9 on 1.20.1). The third page of a camp gives you a map to where its owners were headed.
- **Relics** for the places they never reached:
  - Felt Wraps: sculk can't hear you for 30 seconds (Ancient City)
  - Filed Key: reopens a vault you have already opened (Trial Chambers, not on 1.20.1)
  - Forged Signet: illagers ignore you for a minute (Woodland Mansion)
  - Pearl Charm: no Mining Fatigue for 5 minutes (Ocean Monument)
- **Relic Scraps** to recharge them, also found at vanilla's brushing sites.
- **Camps** made for this mod on Minecraft 1.20.1 to 26.2. From 26.3 on, it uses Minecraft's own abandoned camps.
- **Data packs** can add expeditions.
