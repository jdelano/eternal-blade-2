# A small builder for FTB Quests 26.1 (JSON5, file version 13): chapters, quests, tasks and rewards, with the text
# in lang/en_us so it can be translated. IDs are derived from names, so regenerating keeps them stable.
# Brought over from The Eternal Blade's tools/gen/quests_lib.py.
import hashlib, json, os, re

def code(*parts):
    h = int.from_bytes(hashlib.sha256("/".join(parts).encode()).digest()[:8], "big") & 0x7FFFFFFFFFFFFFFF
    return "%016X" % (h or 1)

def key(k):
    return k if re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*", k) else json.dumps(k)

def j5(obj, indent=0):
    """JSON5 the way FTB Quests writes it: unquoted keys, tabs."""
    pad, pad1 = "\t" * indent, "\t" * (indent + 1)
    if isinstance(obj, dict):
        if not obj: return "{ }"
        return "{\n" + ",\n".join(f"{pad1}{key(k)}: {j5(v, indent + 1)}" for k, v in obj.items()) + "\n" + pad + "}"
    if isinstance(obj, list):
        if not obj: return "[ ]"
        if all(not isinstance(v, (dict, list)) for v in obj):
            return "[" + ", ".join(j5(v) for v in obj) + "]"
        return "[\n" + ",\n".join(pad1 + j5(v, indent + 1) for v in obj) + "\n" + pad + "]"
    return json.dumps(obj, ensure_ascii=False)

def stack(item, count=1, components=None):
    s = {"id": item, "count": count}
    if components: s["components"] = components
    return s

# Tasks: each returns (dict without id, title or None)
def item(i, count=1, consume=False, title=None, components=None, match=None):
    """match="fuzzy" makes the task check the given components (any others the stack has are ignored)."""
    t = {"type": "item", "item": stack(i, 1, components)}
    if count > 1: t["count"] = count
    if match: t["match_components"] = match
    t["consume_items"] = consume  # explicit: the book's default (data.json5) is not to consume
    return (t, title)
def structure(s, title=None): return ({"type": "structure", "structure": s}, title)
def dimension(d, title=None): return ({"type": "dimension", "dimension": d}, title)
def biome(b, title=None): return ({"type": "biome", "biome": b}, title)
def kill(e, n=1, title=None, icon=None):
    t = {"type": "kill", "entity": e, "value": n}
    if icon: t["icon"] = stack(icon)
    return (t, title)
def check(title): return ({"type": "checkmark"}, title)
def advancement(a, title=None, icon=None):
    """Done once the player has the advancement: the mod's hidden story milestones (story/Milestones), which have no
    icon of their own, so give the task one."""
    t = {"type": "advancement", "advancement": a, "criterion": ""}
    if icon: t["icon"] = stack(icon)
    return (t, title)

# Rewards
def give(i, count=1, components=None, title=None):
    r = {"type": "item", "item": stack(i, 1, components)}
    if count > 1: r["count"] = count
    return (r, title)
# A screenshot in a quest's description: mod/src/main/resources/assets/eternalblade2/textures/quests/<name>.png, shipped in
# the companion mod. FTB Quests scales it to the width of the quest panel (fit:true); width and height only give the shape,
# so they're read from the file.
PICTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../mod/src/main/resources/assets/eternalblade2/textures/quests")

def picture(name):
    with open(os.path.join(PICTURES, name + ".png"), "rb") as f:
        head = f.read(24)
    assert head[:8] == b"\x89PNG\r\n\x1a\n", name
    w, h = int.from_bytes(head[16:20], "big"), int.from_bytes(head[20:24], "big")
    return f"{{image:eternalblade2:textures/quests/{name}.png width:200 height:{round(200 * h / w)} align:center fit:true}}"

def levels(n): return ({"type": "xp_levels", "xp_levels": n}, None)
def random_from(table_key, title=None):
    """One reward picked at random from a reward table (see Table)."""
    return ({"type": "random", "table_id": int(code("table", table_key), 16)}, title)

class Table:
    """A reward table: weighted rewards, of which a "random" reward gives one. Its contents show in the tooltip."""
    def __init__(self, key, title, entries):
        self.key, self.title = key, title
        self.entries = entries  # [(give(...), weight)]


class Chapter:
    def __init__(self, key, filename, title, subtitle, icon, order):
        self.key, self.filename, self.title, self.subtitle, self.icon, self.order = key, filename, title, subtitle, icon, order
        self.id = code("chapter", key)
        self.quests = []
        self.lang = {}
        self.hidden = False

    def q(self, key, x, y, title, desc, tasks, deps=(), rewards=(), subtitle=None, shape=None, size=None,
          optional=False, hide=False, icon=None, any_dep=False, repeat=False):
        self.quests.append(dict(key=key, x=x, y=y, title=title, desc=desc, tasks=tasks, deps=list(deps), rewards=list(rewards),
                                subtitle=subtitle, shape=shape, size=size, optional=optional, hide=hide, icon=icon, any_dep=any_dep,
                                repeat=repeat))
        return key

def qid(chapter_key, key):
    if "/" in key: chapter_key, key = key.split("/", 1)
    return code("quest", chapter_key, key)

def build(chapters, out, tables=()):
    qdir = os.path.join(out, "config/ftbquests/quests")
    os.makedirs(os.path.join(qdir, "chapters"), exist_ok=True)
    os.makedirs(os.path.join(qdir, "lang/en_us/chapters"), exist_ok=True)
    chapter_lang = {}
    reward_lang = {}
    for ch in chapters:
        # The book reads left to right: a dependency line never runs right to left inside a chapter.
        where = {q["key"]: q for q in ch.quests}
        for q in ch.quests:
            for d in q["deps"]:
                if d in where:
                    assert where[d]["x"] <= q["x"], f'{ch.key}: "{q["key"]}" is left of "{d}", which it depends on'
        quests, qlang = [], {}
        for q in ch.quests:
            q_id = qid(ch.key, q["key"])
            jq = {"id": q_id, "x": q["x"], "y": q["y"]}
            if q["shape"]: jq["shape"] = q["shape"]
            if q["size"]: jq["size"] = q["size"]
            if q["deps"]: jq["dependencies"] = [qid(ch.key, d) for d in q["deps"]]
            if q["any_dep"]: jq["dependency_requirement"] = "one_completed"
            if q["optional"]: jq["optional"] = True
            if q["repeat"]: jq["can_repeat"] = True
            if q["hide"]: jq["hide_until_deps_complete"] = True
            if q["icon"]: jq["icon"] = stack(q["icon"])
            tasks = []
            for n, (t, title) in enumerate(q["tasks"]):
                t_id = code("task", ch.key, q["key"], str(n))
                tasks.append({"id": t_id, **t})
                if title: qlang[f"task.{t_id}.title"] = title
            jq["tasks"] = tasks
            rewards = []
            for n, (r, title) in enumerate(q["rewards"]):
                # A reward is known by its place in the list, or by its own "_key": a new reward with its own key can be
                # claimed in worlds that already claimed the quest's other rewards.
                r_id = code("reward", ch.key, q["key"], r.get("_key", str(n)))
                rewards.append({"id": r_id, **{k: v for k, v in r.items() if k != "_key"}})
                if title: reward_lang[f"reward.{r_id}.title"] = title
            if rewards: jq["rewards"] = rewards
            quests.append(jq)
            qlang[f"quest.{q_id}.title"] = q["title"]
            if q["subtitle"]: qlang[f"quest.{q_id}.quest_subtitle"] = q["subtitle"]
            if q["desc"]: qlang[f"quest.{q_id}.quest_desc"] = q["desc"]
        jc = {"id": ch.id, "group": "", "order_index": ch.order, "filename": ch.filename, "icon": stack(ch.icon),
              "default_quest_shape": "", "default_hide_dependency_lines": False}
        if ch.hidden: jc["hide_quest_until_deps_visible"] = True
        jc.update({"quests": quests, "quest_links": [], "images": []})
        with open(os.path.join(qdir, "chapters", ch.filename + ".json5"), "w", encoding="utf-8") as f:
            f.write(j5(jc) + "\n")
        with open(os.path.join(qdir, "lang/en_us/chapters", ch.filename + ".json5"), "w", encoding="utf-8") as f:
            f.write(j5(dict(sorted(qlang.items()))) + "\n")
        chapter_lang[f"chapter.{ch.id}.title"] = ch.title
        if ch.subtitle: chapter_lang[f"chapter.{ch.id}.chapter_subtitle"] = [ch.subtitle]
    table_lang = {}
    if tables: os.makedirs(os.path.join(qdir, "reward_tables"), exist_ok=True)
    for n, t in enumerate(tables):
        t_id = code("table", t.key)
        rewards = []
        for m, ((r, title), weight) in enumerate(t.entries):
            r_id = code("table_reward", t.key, str(m))
            rewards.append({"id": r_id, **{k: v for k, v in r.items() if k != "type"}, "weight": weight})
            if title: reward_lang[f"reward.{r_id}.title"] = title
        with open(os.path.join(qdir, "reward_tables", t.key + ".json5"), "w", encoding="utf-8") as f:
            f.write(j5({"id": t_id, "order_index": n, "loot_size": 1, "hide_tooltip": False, "use_title": True, "rewards": rewards}) + "\n")
        table_lang[f"reward_table.{t_id}.title"] = t.title
    for name, table in (("chapter", chapter_lang), ("reward", reward_lang), ("reward_table", table_lang)):
        with open(os.path.join(qdir, "lang/en_us", name + ".json5"), "w", encoding="utf-8") as f:
            f.write(j5(dict(sorted(table.items()))) + "\n")
