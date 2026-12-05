"""Checks that gen_setdata.validate agrees with RemoteData.validate (the Java side).
Run: python scripts/test_gen_setdata.py"""
import copy, json, sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gen_setdata as g

base = json.loads((Path(__file__).resolve().parent.parent / "data/setdata.json").read_text())
assert g.validate(base) == [], g.validate(base)

def bad(mut, why):
    d = copy.deepcopy(base); mut(d)
    assert g.validate(d), "should reject: " + why

def good(mut, why):
    d = copy.deepcopy(base); mut(d)
    assert g.validate(d) == [], "should accept: %s -> %s" % (why, g.validate(d))

# the app accepts 6-8 tier rows when size has the same length
good(lambda d: (d["champs"].append(["X"]), d["size"].append(5)), "7 rows with matching size")
bad(lambda d: d["champs"].append(["X"]), "7 rows but size stays 6 long")
bad(lambda d: d["size"].__setitem__(3, 0), "zero pool size")
bad(lambda d: d["size"].__setitem__(3, True), "bool is not a size")
bad(lambda d: d["champs"].__setitem__(2, []), "empty tier")
bad(lambda d: d.pop("size"), "no size")
ev = {"name": "E", "champs": [[], ["A"], ["B"], ["C"], ["D"], ["E"]]}
good(lambda d: d.__setitem__("event", ev), "valid event without its own size")
bad(lambda d: d.__setitem__("event", dict(ev, champs=[[], [], ["B"], ["C"], ["D"], ["E"]])), "event with empty tier")
bad(lambda d: d.__setitem__("event", dict(ev, size=[0, 30, 25, 18, 0, 9])), "event size has a zero")
bad(lambda d: d.__setitem__("event", dict(ev, champs=ev["champs"] + [["F"]], size=[0, 30, 25, 18, 10, 9])), "event size shorter than tiers")
print("gen_setdata validator OK")
