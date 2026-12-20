import nbtlib, os
from nbtlib import Compound, List, Int, Double, String, Byte

# 3 этажа: подвал (y1-4), холл (y6-9, уровень земли = y5), игровая (y11-14). Переулок с мутным типом за зданием (z27-30).
SX, SY, SZ = 23, 17, 31
palette, pal_idx, blocks, ents = [], {}, {}, []

def state(name, props=None):
    key = (name, tuple(sorted((props or {}).items())))
    if key not in pal_idx:
        pal_idx[key] = len(palette)
        c = Compound({"Name": String(name)})
        if props: c["Properties"] = Compound({k: String(v) for k, v in props.items()})
        palette.append(c)
    return pal_idx[key]
def put(x, y, z, name, props=None, nbt=None): blocks[(x, y, z)] = (state(name, props), nbt)
def fill(x1, y1, z1, x2, y2, z2, name, props=None):
    for x in range(min(x1,x2), max(x1,x2)+1):
        for y in range(min(y1,y2), max(y1,y2)+1):
            for z in range(min(z1,z2), max(z1,z2)+1): put(x, y, z, name, props)
def entity(eid, x, y, z, extra=None):
    nbt = Compound({"id": String(eid), "Pos": List[Double]([Double(x), Double(y), Double(z)]), "PersistenceRequired": Byte(1)})
    if extra: nbt.update(extra)
    ents.append(Compound({"pos": List[Double]([Double(x), Double(y), Double(z)]),
        "blockPos": List[Int]([Int(int(x)), Int(int(y)), Int(int(z))]), "nbt": nbt}))

AIR, SB, PB, RT, BS = "minecraft:air", "minecraft:stone_bricks", "minecraft:polished_blackstone_bricks", "minecraft:red_terracotta", "minecraft:blackstone"
NEON = "lastdiamond:neon_sign"
def checker(y, a, b):
    for x in range(SX):
        for z in range(6, 27): put(x, y, z, a if (x+z) % 2 else b)

# ---- 0. очистка объёма
fill(0, 1, 6, 22, 14, 26, AIR)
fill(0, 6, 0, 22, 12, 5, AIR)          # парковка над землёй
fill(2, 6, 27, 10, 9, 30, AIR)         # переулок
# ---- 1. полы / перекрытия / крыша
fill(0, 0, 6, 22, 0, 26, SB)
checker(5, "minecraft:polished_blackstone", "minecraft:red_concrete")
checker(10, "minecraft:polished_blackstone", "minecraft:purple_concrete")
fill(0, 15, 6, 22, 15, 26, BS)
fill(0, 5, 0, 22, 5, 5, "minecraft:gravel")                 # парковка
# ---- 2. наружные стены
for y in range(1, 15):
    if y in (5, 10): continue
    mat = SB if y <= 4 else (RT if y in (8, 13) else PB)
    for x in range(SX):
        put(x, y, 6, mat); put(x, y, 26, mat)
    for z in range(6, 27):
        put(0, y, z, mat); put(22, y, z, mat)
# ---- 3. вход, охрана, вывеска
fill(10, 6, 6, 12, 8, 6, AIR)
for y in (6, 7, 8):
    put(9, y, 6, "minecraft:gold_block"); put(13, y, 6, "minecraft:gold_block")
for x in range(8, 15):
    put(x, 9, 6, NEON); put(x, 11, 6, NEON); put(x, 12, 6, NEON); put(x, 16, 6, NEON)
put(11, 11, 6, "minecraft:diamond_block"); put(11, 12, 6, "minecraft:diamond_block")
# ---- 4. лестницы (подъём в сторону +z; «дыры» в перекрытии над ступенями 2 и 3)
def stairs(ybase, zstart):
    floor = ybase + 4
    for x in (19, 20):
        for i in (2, 3): put(x, floor, zstart + i, AIR)
        for i in range(5):
            put(x, ybase + i, zstart + i, "minecraft:stone_brick_stairs",
                {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
stairs(1, 8)    # подвал → холл
stairs(6, 15)   # холл → игровая
# ---- 5. ПОДВАЛ: камеры, долговые книги, ключи
for x in range(1, 22):
    for y in range(1, 5): put(x, y, 21, "minecraft:iron_bars")
for x in (2, 6, 10, 14, 19): fill(x, 1, 21, x, 2, 21, AIR)
for x in (4, 8, 12, 16):
    for z in range(22, 26):
        for y in range(1, 5): put(x, y, z, "minecraft:iron_bars")
for x in (2, 6, 10, 14): entity("lastdiamond:prisoner", x + 0.5, 1, 23.5, {"NoAI": Byte(1)})
for p in [(18, 1, 23), (20, 1, 23), (19, 1, 25)]: put(*p, "lastdiamond:debt_book")
keys = Compound({"id": String("minecraft:chest"), "Items": List[Compound]([Compound({"Slot": Byte(0), "id": String("lastdiamond:cell_key"), "count": Int(4)})])})
put(21, 1, 22, "minecraft:chest", {"facing": "west"}, keys)
for p in [(3,9),(9,9),(15,9),(3,16),(9,16),(15,16)]: put(p[0], 4, p[1], "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
for x in (2, 6, 10, 14): put(x, 4, 23, "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
# ---- 6. ХОЛЛ: кассы, покер с дилером, лавка
for z in (8, 10, 12): put(1, 6, z, "lastdiamond:cashier_desk", {"facing": "east"})
for x in (9, 10, 11): put(x, 6, 14, "lastdiamond:poker_table", {"facing": "south"})
entity("lastdiamond:croupier", 10.5, 6, 12.5)
loot = lambda: Compound({"id": String("minecraft:chest"), "LootTable": String("lastdiamond:chests/casino")})
put(16, 6, 8, "minecraft:chest", {"facing": "south"}, loot()); put(17, 6, 8, "minecraft:chest", {"facing": "south"}, loot())
put(15, 6, 8, "minecraft:gold_block"); put(18, 6, 8, "minecraft:gold_block")
for p in [(5,10),(15,10),(5,18),(15,18),(10,20),(10,10)]: put(p[0], 9, p[1], NEON)
entity("lastdiamond:guard", 9.5, 6, 7.5); entity("lastdiamond:guard", 13.5, 6, 7.5)
# ---- 7. ИГРОВАЯ: 9 секций 5×5, в каждой свой автомат
for x in (6, 12, 18):
    for z in range(7, 26):
        for y in range(11, 15): put(x, y, z, PB)
    for z in (10, 16, 22): fill(x, 11, z, x, 12, z, AIR)
for z in (13, 19):
    for x in range(1, 18):
        for y in range(11, 15): put(x, y, z, PB)
    for x in (3, 9, 15): fill(x, 11, z, x, 12, z, AIR)
cells = {(3,7):"lastdiamond:slot_machine",(9,7):"lastdiamond:slot_machine",(15,7):"lastdiamond:slot_machine",
         (3,14):"lastdiamond:plinko_machine",(9,14):"lastdiamond:blackjack_table",(15,14):"lastdiamond:roulette_table",
         (3,20):"lastdiamond:upgrader",(9,20):"lastdiamond:slot_machine"}
for (cx, bz), name in cells.items():
    put(cx, 11, bz, name, {"facing": "south"})
    put(cx, 13, bz - 1, NEON)
    put(cx, 14, bz + 3, NEON)
fill(14, 11, 21, 16, 11, 21, "minecraft:dark_oak_planks")        # кабинет Хозяина
put(15, 13, 19, NEON); put(15, 14, 23, NEON)
entity("lastdiamond:casino_owner", 15.5, 11, 23.5)
entity("lastdiamond:guard", 20.5, 11, 22.5)
# ---- 8. СТОЯНКА для повозок
for cx in (3, 16):
    for x in (cx, cx+3):
        for z in (2, 3): put(x, 6, z, "minecraft:oak_fence")
    fill(cx+1, 6, 2, cx+2, 6, 3, "minecraft:oak_planks")
    fill(cx+1, 7, 2, cx+2, 7, 3, "minecraft:hay_block", {"axis": "x"})
for x in (1, 21):
    put(x, 6, 5, "minecraft:oak_fence"); put(x, 7, 5, "minecraft:oak_fence"); put(x, 8, 5, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})
# ---- 9. ТЁМНЫЙ ПЕРЕУЛОК за зданием: мусорки и мутный тип (света нет)
fill(2, 5, 27, 10, 5, 30, "minecraft:black_concrete")
for z in range(27, 31):
    for y in (6, 7, 8): put(2, y, z, BS); put(10, y, z, BS)
for x in range(2, 11):
    for y in (6, 7, 8): put(x, y, 30, BS)
fill(10, 6, 28, 10, 7, 29, AIR)                                   # проход в переулок
for p in [(3,29),(8,29),(9,27),(3,27)]: put(p[0], 6, p[1], "minecraft:cauldron")
put(4, 6, 29, "minecraft:barrel", {"facing": "up"}); put(7, 6, 29, "minecraft:barrel", {"facing": "up"})
entity("lastdiamond:shady_dealer", 5.5, 6, 28.5)

root = Compound({"DataVersion": Int(3955),
    "size": List[Int]([Int(SX), Int(SY), Int(SZ)]),
    "palette": List[Compound](palette),
    "blocks": List[Compound]([
        Compound({"pos": List[Int]([Int(x), Int(y), Int(z)]), "state": Int(s), **({"nbt": n} if n else {})})
        for (x, y, z), (s, n) in blocks.items()]),
    "entities": List[Compound](ents)})
out = "src/main/resources/data/lastdiamond/structure/casino.nbt"
os.makedirs(os.path.dirname(out), exist_ok=True)
nbtlib.File(root, gzipped=True).save(out)
print("palette", len(palette), "blocks", len(blocks), "entities", len(ents))
