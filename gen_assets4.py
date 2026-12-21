# Запускать после gen_assets3.py: реальные габариты (двухблочные автоматы, столы 0.75 м), раскладка рулетки, переводы.
import json, os, math
from PIL import Image, ImageDraw

R = "src/main/resources/"; A = R + "assets/lastdiamond/"; D = R + "data/"
def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
def save(im, path):
    os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path)
def new(c=(0,0,0,255)): return Image.new("RGBA", (16,16), c)
GOLD=(235,190,40,255); WHITE=(245,245,240,255); BLACK=(20,20,20,255); RED=(190,30,40,255); GREEN=(20,110,50,255)
WOOD=(80,48,22,255); WOOD_D=(55,32,14,255)

def frame(im, c=GOLD):
    ImageDraw.Draw(im).rectangle([0,0,15,15], outline=c); return im

# ---------- двухблочные автоматы: нижняя и верхняя половины ----------
# слоты
up = new((170,20,40,255)); d = ImageDraw.Draw(up); frame(up)
d.rectangle([1,1,14,3], fill=GOLD); d.rectangle([3,5,12,14], fill=(10,10,20,255), outline=GOLD)
for x in (4,7,10): d.rectangle([x,6,x+1,13], fill=(90,230,235,255)); d.rectangle([x,9,x+1,10], fill=WHITE)
lo = new((170,20,40,255)); d = ImageDraw.Draw(lo); frame(lo)
d.rectangle([3,2,12,5], fill=(60,10,20,255), outline=GOLD)
for x in (4,7,10): d.ellipse([x,3,x+1,4], fill=(230,60,60,255))
d.rectangle([5,8,10,9], fill=(30,5,10,255)); d.line([6,8,9,8], fill=GOLD)
d.rectangle([3,11,12,14], fill=(40,10,15,255), outline=GOLD)
save(up, A+"textures/block/slot_machine_front_upper.png"); save(lo, A+"textures/block/slot_machine_front_lower.png")
# плинко
up = new((15,20,70,255)); d = ImageDraw.Draw(up); frame(up)
for r in range(9):
    for j in range(r % 2, 9, 2): d.point((3+j, 3+r), fill=(220,220,220,255))
d.ellipse([7,1,8,2], fill=GOLD)
lo = new((15,20,70,255)); d = ImageDraw.Draw(lo); frame(lo)
for i,c in enumerate([(200,30,40),(235,190,40),(40,170,90),(235,190,40),(40,170,90),(235,190,40),(200,30,40)]):
    d.rectangle([1+i*2, 2, 2+i*2, 6], fill=c+(255,))
d.rectangle([4,9,11,13], fill=(10,10,30,255), outline=GOLD)
save(up, A+"textures/block/plinko_machine_front_upper.png"); save(lo, A+"textures/block/plinko_machine_front_lower.png")
# апгрейдер
up = new((50,20,90,255)); d = ImageDraw.Draw(up); frame(up)
d.rectangle([2,2,13,13], fill=(10,10,25,255), outline=(120,230,255,255))
d.polygon([(8,4),(12,9),(4,9)], fill=(60,230,120,255)); d.rectangle([7,9,9,12], fill=(60,230,120,255))
lo = new((50,20,90,255)); d = ImageDraw.Draw(lo); frame(lo)
d.rectangle([4,3,11,7], fill=(10,10,25,255), outline=GOLD); d.rectangle([5,10,10,12], fill=(110,50,170,255), outline=GOLD)
save(up, A+"textures/block/upgrader_front_upper.png"); save(lo, A+"textures/block/upgrader_front_lower.png")

SIDES = {"slot_machine":((110,15,30,255),(40,10,20,255)), "plinko_machine":((15,20,70,255),(30,40,110,255)), "upgrader":((40,15,70,255),(60,25,100,255))}
for n,(sc,tc) in SIDES.items():
    s = new(sc); ImageDraw.Draw(s).rectangle([7,0,8,15], fill=GOLD); save(s, A+f"textures/block/{n}_side.png")
    save(frame(new(tc)), A+f"textures/block/{n}_top.png")
    wj(A+f"models/block/{n}_lower.json", {"parent":"minecraft:block/orientable","textures":{
        "top":f"lastdiamond:block/{n}_side","front":f"lastdiamond:block/{n}_front_lower","side":f"lastdiamond:block/{n}_side"}})
    wj(A+f"models/block/{n}_upper.json", {"parent":"minecraft:block/orientable","textures":{
        "top":f"lastdiamond:block/{n}_top","front":f"lastdiamond:block/{n}_front_upper","side":f"lastdiamond:block/{n}_side"}})
    v = {}
    for half in ("lower","upper"):
        for f,y in (("north",0),("east",90),("south",180),("west",270)):
            e = {"model":f"lastdiamond:block/{n}_{half}"}
            if y: e["y"] = y
            v[f"facing={f},half={half}"] = e
    wj(A+f"blockstates/{n}.json", {"variants":v})
    wj(A+f"models/item/{n}.json", {"parent":f"lastdiamond:block/{n}_lower"})
    wj(D+f"lastdiamond/loot_table/blocks/{n}.json", {"type":"minecraft:block","pools":[{"rolls":1,
        "conditions":[{"condition":"minecraft:survives_explosion"}],"entries":[{"type":"minecraft:item","name":f"lastdiamond:{n}",
        "conditions":[{"condition":"minecraft:block_state_property","block":f"lastdiamond:{n}","properties":{"half":"lower"}}]}]}]})

# ---------- столы высотой 0.75 м (12/16 блока) ----------
def felt(arc=None):
    im = new(GREEN); d = ImageDraw.Draw(im); d.rectangle([0,0,15,15], outline=(200,160,40,255)); return im, d
# блэкджек: полукруглая линия ставок
bj, d = felt(); d.arc([-4,-8,19,12], 0, 180, fill=WHITE); d.arc([-1,-5,16,9], 0, 180, fill=(200,160,40,255))
for x in (3,7,11): d.ellipse([x,10,x+2,12], outline=WHITE)
# покер: овальная линия и кружки анте / колл
pk, d = felt(); d.ellipse([1,3,14,13], outline=WHITE); d.rectangle([4,6,6,8], outline=GOLD); d.rectangle([9,6,11,8], outline=GOLD)
# колесо рулетки (диаметр ≈ 0.9 м)
whl = new((60,36,16,255)); d = ImageDraw.Draw(whl)
for y in range(16):
    for x in range(16):
        dx, dy = x-7.5, y-7.5; r = math.hypot(dx, dy)
        if r < 7.5:
            ang = int((math.atan2(dy, dx)+math.pi)/(2*math.pi)*37)
            whl.putpixel((x,y), (30,120,60,255) if ang == 0 else RED if ang % 2 else BLACK)
        if r < 4.2: whl.putpixel((x,y), (110,75,30,255))
        if r < 2: whl.putpixel((x,y), GOLD)
# раскладка рулетки: 3 ряда × 4 колонки
lay = new(GREEN); d = ImageDraw.Draw(lay)
for c in range(4):
    for r in range(3):
        n = 3*c+3-r; col = RED if n in (3,9,12) else BLACK
        d.rectangle([c*4, 1+r*5, c*4+3, 5+r*5], fill=col, outline=WHITE)
for name,img in {"blackjack_table":bj,"poker_table":pk,"roulette_table":whl,"roulette_layout":lay}.items():
    save(img, A+f"textures/block/{name}_top.png")
    s = new(WOOD); dd = ImageDraw.Draw(s); dd.rectangle([0,0,15,5], fill=WOOD_D); dd.line([0,5,15,5], fill=GOLD)
    save(s, A+f"textures/block/{name}_side.png")
    face = lambda t: {"texture":t}
    wj(A+f"models/block/{name}.json", {"textures":{"top":f"lastdiamond:block/{name}_top","side":f"lastdiamond:block/{name}_side","particle":f"lastdiamond:block/{name}_side"},
        "elements":[{"from":[0,0,0],"to":[16,12,16],"faces":{"up":{"texture":"#top"},"down":{"texture":"#side"},
            "north":{"texture":"#side"},"south":{"texture":"#side"},"west":{"texture":"#side"},"east":{"texture":"#side"}}}]})
    wj(A+f"models/item/{name}.json", {"parent":f"lastdiamond:block/{name}"})
    wj(A+f"blockstates/{name}.json", {"variants":{
        "facing=north":{"model":f"lastdiamond:block/{name}"},"facing=east":{"model":f"lastdiamond:block/{name}","y":90},
        "facing=south":{"model":f"lastdiamond:block/{name}","y":180},"facing=west":{"model":f"lastdiamond:block/{name}","y":270}}})
    wj(D+f"lastdiamond/loot_table/blocks/{name}.json", {"type":"minecraft:block","pools":[{"rolls":1,
        "conditions":[{"condition":"minecraft:survives_explosion"}],"entries":[{"type":"minecraft:item","name":f"lastdiamond:{name}"}]}]})

allb = ["slot_machine","neon_sign","plinko_machine","blackjack_table","roulette_table","roulette_layout","cashier_desk","poker_table","upgrader","debt_book"]
wj(D+"minecraft/tags/block/mineable/pickaxe.json", {"values":[f"lastdiamond:{b}" for b in allb]})

# ---------- фон окна автомата (176×176): три окна на 3 ряда символов ----------
g = Image.new("RGBA",(176,176),(20,8,40,255)); d = ImageDraw.Draw(g)
d.rectangle([0,0,175,175], outline=(255,61,170,255), width=2); d.rectangle([3,3,172,172], outline=(235,190,40,255))
d.rectangle([8,6,167,22], outline=(120,40,100,255))
for i in range(3):
    x = 16+i*52; d.rectangle([x,26,x+39,101], fill=(8,8,16,255), outline=(80,230,255,255))
d.rectangle([4,60,10,66], fill=GOLD); d.rectangle([165,60,171,66], fill=GOLD)       # маркеры линии выплат
save(g, A+"textures/gui/slot_machine.png")

# ---------- переводы ----------
lp = A+"lang/ru_ru.json"; L = json.load(open(lp, encoding="utf-8"))
dirs = ["севере","северо-востоке","востоке","юго-востоке","юге","юго-западе","западе","северо-западе"]
for i,t in enumerate(dirs): L[f"msg.lastdiamond.dir.{i}"] = t
L.update({
"msg.lastdiamond.casino_near":"Ближайшее казино «Последний алмаз»: X %s, Z %s (≈%s блоков, на %s). Команда /casino покажет снова.",
"msg.lastdiamond.casino_none":"Казино «Последний алмаз» поблизости не найдено. Ищите на равнинах, в пустынях и саваннах.",
"block.lastdiamond.roulette_layout":"Раскладка рулетки","block.lastdiamond.roulette_table":"Колесо рулетки",
"block.lastdiamond.blackjack_table":"Стол блэкджека","block.lastdiamond.poker_table":"Покерный стол","block.lastdiamond.slot_machine":"Игровой автомат",
"gui.lastdiamond.game.title.1":"Блэкджек (6 колод)","gui.lastdiamond.game.title.2":"Европейская рулетка","gui.lastdiamond.game.title.4":"Casino Hold'em",
"gui.lastdiamond.slot.paytable":"Три алмаза ×200 · семёрки ×50 · фишки ×20 · вишни ×8 · вишня ×1",
"gui.lastdiamond.plinko.hint":"Выберите слот сброса ▼ — шарик упадёт через 12 рядов колышков",
"gui.lastdiamond.roulette.spin":"Крутить","gui.lastdiamond.roulette.clear":"Убрать ставки","gui.lastdiamond.roulette.history":"Выпало:",
"gui.lastdiamond.roulette.hint":"ЛКМ — поставить, ПКМ — снять. Число ×36","gui.lastdiamond.roulette.nomore":"Ставок больше нет!",
"gui.lastdiamond.roulette.total":"Всего: %s","gui.lastdiamond.roulette.result":"Выпало: %s (%s)",
"gui.lastdiamond.bj.double":"Удвоить","gui.lastdiamond.bj.split":"Сплит","gui.lastdiamond.bj.rules":"Блэкджек 3:2 · дилер стоит на 17",
"gui.lastdiamond.bj.res.1":"Победа ×2","gui.lastdiamond.bj.res.2":"Проигрыш","gui.lastdiamond.bj.res.3":"Ничья","gui.lastdiamond.bj.res.4":"БЛЭКДЖЕК 3:2",
"gui.lastdiamond.poker.join":"Анте","gui.lastdiamond.poker.call":"Колл (2× анте)","gui.lastdiamond.poker.fold":"Фолд",
"gui.lastdiamond.poker.board":"Общие карты","gui.lastdiamond.poker.decide":"Колл или фолд: %s с","gui.lastdiamond.poker.noqual":"Дилер не квалифицирован — анте 1:1 (+%s)",
"gui.lastdiamond.poker.folded":"Вы сбросили карты","gui.lastdiamond.poker.you":"Ваши карты",
"gui.lastdiamond.poker.rules":"Дилер квалифицируется с парой 4+. Бонус на анте: стрит 1:1 … роял 100:1",
})
wj(lp, L); wj(A+"lang/en_us.json", L)
print("assets4 ok")
