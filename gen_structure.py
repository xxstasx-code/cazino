import nbtlib, os
from nbtlib import Compound, List, Int, Double, String, Byte

# Большое казино в реальных масштабах (1 блок = 1 м): 43 × 20 × 59.
# Подвал y1-4, холл y6-10 (уровень земли y5), игровая y12-16, крыша y17. Парковка z0-7, здание z8-50, переулок z51-58.
SX, SY, SZ = 43, 20, 59
X0, X1, Z0, Z1 = 0, 42, 8, 50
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
def tall(x, y, z, name, facing):      # двухблочный автомат 1×2 м
    put(x, y, z, name, {"facing": facing, "half": "lower"}); put(x, y+1, z, name, {"facing": facing, "half": "upper"})
def stool(x, y, z, facing):           # табурет (ступенька спиной к автомату)
    put(x, y, z, "minecraft:spruce_stairs", {"facing": facing, "half": "bottom", "shape": "straight", "waterlogged": "false"})

AIR, SB, PB, RT, BS = "minecraft:air", "minecraft:stone_bricks", "minecraft:polished_blackstone_bricks", "minecraft:red_terracotta", "minecraft:blackstone"
NEON, GOLDB = "lastdiamond:neon_sign", "minecraft:gold_block"
LANTERN_H = {"hanging": "true", "waterlogged": "false"}

# ---- 0. очистка объёма
fill(1, 1, Z0+1, 41, 4, Z1-1, AIR)
fill(1, 6, Z0+1, 41, 10, Z1-1, AIR)
fill(1, 12, Z0+1, 41, 16, Z1-1, AIR)
fill(0, 6, 0, 42, 14, 7, AIR)           # парковка над землёй
fill(4, 6, 51, 14, 11, 58, AIR)         # переулок
# ---- 1. полы и крыша
fill(X0, 0, Z0, X1, 0, Z1, SB)
for x in range(X0, X1+1):
    for z in range(Z0, Z1+1):
        put(x, 5, z, "minecraft:polished_blackstone" if (x+z) % 2 else "minecraft:red_concrete")
        put(x, 11, z, "minecraft:polished_blackstone" if (x+z) % 2 else "minecraft:purple_concrete")
fill(X0, 17, Z0, X1, 17, Z1, BS)
fill(0, 5, 0, 42, 5, 7, "minecraft:gravel")
# ---- 2. наружные стены
for y in range(1, 17):
    if y in (5, 11): continue
    mat = SB if y <= 4 else (RT if y in (8, 14) else PB)
    for x in range(X0, X1+1): put(x, y, Z0, mat); put(x, y, Z1, mat)
    for z in range(Z0, Z1+1): put(X0, y, z, mat); put(X1, y, z, mat)
# ---- 3. вход, вывеска
fill(20, 6, Z0, 22, 9, Z0, AIR)
for y in range(6, 10): put(19, y, Z0, GOLDB); put(23, y, Z0, GOLDB)
for x in range(17, 26):
    for y in (10, 12, 13): put(x, y, Z0, NEON)
    put(x, 18, Z0, NEON)
put(21, 12, Z0, "minecraft:diamond_block"); put(21, 13, Z0, "minecraft:diamond_block")
fill(20, 6, 9, 22, 6, 36, "minecraft:red_carpet")   # ковровая дорожка
# ---- 4. лестницы (подъём в сторону +z; в перекрытии над ступенями n-3 и n-2 — проёмы)
def stairs(ybase, zstart, n):
    floor = ybase + n - 1
    for x in (38, 39):
        for i in (n-3, n-2): put(x, floor, zstart + i, AIR)
        for i in range(n):
            put(x, ybase + i, zstart + i, "minecraft:stone_brick_stairs", {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
stairs(1, 10, 5)     # подвал → холл
stairs(6, 20, 6)     # холл → игровая
# ---- 5. ПОДВАЛ: тюрьма на 8 камер, долговые книги, ключи
for x in range(1, 35):
    for y in range(1, 5): put(x, y, 44, "minecraft:iron_bars")
for k in range(8):
    cx = 3 + 4 * k
    fill(cx, 1, 44, cx, 2, 44, AIR)
    for z in range(45, 49):
        for y in range(1, 5): put(5 + 4 * k, y, z, "minecraft:iron_bars")
    entity("lastdiamond:prisoner", cx + 0.5, 1, 46.5, {"NoAI": Byte(1)})
    put(cx, 4, 46, "minecraft:lantern", LANTERN_H)
for x, z in [(36,45),(38,45),(40,45),(36,47),(38,47),(40,47)]: put(x, 1, z, "lastdiamond:debt_book")
keys = Compound({"id": String("minecraft:chest"), "Items": List[Compound]([Compound({"Slot": Byte(0), "id": String("lastdiamond:cell_key"), "count": Int(8)})])})
put(41, 1, 40, "minecraft:chest", {"facing": "west"}, keys)
for x in range(6, 37, 6):
    for z in range(12, 43, 6):
        put(x, 4, z, "minecraft:lantern", LANTERN_H)
        if x % 12 == 6 and z % 12 == 0:
            for y in range(1, 5): put(x, y, z, SB)       # колонны
# ---- 6. ХОЛЛ: кассы, два покерных стола с дилерами, лавка наград, колонны
for z in (12, 14, 16, 18, 20, 22): put(1, 6, z, "lastdiamond:cashier_desk", {"facing": "east"})
loot = lambda: Compound({"id": String("minecraft:chest"), "LootTable": String("lastdiamond:chests/casino")})
for x in (30, 31, 32, 33): put(x, 6, 10, "minecraft:chest", {"facing": "south"}, loot())
put(29, 6, 10, GOLDB); put(34, 6, 10, GOLDB)
for cx in (15, 27):
    for dx in (-1, 0, 1): put(cx + dx, 6, 32, "lastdiamond:poker_table", {"facing": "south"})
    entity("lastdiamond:croupier", cx + 0.5, 6, 30.5)
    for dx in (-1, 0, 1): stool(cx + dx, 6, 34, "north")
for x in (10, 32):
    for z in (16, 28, 40):
        for y in range(6, 11): put(x, y, z, PB)
        put(x, 10, z, GOLDB)
for x in (6, 14, 22, 30):
    for z in (14, 22, 30, 38): put(x, 10, z, NEON)
entity("lastdiamond:guard", 19.5, 6, 9.5); entity("lastdiamond:guard", 23.5, 6, 9.5); entity("lastdiamond:guard", 6.5, 6, 28.5)
# ---- 7. ИГРОВАЯ: 9 секций 11×13 м, в каждой свой зал
PART = lambda x, y, z: put(x, y, z, PB)
for x in (13, 25, 37):
    for z in range(9, 50):
        for y in range(12, 17): PART(x, y, z)
    for zc in (16, 29, 42): fill(x, 12, zc-1, x, 14, zc+1, AIR)
for z in (22, 35):
    for x in range(1, 37):
        for y in range(12, 17): PART(x, y, z)
    for xc in (7, 19, 31): fill(xc-1, 12, z, xc+1, 14, z, AIR)
XA, ZA = [2, 14, 26], [9, 23, 36]
def slot_bank(xa, za):
    for i in range(8):
        tall(xa+1+i, 12, za, "lastdiamond:slot_machine", "south"); stool(xa+1+i, 12, za+1, "north")
        tall(xa+1+i, 12, za+6, "lastdiamond:slot_machine", "north"); stool(xa+1+i, 12, za+5, "south")
        if i % 2 == 0: put(xa+1+i, 16, za+3, NEON)
for c, r in [(0,0),(1,0),(2,0),(1,2)]: slot_bank(XA[c], ZA[r])
xa, za = XA[0], ZA[1]                                   # зал плинко
for i in range(4):
    tall(xa+1+2*i, 12, za, "lastdiamond:plinko_machine", "south"); stool(xa+1+2*i, 12, za+1, "north")
for i in range(3):
    tall(xa+2+2*i, 12, za+7, "lastdiamond:plinko_machine", "north"); stool(xa+2+2*i, 12, za+6, "south")
put(xa+5, 16, za+4, NEON)
xa, za = XA[1], ZA[1]                                   # зал блэкджека: 3 стола 2×0.9 м с дилерами
for off in (1, 4, 7):
    for dx in (0, 1): put(xa+off+dx, 12, za+5, "lastdiamond:blackjack_table", {"facing": "south"})
    entity("lastdiamond:croupier", xa+off+1.0, 12, za+4.5)
    for dx in (0, 1): stool(xa+off+dx, 12, za+7, "north")
put(xa+5, 16, za+3, NEON)
xa, za = XA[2], ZA[1]                                   # зал рулетки: колесо + 3 раскладки (≈3.6 м)
for off in (1, 6):
    put(xa+off, 12, za+5, "lastdiamond:roulette_table", {"facing": "south"})
    for dx in (1, 2, 3): put(xa+off+dx, 12, za+5, "lastdiamond:roulette_layout", {"facing": "south"})
    entity("lastdiamond:croupier", xa+off+2.0, 12, za+4.5)
    for dx in range(4): stool(xa+off+dx, 12, za+7, "north")
put(xa+5, 16, za+3, NEON)
xa, za = XA[0], ZA[2]                                   # зал апгрейдеров
for i in range(4): tall(xa+2+2*i, 12, za, "lastdiamond:upgrader", "south"); stool(xa+2+2*i, 12, za+1, "north")
put(xa+5, 16, za+4, NEON)
xa, za = XA[2], ZA[2]                                   # кабинет Хозяина
fill(xa+3, 12, za+4, xa+7, 12, za+4, "minecraft:dark_oak_planks")
for i in range(1, 10): fill(xa+i, 12, za, xa+i, 14, za, "minecraft:bookshelf")
fill(xa+2, 12, za+2, xa+8, 12, za+9, "minecraft:red_carpet")
put(xa+1, 12, za+9, GOLDB); put(xa+9, 12, za+9, GOLDB)
entity("lastdiamond:casino_owner", xa+5.5, 12, za+6.5)
put(xa+5, 16, za+5, NEON)
entity("lastdiamond:guard", 39.5, 12, 30.5); entity("lastdiamond:guard", 39.5, 12, 12.5)
# ---- 8. СТОЯНКА для торговых повозок
for cx in (4, 18, 32):
    for x in (cx, cx+4):
        for z in (3, 4): put(x, 6, z, "minecraft:oak_fence")
    fill(cx+1, 6, 3, cx+3, 6, 4, "minecraft:oak_planks")
    fill(cx+1, 7, 3, cx+3, 7, 4, "minecraft:hay_block", {"axis": "x"})
for x in (2, 40):
    for z in (6, 7): put(x, 6, z, "minecraft:oak_fence"); put(x, 7, z, "minecraft:oak_fence"); put(x, 8, z, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})
# ---- 9. ТЁМНЫЙ ПЕРЕУЛОК за зданием (без света): мусорки и мутный тип
fill(4, 5, 51, 14, 5, 58, "minecraft:black_concrete")
for z in range(51, 59):
    for y in (6, 7, 8, 9): put(4, y, z, BS); put(14, y, z, BS)
for x in range(4, 15):
    for y in (6, 7, 8, 9): put(x, y, 58, BS)
fill(14, 6, 54, 14, 7, 55, AIR)
for p in [(5,52),(5,56),(13,56),(9,57),(13,52)]: put(p[0], 6, p[1], "minecraft:cauldron")
put(6, 6, 57, "minecraft:barrel", {"facing": "up"}); put(12, 6, 57, "minecraft:barrel", {"facing": "up"})
entity("lastdiamond:shady_dealer", 9.5, 6, 54.5)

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
