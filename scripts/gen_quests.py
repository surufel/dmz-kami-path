"""Generates the bundled Kami Path quest files.

Usage: python gen_quests.py <default_quests dir> [--post-kami]

Output mirrors <world>/dragonminez/: a saga manifest, its numbered quests, and (with --post-kami) the
wish-unlock quests plus the two side quests that raise Shenron to two and then three wishes.
"""
import json, os, shutil, sys

root = sys.argv[1]
POST_KAMI = '--post-kami' in sys.argv
GOOD_MIN = 61
SAGA = "kami_path"
FOLDER = "saga_kami_path"


def boss(level):
    """Stats for a single spar opponent meant for a player of this level (about `level` per attribute)."""
    return {"health": round(60 * level, -3), "meleeDamage": round(0.8 * level, -1), "kiDamage": round(0.7 * level, -1)}


def mob(level):
    """Stats for one enemy of a wave."""
    return {"health": round(15 * level, -2), "meleeDamage": round(0.45 * level, -1), "kiDamage": round(0.4 * level, -1)}


def spar(entity, level):
    out = {"type": "SPAR", "entity": entity, "count": 1, "spawn": "QUEST", "count_mode": "QUEST_SPAWNED_ONLY"}
    out.update(boss(level))
    return out


def waves(entity, n, per, level):
    out = {"type": "SURVIVE_WAVES", "entity": entity, "waves": n, "mobs_per_wave": per}
    out.update(mob(level))
    return out


def talk(npc): return {"type": "TALK_TO", "npcId": npc}
def tps(n): return {"type": "TPS", "amount": n}
def stage(r): return {"type": "KAMI_STAGE", "rank": r}
def unlock(key): return {"type": "KAMI_WISH_UNLOCK", "key": key}


# Each stage is gated by a level, but its fights are tuned for a player of about 60% of that level,
# so the whole path can be fought at level 3000.
def tuned(gate): return int(gate * 0.6)

# (file name, lang name, level gate, giver, turn-in, objectives, rewards)
quests = [
    ("ascent", "kami_pilgrim_ascent", 500, "karin", "karin",
     [{"type": "STRUCTURE", "structure": "dragonminez:kamilookout"}, talk("karin")], [tps(250000)]),
    ("sacred_water", "kami_pilgrim_sacred_water", 500, "karin", "karin",
     [spar("dragonminez:saga_piccolo_daimao_old", tuned(500))],
     [{"type": "ITEM", "item": "kamipath:kami_staff", "count": 1}, stage(1)]),
    ("stillness", "kami_popo_welcome", 1200, "popo", "popo",
     [talk("popo"), {"type": "MEDITATE", "seconds": 300}], [tps(600000)]),
    ("eyes_closed", "kami_popo_blind_ki", 1200, "popo", "popo",
     [{"type": "SENSE_KI", "count": 10}], [tps(600000)]),
    ("popos_lesson", "kami_popo_spar", 1200, "popo", "popo",
     [spar("dragonminez:saga_piccolo", tuned(1200))], [stage(2)]),
    ("dark_half", "kami_disciple_dark_half", 2200, "dende", "dende",
     [talk("dende"), spar("dragonminez:saga_piccolo_daimao_young", tuned(2200))], [tps(1200000)]),
    ("vigil", "kami_disciple_vigil", 2200, "dende", "dende",
     [waves("dragonminez:evil_clone_nappa", 3, 4, tuned(2200))], [stage(3)]),
    ("potential_unleashed", "kami_candidate_ultimate", 3500, "dende", "dende",
     [{"type": "SKILL", "skill": "ultimate", "level": 1}], [tps(2000000)]),
    ("steward_of_the_dragon", "kami_candidate_dragon", 3500, "dende", "dende",
     [{"type": "DRAGON_SUMMON", "dragon": "shenron"}], [tps(2000000)]),
    ("guardian_of_the_lookout", "kami_candidate_guard", 3500, "popo", "popo",
     [waves("dragonminez:evil_clone_vegeta", 5, 5, tuned(3500))], [stage(4)]),
    ("counsel", "kami_ascension_counsel", 5000, "dende", "dende",
     [talk("dende")], [tps(3000000)]),
    ("ascension", "kami_ascension_ceremony", 5000, "popo", "popo",
     [talk("popo"), {"type": "MEDITATE", "seconds": 600}], [stage(5)]),
]
CEREMONY_ID = len(quests)

if POST_KAMI:
    quests += [
        ("wishes_of_life", "kami_wishes_life", 5000, "dende", "dende",
         [talk("dende"), {"type": "MEDITATE", "seconds": 300}], [unlock("life")]),
        ("wishes_of_the_land", "kami_wishes_land", 5000, "popo", "popo",
         [waves("dragonminez:saga_slug_soldier", 4, 5, tuned(5000))], [unlock("land")]),
        ("wishes_of_the_soul", "kami_wishes_soul", 5000, "dende", "dende",
         [spar("dragonminez:saga_garlick_jr_transformed", tuned(5000))], [unlock("soul")]),
        ("wishes_of_fortune", "kami_wishes_fortune", 5000, "popo", "popo",
         [{"type": "DRAGON_SUMMON", "dragon": "shenron"}, talk("popo")], [unlock("fortune")]),
    ]


def conditions(level, extra):
    return {"operator": "AND", "conditions": extra + [
        {"type": "RACE", "race": "namekian"},
        {"type": "ALIGNMENT", "min": GOOD_MIN},
        {"type": "LEVEL", "minLevel": level},
    ]}


def write(relative, data):
    path = os.path.join(root, relative)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    index.append(relative)


if os.path.isdir(root):
    shutil.rmtree(root)
index = []

write("sagas/%s.json" % SAGA, {
    "id": SAGA,
    "name": "kamipath.saga.kami_path",
    "requirements": {"previousSaga": ""},
    "questFolder": FOLDER,
})

for number, (file_name, lang, level, giver, turn_in, objectives, rewards) in enumerate(quests, start=1):
    previous = [] if number == 1 else [{"type": "SAGA_QUEST", "sagaId": SAGA, "questId": number - 1}]
    write("quests/%s/%02d_%s.json" % (FOLDER, number, file_name), {
        "id": number,
        "title": "kamipath.quest.%s.name" % lang,
        "description": "kamipath.quest.%s.desc" % lang,
        "type": "SAGA",
        "category": FOLDER,
        "parallel_objectives": False,
        "party_scaling": False,
        "secret": False,
        "claim_mode": "TREE_OR_NPC",
        "quest_giver": giver,
        "turn_in": turn_in,
        "prerequisites": conditions(level, previous),
        "objectives": objectives,
        "rewards": rewards,
    })

if POST_KAMI:
    # More wishes per summoning, earned in two steps. Each needs the Kami ceremony and the last quest of
    # one of DragonMineZ's own sagas (Frieza: quest 22, Buu: quest 42).
    def wish_count_quest(quest_id, key, saga, last_quest, objectives):
        write("sidequests/kami_saga/%s.json" % quest_id, {
            "id": quest_id,
            "title": "kamipath.quest.%s.name" % quest_id,
            "description": "kamipath.quest.%s.desc" % quest_id,
            "type": "SIDEQUEST",
            "category": "kami_saga",
            "parallel_objectives": False,
            "party_scaling": False,
            "secret": False,
            "claim_mode": "TREE_OR_NPC",
            "quest_giver": "dende",
            "turn_in": "dende",
            "prerequisites": conditions(5000, [
                {"type": "SAGA_QUEST", "sagaId": SAGA, "questId": CEREMONY_ID},
                {"type": "SAGA_QUEST", "sagaId": saga, "questId": last_quest},
            ]),
            "objectives": objectives,
            "rewards": [unlock(key)],
        })

    wish_count_quest("kami_two_wishes", "two_wishes", "frieza_saga", 22,
                     [talk("dende"), {"type": "MEDITATE", "seconds": 300}, {"type": "SENSE_KI", "count": 10}])
    wish_count_quest("kami_three_wishes", "three_wishes", "buu_saga", 42,
                     [{"type": "SENSE_KI", "count": 20}, spar("dragonminez:saga_piccolo_kami", int(tuned(5000) * 1.1))])

with open(os.path.join(root, "index.txt"), "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(index) + "\n")
print(len(index))
