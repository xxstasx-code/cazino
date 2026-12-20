# Запускать после gen_assets.py и gen_assets2.py.
import json, os, math, random
from PIL import Image, ImageDraw

R = "src/main/resources/"; A = R + "assets/lastdiamond/"; D = R + "data/"
def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
def save(im, path):
    os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path)
def new(c=(0,0,0,0), s=16): return Image.new("RGBA", (s,s), c)
GOLD=(235,190,40,255); WOOD=(70,40,20,255)

# ---------- предметы ----------
def powder():
    im = new(); d = ImageDraw.Draw(im)
    d.polygon([(8,3),(13,12),(3,12)], fill=(245,245,250,255), outline=(190,190,200,255))
    d.rectangle([3,12,13,14], fill=(230,230,238,255)); im.putpixel((7,8),(255,255,255,255))
    return im
def cigarette():
    im = new(); d = ImageDraw.Draw(im)
    for i in range(11): d.rectangle([2+i, 12-i, 3+i, 13-i], fill=(245,245,240,255) if i < 8 else (230,120,40,255))
    d.rectangle([2,12,3,13], fill=(200,140,60,255)); im.putpixel((13,3),(160,160,160,255)); im.putpixel((14,1),(130,130,130,255))
    return im
def golden_key():
    im = new(); d = ImageDraw.Draw(im)
    d.ellipse([2,2,8,8], fill=GOLD, outline=(170,125,20,255)); d.ellipse([4,4,6,6], fill=(0,0,0,0))
    d.rectangle([7,7,13,8], fill=GOLD); d.rectangle([11,8,12,11], fill=GOLD); d.rectangle([9,8,9,10], fill=GOLD)
    d.rectangle([13,13,14,14], fill=(255,255,200,255))
    return im
def chip_stack():
    im = new(); d = ImageDraw.Draw(im)
    for i,y in enumerate((11,8,5,2)):
        d.rectangle([3,y,12,y+2], fill=(200,30,40,255) if i%2==0 else (245,245,240,255), outline=(110,10,20,255))
    return im
for n,im in {"white_powder":powder(),"cigarette":cigarette(),"golden_key":golden_key(),"chip_stack":chip_stack()}.items():
    save(im, A+f"textures/item/{n}.png")
    wj(A+f"models/item/{n}.json", {"parent":"minecraft:item/generated","textures":{"layer0":f"lastdiamond:item/{n}"}})
for n in ("guard_spawn_egg","shady_dealer_spawn_egg"):
    wj(A+f"models/item/{n}.json", {"parent":"minecraft:item/template_spawn_egg"})

# ---------- блоки ----------
def side(c): 
    im = new(c); ImageDraw.Draw(im).rectangle([0,0,15,15], outline=GOLD); return im
def poker_top():
    im = new((20,110,50,255)); d = ImageDraw.Draw(im); d.rectangle([0,0,15,15], outline=GOLD)
    for x in (3,7,11): d.rectangle([x,5,x+2,9], fill=(245,245,240,255), outline=(20,20,20,255))
    d.ellipse([6,11,9,14], fill=(200,30,40,255), outline=(245,245,240,255))
    return im
def upgrader_front():
    im = new((50,20,90,255)); d = ImageDraw.Draw(im); d.rectangle([0,0,15,15], outline=GOLD)
    d.rectangle([3,3,12,8], fill=(10,10,25,255), outline=(120,230,255,255))
    d.polygon([(8,4),(11,7),(5,7)], fill=(60,230,120,255))
    d.rectangle([4,10,11,12], fill=(90,40,140,255), outline=GOLD)
    return im
blocks = {"poker_table":(side((90,55,25,255)), side((90,55,25,255)), poker_top()),
          "upgrader":(upgrader_front(), side((40,15,70,255)), side((60,25,100,255)))}
for n,(f,s,t) in blocks.items():
    save(f, A+f"textures/block/{n}_front.png"); save(s, A+f"textures/block/{n}_side.png"); save(t, A+f"textures/block/{n}_top.png")
    wj(A+f"models/block/{n}.json", {"parent":"minecraft:block/orientable","textures":{
        "top":f"lastdiamond:block/{n}_top","front":f"lastdiamond:block/{n}_front","side":f"lastdiamond:block/{n}_side"}})
    wj(A+f"models/item/{n}.json", {"parent":f"lastdiamond:block/{n}"})
    wj(A+f"blockstates/{n}.json", {"variants":{
        "facing=north":{"model":f"lastdiamond:block/{n}"},"facing=east":{"model":f"lastdiamond:block/{n}","y":90},
        "facing=south":{"model":f"lastdiamond:block/{n}","y":180},"facing=west":{"model":f"lastdiamond:block/{n}","y":270}}})
    wj(D+f"lastdiamond/loot_table/blocks/{n}.json", {"type":"minecraft:block","pools":[{"rolls":1,
        "conditions":[{"condition":"minecraft:survives_explosion"}],"entries":[{"type":"minecraft:item","name":f"lastdiamond:{n}"}]}]})
allb = ["slot_machine","neon_sign","plinko_machine","blackjack_table","roulette_table","cashier_desk","poker_table","upgrader"]
wj(D+"minecraft/tags/block/mineable/pickaxe.json", {"values":[f"lastdiamond:{b}" for b in allb]})

# ---------- скины существ ----------
def skin(path, head, body, arm, leg, fn):
    im = Image.new("RGBA",(64,64),(0,0,0,0)); d = ImageDraw.Draw(im)
    def box(u,v,w,h,dd,col):
        d.rectangle([u+dd, v, u+dd+2*w-1, v+dd-1], fill=col); d.rectangle([u, v+dd, u+2*dd+2*w-1, v+dd+h-1], fill=col)
    box(0,0,8,8,8,head); box(16,16,8,12,4,body); box(40,16,4,12,4,arm); box(0,16,4,12,4,leg)
    fn(d); save(im, path)
def guard(d):
    d.rectangle([8,0,15,7], fill=(40,40,50,255)); d.rectangle([8,8,15,10], fill=(40,40,50,255))   # фуражка
    d.rectangle([9,11,10,12], fill=(0,0,0,255)); d.rectangle([13,11,14,12], fill=(0,0,0,255)); d.line([10,14,13,14], fill=(110,50,40,255))
    d.rectangle([22,20,25,31], fill=(60,60,70,255)); d.rectangle([22,20,25,21], fill=(200,30,40,255))
skin(A+"textures/entity/guard.png",(215,170,130,255),(30,30,40,255),(30,30,40,255),(20,20,28,255),guard)
def shady(d):
    d.rectangle([8,0,15,7], fill=(25,25,30,255)); d.rectangle([8,8,15,10], fill=(25,25,30,255)); d.rectangle([0,8,7,10], fill=(25,25,30,255))
    d.rectangle([16,8,31,10], fill=(25,25,30,255))
    d.rectangle([9,12,10,12], fill=(220,220,220,255)); d.rectangle([13,12,14,12], fill=(220,220,220,255))
skin(A+"textures/entity/shady_dealer.png",(190,150,115,255),(45,45,50,255),(45,45,50,255),(30,30,35,255),shady)

# ---------- скример ----------
sc = Image.new("RGBA",(128,128),(0,0,0,255)); d = ImageDraw.Draw(sc)
for r in range(64,0,-4): d.ellipse([64-r,64-r,64+r,64+r], fill=(int(120*(1-r/64)),0,0,255))
d.ellipse([26,34,56,64], fill=(255,255,255,255)); d.ellipse([72,34,102,64], fill=(255,255,255,255))
d.ellipse([37,43,47,57], fill=(0,0,0,255)); d.ellipse([83,43,93,57], fill=(0,0,0,255))
d.polygon([(22,80),(42,72),(54,92),(64,70),(74,92),(86,72),(106,80),(96,118),(64,124),(32,118)], fill=(10,0,0,255))
for i in range(8): d.polygon([(30+i*9,84+(i%2)*3),(34+i*9,84+(i%2)*3),(32+i*9,96)], fill=(255,255,255,255))
save(sc, A+"textures/gui/screamer.png")

# ---------- иконки эффектов ----------
def eff(path, col, fn):
    im = Image.new("RGBA",(18,18),(0,0,0,0)); d = ImageDraw.Draw(im); d.rounded_rectangle([0,0,17,17], 3, fill=col+(255,)); fn(d); save(im, path)
eff(A+"textures/mob_effect/rush.png",(120,10,25),lambda d:(d.polygon([(9,2),(14,9),(10,9),(12,16),(5,8),(9,8)],fill=(255,220,60,255))))
eff(A+"textures/mob_effect/fortune.png",(20,110,50),lambda d:(d.ellipse([4,4,13,13],fill=(250,210,60,255),outline=(255,255,255,255)),d.line([9,6,9,11],fill=(120,80,10,255))))
eff(A+"textures/mob_effect/last_chance.png",(70,70,80),lambda d:(d.rectangle([3,9,14,11],fill=(245,245,240,255)),d.rectangle([12,9,14,11],fill=(230,120,40,255)),d.point((14,6),(190,190,190,255))))

# ---------- рецепты ----------
wj(D+"lastdiamond/recipe/golden_key.json", {"type":"minecraft:crafting_shapeless","category":"misc",
    "ingredients":[{"item":"lastdiamond:chip_stack"}]*9,"result":{"id":"lastdiamond:golden_key","count":1}})

# ---------- структура / теги ----------
wj(D+"lastdiamond/tags/worldgen/structure/casino.json", {"values":["lastdiamond:casino"]})
wj(D+"lastdiamond/worldgen/structure/casino.json", {"type":"minecraft:jigsaw","biomes":"#lastdiamond:has_casino","step":"surface_structures",
    "spawn_overrides":{},"terrain_adaptation":"beard_thin","start_pool":"lastdiamond:casino/start","size":1,"max_distance_from_center":80,
    "use_expansion_hack":False,"start_height":{"absolute":-6},"project_start_to_heightmap":"WORLD_SURFACE_WG"})

# ---------- переводы ----------
lp = A+"lang/ru_ru.json"; L = json.load(open(lp, encoding="utf-8"))
quests = [("Разогрев","Сыграйте %s раз(а) на игровых автоматах. Награда: %s фишек"),
 ("Шарик скачет","Сыграйте %s раз в плинко. Награда: %s фишек"),
 ("Очко!","Выиграйте %s раз(а) в «Двадцать одно». Награда: %s фишек"),
 ("Красное или чёрное","Сыграйте %s раз в рулетку. Награда: %s фишек"),
 ("Свобода","Освободите пленников: %s. Награда: %s фишек и контракт"),
 ("Зачистка","Убейте %s враждебных мобов. Награда: %s фишек"),
 ("Алхимик удачи","Улучшите предметы в апгрейдере: %s. Награда: %s фишек"),
 ("Против дилера","Выиграйте в покер %s раз(а). Награда: %s фишек")]
for i,(n,desc) in enumerate(quests):
    L[f"quest.lastdiamond.{i}"] = n; L[f"quest.lastdiamond.{i}.desc"] = desc
L.update({
"item.lastdiamond.chip_stack":"Стопка фишек","item.lastdiamond.golden_key":"Золотой ключ",
"item.lastdiamond.white_powder":"Белый порошок","item.lastdiamond.cigarette":"Сигарета",
"item.lastdiamond.white_powder.desc":"Тошнота, иссушение и «Удача» на 15 с. Вредно!",
"item.lastdiamond.cigarette.desc":"50% шанс получить «Последний шанс» на 15 с. Минздрав предупреждает.",
"item.lastdiamond.guard_spawn_egg":"Яйцо призыва: охранник казино","item.lastdiamond.shady_dealer_spawn_egg":"Яйцо призыва: мутный тип",
"block.lastdiamond.poker_table":"Покерный стол","block.lastdiamond.upgrader":"Апгрейдер",
"entity.lastdiamond.guard":"Охранник казино","entity.lastdiamond.collector":"Коллектор","entity.lastdiamond.shady_dealer":"Мутный тип",
"effect.lastdiamond.rush":"Раш","effect.lastdiamond.fortune":"Удача","effect.lastdiamond.last_chance":"Последний шанс",
"effect.lastdiamond.rush.description":"Минимальная ставка +22 фишки","effect.lastdiamond.fortune.description":"+50% к шансу джекпота",
"effect.lastdiamond.last_chance.description":"Одна бесплатная игра на максимальной ставке",
"hud.lastdiamond.quest":"▸ %s: %s/%s","hud.lastdiamond.debt":"Долг: %s фишек · дней до коллекторов: %s",
"gui.lastdiamond.quests.title":"Задания Хозяина казино","gui.lastdiamond.quests.accept":"Принять","gui.lastdiamond.quests.progress":"%s / %s","gui.lastdiamond.quests.done":"Выполнено",
"gui.lastdiamond.game.title.4":"Покер против дилера","gui.lastdiamond.game.bet_free":"Ставка: MAX (бесплатно!)",
"gui.lastdiamond.poker.join":"Сесть","gui.lastdiamond.poker.deal":"Раздать","gui.lastdiamond.poker.exchange":"Обмен",
"gui.lastdiamond.poker.players":"Игроков: %s","gui.lastdiamond.poker.dealer":"Дилер","gui.lastdiamond.poker.you":"Вы (клик — на обмен)",
"gui.lastdiamond.poker.wait":"Раздача через %s с","gui.lastdiamond.poker.sit":"Сядьте за стол со ставкой","gui.lastdiamond.poker.draw":"Выберите карты для обмена: %s с",
"gui.lastdiamond.poker.rank.0":"Старшая карта","gui.lastdiamond.poker.rank.1":"Пара","gui.lastdiamond.poker.rank.2":"Две пары","gui.lastdiamond.poker.rank.3":"Тройка",
"gui.lastdiamond.poker.rank.4":"Стрит","gui.lastdiamond.poker.rank.5":"Флеш","gui.lastdiamond.poker.rank.6":"Фулл-хаус","gui.lastdiamond.poker.rank.7":"Каре","gui.lastdiamond.poker.rank.8":"Стрит-флеш",
"gui.lastdiamond.cash.pack":"Фишки → стопки ×%s","gui.lastdiamond.cash.unpack":"Стопки → фишки ×%s",
"gui.lastdiamond.cash.loan_amount":"Кредит: %s","gui.lastdiamond.cash.loan_take":"Взять","gui.lastdiamond.cash.loan_repay":"Погасить",
"gui.lastdiamond.cash.debt":"Ваш долг: %s фишек. Дней до коллекторов: %s",
"gui.lastdiamond.cash.loan_info":"Кредит: +79.8% в день. На 3-й день придут коллекторы!",
"gui.lastdiamond.cash.rates":"Изумруд=10, золото=5, алмаз=40 фишек. Выкуп: 20 фишек=1 изумруд.",
"gui.lastdiamond.upgrader.go":"Улучшить","gui.lastdiamond.upgrader.chance":"Шанс успеха: %s%%",
"gui.lastdiamond.upgrader.hint":"Положите предмет в слот","gui.lastdiamond.upgrader.none":"Этот предмет улучшить нельзя",
"msg.lastdiamond.tax":"Налог казино 50% с выигрыша: −%s фишек",
"msg.lastdiamond.quest_done":"Квест «%s» выполнен! Награда: %s фишек",
"msg.lastdiamond.collectors":"Коллекторы пришли за долгом: %s фишек!",
"msg.lastdiamond.guards_warn.break":"Охрана хмурится: вы ломаете казино (%s/3)",
"msg.lastdiamond.guards_warn.dealer":"Охрана хмурится: вы ударили дилера (%s/3)",
"msg.lastdiamond.guards_warn.boss":"Охрана напряжена: бой с Хозяином начался (%s/3)",
"msg.lastdiamond.guards_angry":"Охрана больше не терпит! Они идут за вами!",
"msg.lastdiamond.boss_start":"Хозяин казино: «Ключ?! Ну что ж... Давайте поиграем по-крупному!»",
"msg.lastdiamond.boss_busy":"Хозяину сейчас не до вас.",
"msg.lastdiamond.upgrade_ok":"Успех! Получено: %s","msg.lastdiamond.upgrade_fail":"Не повезло… предмет сгорел.",
})
wj(lp, L); wj(A+"lang/en_us.json", L)
print("assets3 ok")
