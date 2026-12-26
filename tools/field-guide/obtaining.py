"""JEI information pages for acquired items and non-table processes."""
from catalogue import fish
from collections import defaultdict

notes = {
    'irons_spellbooks:scroll':'Свитки встречаются в добыче. На начертательном столе заклинание со свитка можно перенести в книгу с подходящей редкостью и свободной ячейкой.',
    'minecraft:tipped_arrow':'Стрелам можно придать эффект зелья. Для классического рецепта подойдут восемь стрел и одно оседающее зелье нужного эффекта.',
    'aeroengineering:aviation_kerosene_bucket':'Авиационный керосин получают смешиванием. Его можно залить в ведро через разлив Create. При зажатой Shift в подсказке видны подходящие двигатели.',
    'aquaculture:worm':'Червей даёт ферма червей Aquaculture. Их можно использовать как наживку в ящике снастей.',
    'bookofdragons:book_of_dragons':'Первый экземпляр продаёт Хулиган-бродяга за железный слиток. После достижения за железо он может прийти к игроку на поверхности. Для копии положи рядом оригинал и обычную книгу.',
    'botania:orechid':'Рудоцвет создают в лепестковом аптекаре Botania. Полный рецепт есть в категории устройства.',
    'cataclysm:altar_of_abyss':'Глубинный алтарь находится в затопленном городе. Направление к городу показывает Око глубины.',
    'caverns_and_chasms:cowl':'Капюшон встречается в сундуках древних городов, аванпостов разбойников и крепостей.',
    'caverns_and_chasms:toolbelt':'Строительный пояс встречается в заброшенных шахтах и среди редких археологических находок в руинах троп.',
    'cold_sweat:chameleon_molt':'Линьку сбрасывает хамелеон. В подкладке она распределяет защиту между жарой и холодом.',
    'cold_sweat:goat_fur':'Козий мех можно получить, если подстричь козу ножницами.',
    'cold_sweat:hoglin_hide':'Шкуру можно получить с хоглина или при обмене с пиглинами.',
    'cold_sweat:soul_sprout':'Ростки душ встречаются в Незере и при обмене с пиглинами. Нажми ростком на фонарь душ в инвентаре, чтобы заправить его.',
    'cold_sweat:filled_waterskin':'Пустой бурдюк наполняется по ПКМ на источнике воды или котле. Обычный костёр нагревает воду, а костёр душ охлаждает.',
    'collectorsalbum:common_card_pack':'При включённой добыче карт пачки попадаются в сокровищах за идеальный улов, в сундуках и у монстров. Настройка открывается по F8.',
    'create:andesite_casing':'Обработай обтёсанное бревно андезитовым сплавом. Это можно делать вручную или механической рукой.',
    'create:blaze_burner':'Пустой горелкой можно захватить всполоха в крепости Незера.',
    'create:iron_sheet':'Механический пресс расплющивает железный слиток в лист на депо или ленте.',
    'create:wheat_flour':'Муку можно получить из пшеницы в жернове Create.',
    'create_engines:kerosene_bucket':'В ведро заливается керосин Create: Engine Engineer. При зажатой Shift в подсказке видны совместимые двигатели.',
    'createaddition:copper_wire':'Проволоку получают из медного листа на прокатном станке.',
    'creategarnished:garnishment_book':'Руководство по сервировке получают смешиванием обычной книги с орехом в смесителе Create.',
    'createpropulsion:deepslate_platinum_ore':'Глубинная платиновая руда встречается под землёй, в том числе на Y = −200. Для добычи самого блока нужно Шёлковое касание.',
    'endrem:lost_eye':'Потерянное Око можно найти в сундуках заброшенных шахт и подземных сокровищниц.',
    'endrem:nether_eye':'Око Ада встречается в сундуках крепостей Незера.',
    'friends_nature_compat:fishing_lure':'У разных видов свои рецепты приманок. В книге нужный рецепт показан на развороте рыбы. Приманка во второй руке работает только в подходящих для вида условиях.',
    'irons_spellbooks:deepslate_mithril_ore':'Глубинная мифриловая руда встречается в глубине Верхнего мира, в том числе на Y = −200.',
    'minecraft:deepslate_diamond_ore':'Для добычи рудного блока в глубинном сланце нужно Шёлковое касание. На Y = −200 в этой сборке есть алмазы.',
    'minecraft:diamond_ore':'Добывается киркой с Шёлковым касанием. Рудоцвет Botania тоже может превратить камень в алмазную руду.',
    'minecraft:stripped_oak_log':'Используй топор на боковой поверхности дубового бревна.',
    'minecraft:suspicious_gravel':'Встречается в руинах. Кисть достаёт содержимое, а при разрушении блока находка пропадает.',
    'minecraft:enchanted_book':'Книги с чарами встречаются в добыче и у торговцев. Обычную книгу также можно зачаровать на столе зачарований.',
    'minecraft:elytra':'В Крае элитры можно найти в рамке на корабле у города Края.',
    'minecraft:trident':'Трезубец может выпасть с вооружённого им утопленника.',
    'minecraft:rabbit_hide':'Кроличью шкурку можно получить с кролика.',
    'minecraft:feather':'Перья выпадают с куриц. Из пера и обычной книги получается новый Полевой путеводитель.',
    'minecraft:wheat_seeds':'Семена можно получить из травы и спелой пшеницы.',
    'petrochem:kerosene_bucket':'В ведро заливается керосин Create: Petrochem. При зажатой Shift в подсказке видны совместимые двигатели.',
    'piglinproliferation:buckler':'Баклер можно получить с брутального пиглина или найти в сундуке бастиона.',
    'supplementaries:quiver':'Колчаны встречаются в сундуках подземных сокровищниц, лесных особняков и аванпостов разбойников.',
}

# JEI normally groups the 24 named models with their vanilla base item. Keep all their
# habitat notes under that same ID rather than changing subtype rules for other mods.
catches = defaultdict(list)
for row in fish['fish']:
    details = row['name']+' · '+row['conditions']
    if row['bonus']:
        details += '. '+row['bonus']
    catches[row['item']].append(details)
for item, lines in catches.items():
    notes[item] = '\n\n'.join(lines)


def sources():
    for item, text in notes.items():
        if not text or '\t' in text or '\\n' in text:
            raise ValueError('Bad information record: '+item)
    return ''.join(k+'\t'+v.replace('\n','\\n')+'\n' for k,v in sorted(notes.items())).encode('utf-8')
