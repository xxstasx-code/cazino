# Запускать после gen_assets4.py: измерение казино, предметы усилений, блоки квартала, 3D-модели автоматов с анимацией, переводы.
import json, os
from PIL import Image, ImageDraw

R = "src/main/resources/"; A = R + "assets/lastdiamond/"; D = R + "data/"
def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
def save(im, path):
    os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path)
def new(c=(0,0,0,0), s=16): return Image.new("RGBA", (s,s), c)
GOLD=(235,190,40,255); WHITE=(245,245,240,255); BLACK=(20,20,20,255); RED=(200,30,40,255)

# ---------- измерение «казино» (пустой мир, где строятся квартал и этажи) ----------
wj(D+"lastdiamond/dimension_type/casino.json", {"ultrawarm":False,"natural":False,"coordinate_scale":1.0,"has_skylight":True,"has_ceiling":False,
    "ambient_light":0.15,"fixed_time":14000,"monster_spawn_light_level":0,"monster_spawn_block_light_limit":0,"piglin_safe":True,
    "bed_works":False,"respawn_anchor_works":False,"has_raids":False,"logical_height":256,"min_y":0,"height":256,
    "infiniburn":"#minecraft:infiniburn_overworld","effects":"minecraft:overworld"})
wj(D+"lastdiamond/dimension/casino.json", {"type":"lastdiamond:casino","generator":{"type":"minecraft:flat","settings":{
    "biome":"minecraft:the_void","features":False,"lakes":False,"layers":[],"structure_overrides":[]}}})
wj(D+"lastdiamond/tags/worldgen/biome/has_casino.json", {"values":[]})   # старое казино на поверхности больше не появляется

# ---------- предметы усилений ----------
def item(name, fn):
    im = new(); fn(ImageDraw.Draw(im), im); save(im, A+f"textures/item/{name}.png")
    wj(A+f"models/item/{name}.json", {"parent":"minecraft:item/generated","textures":{"layer0":f"lastdiamond:item/{name}"}})
item("angel_reel", lambda d,im: (d.ellipse([4,4,11,11], outline=WHITE, width=2), d.polygon([(1,6),(4,4),(4,9)], fill=WHITE), d.polygon([(14,6),(11,4),(11,9)], fill=WHITE), d.ellipse([6,1,9,2], outline=GOLD)))
item("devil_reel", lambda d,im: (d.ellipse([4,5,11,12], outline=RED, width=2), d.polygon([(4,5),(3,1),(6,4)], fill=RED), d.polygon([(11,5),(12,1),(9,4)], fill=RED), d.line([8,12,8,15], fill=RED)))
item("screwdriver", lambda d,im: (d.rectangle([3,9,11,11], fill=(230,120,30,255)), d.rectangle([10,10,14,11], fill=(180,180,190,255)), d.line([2,9,2,11], fill=BLACK)))
item("golden_chip", lambda d,im: (d.ellipse([2,2,13,13], fill=GOLD, outline=(120,80,0,255)), d.ellipse([5,5,10,10], outline=(255,240,150,255)), d.point((8,8), fill=(255,255,255,255))))
item("taser", lambda d,im: (d.rectangle([3,5,12,9], fill=(60,60,70,255), outline=BLACK), d.polygon([(12,5),(15,3),(13,7)], fill=(255,230,60,255)), d.rectangle([4,9,6,13], fill=(230,200,30,255))))
item("quota_gun", lambda d,im: (d.rectangle([2,5,12,8], fill=(90,90,100,255), outline=BLACK), d.rectangle([3,8,5,13], fill=(120,75,40,255)), d.rectangle([12,6,15,7], fill=(60,60,70,255)), d.point((7,6), fill=GOLD)))
item("gamblers_confidence", lambda d,im: (d.rectangle([2,3,13,12], fill=(20,110,50,255), outline=GOLD), d.line([8,5,8,10], fill=GOLD), d.line([6,6,10,6], fill=GOLD), d.line([6,9,10,9], fill=GOLD)))
item("holy_statue", lambda d,im: (d.ellipse([6,1,9,4], fill=WHITE), d.polygon([(8,4),(12,14),(4,14)], fill=(235,235,225,255)), d.ellipse([5,0,10,1], outline=GOLD), d.rectangle([4,14,12,15], fill=(180,180,170,255))))
item("bonus_draw", lambda d,im: (d.rectangle([2,3,8,13], fill=WHITE, outline=BLACK), d.rectangle([7,2,13,12], fill=WHITE, outline=BLACK), d.rectangle([9,5,11,7], fill=RED)))
item("mystery_box", lambda d,im: (d.rectangle([2,4,13,13], fill=(110,50,170,255), outline=GOLD), d.rectangle([2,4,13,6], fill=(150,80,210,255)), d.line([7,9,8,9], fill=GOLD), d.rectangle([7,10,8,11], fill=GOLD)))

# ---------- блоки квартала ----------
def block(name, fn):
    im = new((90,60,30,255)); fn(ImageDraw.Draw(im)); save(im, A+f"textures/block/{name}.png")
    wj(A+f"models/block/{name}.json", {"parent":"minecraft:block/cube_all","textures":{"all":f"lastdiamond:block/{name}"}})
    wj(A+f"blockstates/{name}.json", {"variants":{"":{"model":f"lastdiamond:block/{name}"}}})
    wj(A+f"models/item/{name}.json", {"parent":f"lastdiamond:block/{name}"})
block("cardboard_box", lambda d: (d.rectangle([0,0,15,15], outline=(150,105,55,255)), d.line([0,7,15,7], fill=(200,170,110,255)), d.rectangle([5,0,10,3], fill=(200,170,110,255))))
block("wardrobe", lambda d: (d.rectangle([0,0,15,15], fill=(100,60,30,255), outline=GOLD), d.line([8,1,8,14], fill=GOLD), d.rectangle([6,7,7,9], fill=GOLD), d.rectangle([9,7,10,9], fill=GOLD)))
block("body_shredder", lambda d: (d.rectangle([0,0,15,15], fill=(70,70,78,255), outline=RED), d.rectangle([3,3,12,8], fill=(15,15,20,255), outline=(200,200,210,255)), [d.line([4+i*2,4,4+i*2,7], fill=RED) for i in range(5)], d.rectangle([5,11,10,13], fill=RED)))
block("elevator_panel", lambda d: (d.rectangle([0,0,15,15], fill=(200,160,40,255), outline=(90,60,10,255)), d.rectangle([4,2,11,6], fill=(20,20,25,255)), d.polygon([(8,3),(10,5),(6,5)], fill=(60,230,120,255)), d.rectangle([5,9,10,13], fill=(90,60,10,255))))
block("coin_table", lambda d: (d.rectangle([0,0,15,15], fill=(40,30,10,255), outline=GOLD), d.ellipse([3,3,12,12], fill=GOLD, outline=(120,80,0,255)), d.ellipse([6,6,9,9], outline=(255,240,150,255))))
block("limo_seat", lambda d: (d.rectangle([0,0,15,15], fill=(25,25,30,255), outline=(70,70,80,255)), d.rectangle([2,2,13,8], fill=(50,50,60,255)), d.line([2,10,13,10], fill=(70,70,80,255))))
wj(D+"lastdiamond/loot_table/blocks/cardboard_box.json", {"type":"minecraft:block","pools":[{"rolls":1,"conditions":[{"condition":"minecraft:survives_explosion"}],
    "entries":[{"type":"minecraft:item","name":"lastdiamond:cardboard_box"}]}]})
e = new((0,0,0,0),18); d = ImageDraw.Draw(e); d.rounded_rectangle([0,0,17,17], 3, fill=(120,110,40,255)); d.ellipse([5,1,12,4], outline=WHITE); d.polygon([(9,5),(13,16),(5,16)], fill=WHITE)
save(e, A+"textures/mob_effect/holy.png")

# ---------- 3D-модели автоматов (много элементов) + анимированные экраны ----------
def anim_frames(n, draw_fn, frames=4):
    strip = Image.new("RGBA", (16, 16*frames))
    for f in range(frames):
        im = new((0,0,0,255)); draw_fn(ImageDraw.Draw(im), f, im); strip.paste(im, (0, 16*f))
    save(strip, A+f"textures/block/{n}_front_upper.png")
    wj(A+f"textures/block/{n}_front_upper.png.mcmeta", {"animation":{"frametime":5}})
def slot_screen(d, f, im):
    base = (170,20,40,255); d.rectangle([0,0,15,15], fill=base, outline=GOLD); d.rectangle([1,1,14,3], fill=[GOLD,(255,255,200,255),GOLD,(255,120,60,255)][f])
    d.rectangle([3,5,12,14], fill=(10,10,20,255), outline=GOLD)
    cols = [(90,230,235,255),(250,210,60,255),(230,60,60,255),(255,255,255,255)]
    for i,x in enumerate((4,7,10)):
        d.rectangle([x,6,x+1,13], fill=(20,20,30,255)); d.rectangle([x,6+((f*3+i*2)%7),x+1,7+((f*3+i*2)%7)], fill=cols[(f+i)%4])
def plinko_screen(d, f, im):
    d.rectangle([0,0,15,15], fill=(15,20,70,255), outline=GOLD)
    for r in range(9):
        for j in range(r % 2, 9, 2): d.point((3+j, 3+r), fill=(220,220,220,255))
    by = 2 + f*3; d.ellipse([7,by,8,by+1], fill=GOLD)
def upgrader_screen(d, f, im):
    d.rectangle([0,0,15,15], fill=(50,20,90,255), outline=GOLD); d.rectangle([2,2,13,13], fill=(10,10,25,255), outline=(120,230,255,255))
    g = [(40,160,90,255),(60,230,120,255),(120,255,170,255),(60,230,120,255)][f]
    d.polygon([(8,4),(12,9),(4,9)], fill=g); d.rectangle([7,9,9,12], fill=g)
for n, fn in (("slot_machine", slot_screen), ("plinko_machine", plinko_screen), ("upgrader", upgrader_screen)): anim_frames(n, fn)

def box(frm, to, north="#side", south="#side", east="#side", west="#side", up="#side", down="#side"):
    return {"from":frm,"to":to,"faces":{"north":{"texture":north},"south":{"texture":south},"east":{"texture":east},"west":{"texture":west},"up":{"texture":up},"down":{"texture":down}}}
for n in ("slot_machine","plinko_machine","upgrader"):
    lower = [box([0,0,0],[16,2,16]), box([1,2,1],[15,15,15], north="#front", up="#side"), box([3,6,-2],[13,8,1])]
    if n == "slot_machine":   # рычаг сбоку
        lower += [box([15,4,7],[17,5,9]), box([15,5,7.5],[16,12,8.5]), box([15,12,6],[18,15,10], up="#top")]
    upper = [box([1,0,1],[15,13,15]), box([2,1,0],[14,11,1], north="#front"), box([0,13,0],[16,16,16], north="#side", up="#top")]
    wj(A+f"models/block/{n}_lower.json", {"textures":{"front":f"lastdiamond:block/{n}_front_lower","side":f"lastdiamond:block/{n}_side","top":f"lastdiamond:block/{n}_side","particle":f"lastdiamond:block/{n}_side"},"elements":lower})
    wj(A+f"models/block/{n}_upper.json", {"textures":{"front":f"lastdiamond:block/{n}_front_upper","side":f"lastdiamond:block/{n}_side","top":f"lastdiamond:block/{n}_top","particle":f"lastdiamond:block/{n}_side"},"elements":upper})

# ---------- анимация фишкомёта: отдача ----------
wj(A+"models/item/chip_launcher.json", {"parent":"minecraft:item/handheld","textures":{"layer0":"lastdiamond:item/chip_launcher"},
    "overrides":[{"predicate":{"lastdiamond:recoil":1.0},"model":"lastdiamond:item/chip_launcher_recoil"}]})
wj(A+"models/item/chip_launcher_recoil.json", {"parent":"minecraft:item/handheld","textures":{"layer0":"lastdiamond:item/chip_launcher"},
    "display":{"thirdperson_righthand":{"rotation":[-35,0,-30],"translation":[0,1,-2]},"firstperson_righthand":{"rotation":[30,0,25],"translation":[0,-1,-4]},
               "thirdperson_lefthand":{"rotation":[-35,0,30],"translation":[0,1,-2]},"firstperson_lefthand":{"rotation":[30,0,-25],"translation":[0,-1,-4]}}})

# ---------- переводы ----------
lp = A+"lang/ru_ru.json"; L = json.load(open(lp, encoding="utf-8"))
L.update({
"item.lastdiamond.angel_reel":"Ангельский барабан","item.lastdiamond.devil_reel":"Дьявольский барабан","item.lastdiamond.screwdriver":"Отвёртка",
"item.lastdiamond.golden_chip":"Золотая фишка","item.lastdiamond.taser":"Тазер","item.lastdiamond.quota_gun":"Квотный пистолет",
"item.lastdiamond.gamblers_confidence":"Уверенность игрока","item.lastdiamond.holy_statue":"Святая статуя","item.lastdiamond.bonus_draw":"Бонусная раздача",
"item.lastdiamond.mystery_box":"Загадочный ящик",
"item.lastdiamond.angel_reel.desc":"Удача на 2 минуты: +50% к шансу джекпота.","item.lastdiamond.devil_reel.desc":"Следующий спин слота: выплата ×3, но выигрыш вдвое реже.",
"item.lastdiamond.screwdriver.desc":"Автоматы чаще выплёвывают оружие (+10%) до конца дня.","item.lastdiamond.golden_chip.desc":"Одна бесплатная игра на максимальной ставке.",
"item.lastdiamond.taser.desc":"Максимальная ставка ×2 до конца дня.","item.lastdiamond.quota_gun.desc":"Продаёт часть вашего тела за 33% квоты.",
"item.lastdiamond.gamblers_confidence.desc":"+20% к прибыли до конца дня.","item.lastdiamond.holy_statue.desc":"60 секунд ставки не списываются.",
"item.lastdiamond.bonus_draw.desc":"+1 билет за каждую прибыльную игру до конца дня.","item.lastdiamond.mystery_box.desc":"Случайный усиливающий предмет.",
"item.lastdiamond.playing_card.desc":"Веер из 5 карт, пронзают и возвращаются.","item.lastdiamond.ace_card.desc":"Редкая карта-бумеранг с большим уроном.",
"block.lastdiamond.cardboard_box":"Картонная коробка","block.lastdiamond.wardrobe":"Гардероб","block.lastdiamond.body_shredder":"Измельчитель частей тела",
"block.lastdiamond.elevator_panel":"Лифт казино","block.lastdiamond.coin_table":"Финальная монетка","block.lastdiamond.limo_seat":"Сиденье чёрного лимузина",
"effect.lastdiamond.holy":"Святая защита","effect.lastdiamond.holy.description":"Ставки не списываются",
"hud.lastdiamond.tickets":"Билеты: %s","hud.lastdiamond.quota":"День %s · Квота $%s · Осталось %s:%s","hud.lastdiamond.debt":"Долг: $%s · дней до коллекторов: %s",
"gui.lastdiamond.game.chips":"Баланс: $%s","gui.lastdiamond.game.bet":"Ставка: $%s","gui.lastdiamond.slot.chips":"Баланс: $%s · Ставка: $%s",
"gui.lastdiamond.game.win":"Выигрыш: +$%s","gui.lastdiamond.game.nochips":"Недостаточно денег!","gui.lastdiamond.slot.nochips":"Недостаточно денег!",
"gui.lastdiamond.roulette.total":"Всего: $%s","gui.lastdiamond.poker.noqual":"Дилер не квалифицирован — анте 1:1 (+$%s)",
"gui.lastdiamond.bj.rules":"Блэкджек 3:2 · дилер стоит на 17","gui.lastdiamond.game.bj.1":"Победа! +$%s","gui.lastdiamond.game.bj.4":"Блэкджек! +$%s",
"gui.lastdiamond.cash.rates":"Изумруд $100 · золото $50 · алмаз $400. Патроны фишкомёта: $50 за 10.",
"gui.lastdiamond.cash.buy_emerald":"Изумруд ×%s → $%s","gui.lastdiamond.cash.buy_gold":"Золото ×%s → $%s","gui.lastdiamond.cash.buy_diamond":"Алмаз ×%s → $%s",
"gui.lastdiamond.cash.ammo":"Патроны ×%s за $%s","gui.lastdiamond.cash.loan_amount":"Кредит: $%s","gui.lastdiamond.cash.debt":"Ваш долг: $%s. Дней до коллекторов: %s",
"quest.lastdiamond.0.desc":"Сыграйте %s раз(а) на автоматах. Награда: $%s","quest.lastdiamond.1.desc":"Сыграйте %s раз в плинко. Награда: $%s",
"quest.lastdiamond.2.desc":"Выиграйте %s раз(а) в блэкджек. Награда: $%s","quest.lastdiamond.3.desc":"Сыграйте %s раз в рулетку. Награда: $%s",
"quest.lastdiamond.4.desc":"Освободите пленников: %s. Награда: $%s и контракт","quest.lastdiamond.5.desc":"Убейте %s монстров. Награда: $%s",
"quest.lastdiamond.6.desc":"Улучшите предметы: %s. Награда: $%s","quest.lastdiamond.7.desc":"Выиграйте в покер %s раз(а). Награда: $%s",
"msg.lastdiamond.quest_done":"Квест «%s» выполнен! Награда: $%s","msg.lastdiamond.tax":"Налог казино 50% с выигрыша: −$%s",
"msg.lastdiamond.bonus_ticket":"Бонусная раздача: +1 билет","msg.lastdiamond.weapon_drop":"Автомат выплюнул оружие: %s!",
"msg.lastdiamond.no_dimension":"Измерение «казино» не загрузилось (нужен мод и datapack).",
"msg.lastdiamond.intro":"Вы очнулись в картонной коробке в магазине одежды. $100 на счету. Подойдите к гардеробу, потом выйдите на улицу: будка с измельчителем, тёмный переулок и чёрный лимузин.",
"msg.lastdiamond.limo":"Чёрный лимузин везёт вас в казино. Квота дня: $%s. Лифт у входа.",
"msg.lastdiamond.already_in":"Вы уже в казино.","msg.lastdiamond.finished":"Игра пройдена!",
"msg.lastdiamond.quota_first":"Сначала наберите квоту: $%s","msg.lastdiamond.floor_locked":"Этаж ещё закрыт.",
"msg.lastdiamond.day_ok":"День пройден! Квота $%s выполнена. Билетов получено: %s. Завтрашняя квота: $%s",
"msg.lastdiamond.no_tickets":"Не хватает билетов.","msg.lastdiamond.no_parts":"Больше нечего продавать.","msg.lastdiamond.box_got":"Из ящика выпало: %s!",
"msg.lastdiamond.no_mouth":"У вас нет рта — вы не можете говорить.",
"gui.lastdiamond.shop.title":"Мутный тип: предметы за билеты","gui.lastdiamond.shop.buy":"Купить","gui.lastdiamond.shop.price":"%s бил.",
"gui.lastdiamond.wardrobe.title":"Гардероб: смена образа","gui.lastdiamond.wardrobe.hint":"Цвет одежды меняется по частям тела",
"gui.lastdiamond.wardrobe.part.0":"Голова","gui.lastdiamond.wardrobe.part.1":"Тело","gui.lastdiamond.wardrobe.part.2":"Ноги","gui.lastdiamond.wardrobe.part.3":"Ботинки",
"gui.lastdiamond.wardrobe.color.0":"Без одежды","gui.lastdiamond.wardrobe.color.1":"Красный","gui.lastdiamond.wardrobe.color.2":"Синий","gui.lastdiamond.wardrobe.color.3":"Зелёный",
"gui.lastdiamond.wardrobe.color.4":"Жёлтый","gui.lastdiamond.wardrobe.color.5":"Фиолетовый","gui.lastdiamond.wardrobe.color.6":"Чёрный","gui.lastdiamond.wardrobe.color.7":"Белый","gui.lastdiamond.wardrobe.color.8":"Оранжевый",
"gui.lastdiamond.shredder.title":"Измельчитель частей тела","gui.lastdiamond.shredder.sell":"Продать +%s бил.","gui.lastdiamond.shredder.recover":"Вернуть −%s бил.",
"gui.lastdiamond.shredder.part.0":"Рот","gui.lastdiamond.shredder.part.1":"Уши","gui.lastdiamond.shredder.part.2":"Тело",
"gui.lastdiamond.shredder.effect.0":"Без рта нельзя писать в чат","gui.lastdiamond.shredder.effect.1":"Без ушей ничего не слышно","gui.lastdiamond.shredder.effect.2":"Без тела здоровье вдвое меньше",
"gui.lastdiamond.shredder.warn":"Части можно вернуть за ту же цену",
"gui.lastdiamond.elevator.title":"Лифт казино","gui.lastdiamond.elevator.floor":"Этаж %s","gui.lastdiamond.elevator.finale":"Этаж 10: ФИНАЛ ($10 000 000)",
"gui.lastdiamond.elevator.exit":"Вернуться в лимузин (квота выполнена)","gui.lastdiamond.elevator.quota":"Квота: $%s · Баланс: $%s",
"gui.lastdiamond.elevator.hint":"Новые этажи открываются с каждым выполненным днём",
"gui.lastdiamond.finale.title":"Финал: орёл или решка","gui.lastdiamond.finale.text":"У вас $%s. Удвоить или сохранить?","gui.lastdiamond.finale.keep":"Сохранить $%s",
"gui.lastdiamond.finale.double":"УДВОИТЬ — орёл или решка (проигрыш = Game Over)","gui.lastdiamond.finale.flipping":"Монетка в воздухе…",
"gui.lastdiamond.gameover":"GAME OVER","gui.lastdiamond.gameover.sub":"Квота не выполнена. Всё начинается заново…",
})
wj(lp, L); wj(A+"lang/en_us.json", L)
print("assets5 ok")
